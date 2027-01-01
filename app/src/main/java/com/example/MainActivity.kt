package com.example

import android.Manifest
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.widget.Toast
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.i18n.AppLanguage
import com.example.ui.components.AnimatedInAppUpdateBanner
import com.example.ui.components.CircularThemeWave
import com.example.ui.components.DarajaAmbientBackground
import com.example.ui.components.DarajaLanguageTransitionOverlay
import com.example.ui.components.DarajaPermissionHelper
import com.example.ui.components.DarajaSlowNetworkLoader
import com.example.ui.components.DarajaTab
import com.example.ui.components.DarajaTopHeaderBar
import com.example.ui.components.FloatingGlassBottomNav
import com.example.ui.components.GlobalErrorBoundaryScreen
import com.example.ui.components.LocalTactileFeedbackEnabled
import com.example.ui.components.LocalThemeWaveTrigger
import com.example.ui.components.PermissionOnboardingBottomSheet
import com.example.ui.components.SpatialScreenTransition
import com.example.ui.components.TactilePreferences
import com.example.ui.components.ThemeWaveEvent
import com.example.ui.components.UpdateSuccessDialog
import com.example.ui.components.WhatsNewBottomSheet
import com.example.updates.AppUpdateCheckScheduler
import com.example.updates.AppUpdatePreferences
import com.example.updates.AppVersionInfo
import com.example.updates.GitHubUpdateChecker
import com.example.updates.UpdateCheckResult
import kotlinx.coroutines.delay
import com.example.ui.screens.AcademicDebtsSubScreen
import com.example.ui.screens.AcademicDischargeSubScreen
import com.example.ui.screens.AppLockOverlayScreen
import com.example.ui.screens.EntryMorphOverlay
import com.example.ui.screens.EstimatedAverageSubScreen
import com.example.ui.screens.ExamsScreen
import com.example.ui.screens.GradesScreen
import com.example.ui.screens.HomeScreen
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
    private var openUpdatesFromIntent by mutableStateOf(false)
    private var widgetDestinationFromIntent by mutableStateOf<String?>(null)
    private var pendingTimetableShareUri by mutableStateOf<String?>(null)
    private var autoBookNetworkCallback: ConnectivityManager.NetworkCallback? = null

    private fun captureTimetableDeepLink(intent: Intent?) {
        val uri = intent?.data ?: return
        if (intent.action == Intent.ACTION_VIEW &&
            uri.scheme.equals(com.example.timetable.DarajaTimetableShareCodec.DEEP_LINK_SCHEME, ignoreCase = true) &&
            uri.host.equals(com.example.timetable.DarajaTimetableShareCodec.DEEP_LINK_HOST, ignoreCase = true)
        ) {
            pendingTimetableShareUri = uri.toString()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        openUpdatesFromIntent = intent?.getBooleanExtra(AppUpdateCheckScheduler.EXTRA_OPEN_UPDATES, false) == true
        widgetDestinationFromIntent = intent?.getStringExtra(com.example.widgets.DarajaWidgetSnapshotStore.EXTRA_WIDGET_DESTINATION)
        captureTimetableDeepLink(intent)
        runCatching { com.example.notifications.NotificationSoundManager.ensureAllChannels(this) }
        runCatching { AppUpdateCheckScheduler.ensureUpdatesChannel(this) }
        runCatching { AppUpdateCheckScheduler.scheduleNext(this) }
        runCatching { com.example.notifications.HourlySyncScheduler.scheduleNext(this) }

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
                language = uiState.language,
                accentPalette = uiState.accentPalette
            ) {
                DarajaRootApp(
                    uiState = uiState,
                    viewModel = viewModel,
                    openUpdatesDeepLink = openUpdatesFromIntent,
                    onConsumeUpdatesDeepLink = { openUpdatesFromIntent = false },
                    widgetDestination = widgetDestinationFromIntent,
                    onConsumeWidgetDestination = { widgetDestinationFromIntent = null },
                    timetableShareUri = pendingTimetableShareUri,
                    onConsumeTimetableShareUri = { pendingTimetableShareUri = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(AppUpdateCheckScheduler.EXTRA_OPEN_UPDATES, false)) {
            openUpdatesFromIntent = true
        }
        intent.getStringExtra(com.example.widgets.DarajaWidgetSnapshotStore.EXTRA_WIDGET_DESTINATION)?.let { dest ->
            widgetDestinationFromIntent = dest
        }
        captureTimetableDeepLink(intent)
    }

    override fun onStart() {
        super.onStart()
        runCatching {
            val cm = getSystemService(ConnectivityManager::class.java) ?: return
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    com.example.meals.MealAutoBookScheduler.triggerPendingOfflineRetryIfOnline(applicationContext)
                }

                override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                    if (networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                        networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                    ) {
                        com.example.meals.MealAutoBookScheduler.triggerPendingOfflineRetryIfOnline(applicationContext)
                    }
                }
            }
            cm.registerDefaultNetworkCallback(callback)
            autoBookNetworkCallback = callback
        }
    }

    override fun onStop() {
        val cb = autoBookNetworkCallback
        if (cb != null) {
            runCatching {
                val cm = getSystemService(ConnectivityManager::class.java)
                cm?.unregisterNetworkCallback(cb)
            }
            autoBookNetworkCallback = null
        }
        super.onStop()
    }
}

@Composable
fun DarajaRootApp(
    uiState: DarajaUiState,
    viewModel: DarajaViewModel,
    openUpdatesDeepLink: Boolean = false,
    onConsumeUpdatesDeepLink: () -> Unit = {},
    widgetDestination: String? = null,
    onConsumeWidgetDestination: () -> Unit = {},
    timetableShareUri: String? = null,
    onConsumeTimetableShareUri: () -> Unit = {}
) {
    var selectedTab by rememberSaveable { mutableStateOf(DarajaTab.HOME) }
    var showSplash by rememberSaveable { mutableStateOf(true) }
    var homeLogoCenterInRoot by remember { mutableStateOf(Offset.Zero) }
    var homeLogoSizePx by remember { mutableFloatStateOf(0f) }
    var homeLogoRevealed by remember { mutableStateOf(false) }
    var homeEntranceReady by remember { mutableStateOf(false) }
    var homeEntrancePlayed by rememberSaveable { mutableStateOf(false) }
    var showAutoSlowLoader by remember { mutableStateOf(false) }
    var isAutoLoaderOffline by remember { mutableStateOf(false) }
    var dismissedLoaderForCurrentRequest by remember { mutableStateOf(false) }
    var dismissedWhileOffline by remember { mutableStateOf(false) }
    var offlineLoaderSticky by remember { mutableStateOf(false) }
    var wasRequestActive by remember { mutableStateOf(false) }
    var langOverlayVisible by remember { mutableStateOf(false) }
    var langOverlayTarget by remember { mutableStateOf(uiState.language) }
    val scrollState = rememberScrollState()
    var previousScrollOffset by remember { mutableIntStateOf(0) }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val appVersionInfo = remember(context) { AppVersionInfo.current(context) }
    var silentUpdateResult by remember { mutableStateOf<UpdateCheckResult>(UpdateCheckResult.Idle) }
    var updateBannerDismissedForSession by remember { mutableStateOf(false) }
    var showTopLevelUpdatesSheet by remember { mutableStateOf(false) }
    var showUpdateCelebrationDialog by remember { mutableStateOf(false) }
    var resumeCheckTick by remember { mutableIntStateOf(0) }
    var showEminhaPortal by remember { mutableStateOf(false) }
    var hasAcceptedPrivacyOnboarding by remember {
        mutableStateOf(com.example.ui.screens.DarajaPrivacyPreferences.isAccepted(context))
    }
    var hasSeenAiSpotlight by remember {
        mutableStateOf(com.example.ai.DarajaAiSpotlightPreferences.hasSeenSpotlight(context))
    }
    var onboardingReadyToShow by rememberSaveable { mutableStateOf(false) }
    var pendingDeepLinkTimetable by remember {
        mutableStateOf<List<com.example.timetable.CustomTimetableEntry>?>(null)
    }
    var notifGranted by remember {
        mutableStateOf(DarajaPermissionHelper.isNotificationGranted(context))
    }

    var subScreenNavHidden by remember { mutableStateOf(false) }
    LaunchedEffect(uiState.activeSubScreen) {
        subScreenNavHidden = false
        if (uiState.activeSubScreen == DarajaSubScreen.AI_ASSISTANT && !hasSeenAiSpotlight) {
            com.example.ai.DarajaAiSpotlightPreferences.markSpotlightSeen(context)
            hasSeenAiSpotlight = true
        }
    }

    // Detect upgrade on first launch after updating (never fires on fresh first-ever install)
    LaunchedEffect(showSplash) {
        if (!showSplash && AppUpdatePreferences.shouldShowPostUpdateCelebration(context, appVersionInfo)) {
            runCatching {
                com.example.updates.DarajaApkDownloader.cleanupStaleApks(context, keepVersionTag = null)
            }
            showUpdateCelebrationDialog = true
        }
    }

    // Check GitHub Releases on launch & resume if >= 15 minutes elapsed since last check
    LaunchedEffect(showSplash, resumeCheckTick) {
        if (!showSplash && AppUpdateCheckScheduler.shouldRunForegroundCheck(context)) {
            val res = AppUpdateCheckScheduler.runBackgroundCheck(context, notifyIfNew = true)
            if (res is UpdateCheckResult.UpdateAvailable) {
                silentUpdateResult = res
            } else if (res != null && silentUpdateResult is UpdateCheckResult.Idle) {
                silentUpdateResult = res
            }
        }
    }

    // Handle deep-link tap from the background update notification
    LaunchedEffect(openUpdatesDeepLink, showSplash) {
        if (openUpdatesDeepLink && !showSplash) {
            showTopLevelUpdatesSheet = true
            onConsumeUpdatesDeepLink()
        }
    }

    // Handle deep-link tap from any Daraja home-screen widget
    LaunchedEffect(widgetDestination, showSplash, uiState.isLoggedIn) {
        val dest = widgetDestination ?: return@LaunchedEffect
        if (!showSplash && uiState.isLoggedIn) {
            when (dest) {
                com.example.widgets.DarajaWidgetSnapshotStore.DEST_EXAMS -> {
                    viewModel.openSubScreen(DarajaSubScreen.EXAMS)
                }
                com.example.widgets.DarajaWidgetSnapshotStore.DEST_TIMETABLE -> {
                    viewModel.openSubScreen(DarajaSubScreen.TIMETABLE)
                }
                com.example.widgets.DarajaWidgetSnapshotStore.DEST_GRADES -> {
                    viewModel.openSubScreen(DarajaSubScreen.GRADES)
                }
                com.example.widgets.DarajaWidgetSnapshotStore.DEST_MEALS -> {
                    viewModel.openSubScreen(DarajaSubScreen.MEALS)
                }
            }
            onConsumeWidgetDestination()
        }
    }

    // Handle incoming serverless timetable clone link (daraja://timetable?d=...)
    LaunchedEffect(timetableShareUri, showSplash, hasAcceptedPrivacyOnboarding, uiState.isLoggedIn) {
        val rawUri = timetableShareUri ?: return@LaunchedEffect
        val ready = hasAcceptedPrivacyOnboarding && (!showSplash || !uiState.isLoggedIn)
        if (!ready) return@LaunchedEffect
        when (val res = com.example.timetable.DarajaTimetableShareCodec.decode(rawUri)) {
            is com.example.timetable.TimetableDecodeResult.Success -> {
                pendingDeepLinkTimetable = res.entries
            }
            is com.example.timetable.TimetableDecodeResult.Failure -> {
                val errMsg = when (uiState.language) {
                    AppLanguage.ARABIC -> "رابط الجدول غير صالح أو تالف"
                    AppLanguage.FRENCH -> "Lien d'emploi du temps invalide"
                    AppLanguage.ENGLISH -> "Invalid or corrupted timetable link"
                }
                runCatching { Toast.makeText(context, errMsg, Toast.LENGTH_SHORT).show() }
            }
        }
        onConsumeTimetableShareUri()
    }
    var batteryUnrestricted by remember {
        mutableStateOf(DarajaPermissionHelper.isBatteryUnrestricted(context))
    }
    var exactAlarmAllowed by remember {
        mutableStateOf(DarajaPermissionHelper.isExactAlarmAllowed(context))
    }
    var oemAutostartAvailable by remember {
        mutableStateOf(com.example.background.DarajaBackgroundHelper.hasResolvableOemAutostartScreen(context))
    }
    var oemAutostartConfirmed by remember {
        mutableStateOf(DarajaPermissionHelper.isOemAutostartConfirmed(context))
    }
    var wizardSteps by remember { mutableStateOf<List<com.example.ui.components.DarajaPermissionStep>>(emptyList()) }
    var wizardStepIndex by rememberSaveable { mutableIntStateOf(0) }
    var wizardJustGranted by remember { mutableStateOf(false) }
    var showPermissionOnboarding by rememberSaveable { mutableStateOf(false) }
    var permissionWizardFinished by rememberSaveable {
        mutableStateOf(DarajaPermissionHelper.isOnboardingDismissed(context))
    }

    fun advanceWizardOrFinish() {
        wizardJustGranted = false
        val nextIndex = wizardStepIndex + 1
        if (nextIndex < wizardSteps.size) {
            wizardStepIndex = nextIndex
        } else {
            showPermissionOnboarding = false
            DarajaPermissionHelper.setOnboardingDismissed(context, true)
            permissionWizardFinished = true
        }
    }

    // Brief celebratory green checkmark before smoothly advancing to the next step
    LaunchedEffect(wizardJustGranted, wizardStepIndex, showPermissionOnboarding) {
        if (showPermissionOnboarding && wizardJustGranted) {
            delay(500L)
            advanceWizardOrFinish()
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        val nowNotif = com.example.background.DarajaBackgroundHelper.isNotificationsEnabled(context)
        val nowBattery = DarajaPermissionHelper.isBatteryUnrestricted(context)
        val nowExact = DarajaPermissionHelper.isExactAlarmAllowed(context)
        notifGranted = nowNotif
        batteryUnrestricted = nowBattery
        exactAlarmAllowed = nowExact
        if (showPermissionOnboarding &&
            wizardSteps.getOrNull(wizardStepIndex) == com.example.ui.components.DarajaPermissionStep.NOTIFICATIONS
        ) {
            if (nowNotif) {
                wizardJustGranted = true
            }
        }
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val nowNotif = com.example.background.DarajaBackgroundHelper.isNotificationsEnabled(context)
                val nowBattery = DarajaPermissionHelper.isBatteryUnrestricted(context)
                val nowExact = DarajaPermissionHelper.isExactAlarmAllowed(context)
                val nowOem = com.example.background.DarajaBackgroundHelper.hasResolvableOemAutostartScreen(context)
                notifGranted = nowNotif
                batteryUnrestricted = nowBattery
                exactAlarmAllowed = nowExact
                oemAutostartAvailable = nowOem
                if (showPermissionOnboarding) {
                    val activeStep = wizardSteps.getOrNull(wizardStepIndex)
                    val isNowGranted = when (activeStep) {
                        com.example.ui.components.DarajaPermissionStep.NOTIFICATIONS -> nowNotif
                        com.example.ui.components.DarajaPermissionStep.BATTERY -> nowBattery
                        com.example.ui.components.DarajaPermissionStep.EXACT_ALARMS -> nowExact
                        com.example.ui.components.DarajaPermissionStep.OEM_AUTOSTART -> oemAutostartConfirmed
                        null -> true
                    }
                    if (isNowGranted && activeStep != null) {
                        wizardJustGranted = true
                    }
                }
                if (AppUpdateCheckScheduler.shouldRunForegroundCheck(context)) {
                    resumeCheckTick += 1
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(
        uiState.isLoggedIn,
        showSplash,
        hasAcceptedPrivacyOnboarding,
        showEminhaPortal
    ) {
        if (!showSplash &&
            uiState.isLoggedIn &&
            hasAcceptedPrivacyOnboarding &&
            !showEminhaPortal
        ) {
            if (DarajaPermissionHelper.isOnboardingDismissed(context)) {
                permissionWizardFinished = true
                return@LaunchedEffect
            }
            // Polite pause after entering Home before starting the sequential Permission Wizard
            delay(1400L)
            val nowNotif = com.example.background.DarajaBackgroundHelper.isNotificationsEnabled(context)
            val nowBattery = DarajaPermissionHelper.isBatteryUnrestricted(context)
            val nowExact = DarajaPermissionHelper.isExactAlarmAllowed(context)
            val nowOem = com.example.background.DarajaBackgroundHelper.hasResolvableOemAutostartScreen(context)
            val nowOemConfirmed = DarajaPermissionHelper.isOemAutostartConfirmed(context)
            notifGranted = nowNotif
            batteryUnrestricted = nowBattery
            exactAlarmAllowed = nowExact
            oemAutostartAvailable = nowOem
            oemAutostartConfirmed = nowOemConfirmed
            val pending = DarajaPermissionHelper.buildPendingSteps(
                context = context,
                notificationsGranted = nowNotif,
                batteryUnrestricted = nowBattery,
                exactAlarmAllowed = nowExact,
                oemAutostartAvailable = nowOem,
                oemAutostartConfirmed = nowOemConfirmed
            )
            if (pending.isNotEmpty()) {
                wizardSteps = pending
                wizardStepIndex = 0
                wizardJustGranted = false
                permissionWizardFinished = false
                showPermissionOnboarding = true
            } else {
                DarajaPermissionHelper.setOnboardingDismissed(context, true)
                permissionWizardFinished = true
            }
        }
    }

    val isScrollingDown by remember {
        derivedStateOf {
            val current = scrollState.value
            val down = current > previousScrollOffset + 12 && current > 40
            previousScrollOffset = current
            down
        }
    }

    val isNetworkAvailable = rememberIsNetworkAvailable(
        lifecycleOwner = lifecycleOwner,
        fallbackCheck = viewModel::isNetworkAvailable
    )

    // Automatic Slow-Network / Offline Loader:
    // - Online: shows after 1500ms of an active request; auto-hides when done or dismissed with ×.
    // - Offline: stays visible & looping indefinitely even after a request fails/times out;
    //   only tapping × dismisses it while offline. Resets when connectivity returns or a new sync starts.
    val isAnyRequestActive = uiState.isSigningIn ||
        uiState.isLoading ||
        uiState.isAbsencesLoading ||
        uiState.isMealsLoading ||
        uiState.isMealSubmitting ||
        uiState.isBusLoading ||
        uiState.isAppealSubmitting

    LaunchedEffect(isAnyRequestActive, isNetworkAvailable) {
        val freshRequestStarted = isAnyRequestActive && !wasRequestActive
        wasRequestActive = isAnyRequestActive

        if (freshRequestStarted) {
            dismissedLoaderForCurrentRequest = false
            dismissedWhileOffline = false
        }

        if (isNetworkAvailable) {
            dismissedWhileOffline = false
            if (!isAnyRequestActive) {
                showAutoSlowLoader = false
                isAutoLoaderOffline = false
                offlineLoaderSticky = false
                dismissedLoaderForCurrentRequest = false
                return@LaunchedEffect
            }
            offlineLoaderSticky = false
            isAutoLoaderOffline = false
            delay(1_500L)
            val offlineNow = !viewModel.isNetworkAvailable()
            if (offlineNow) {
                offlineLoaderSticky = true
                isAutoLoaderOffline = true
                if (!dismissedWhileOffline) {
                    showAutoSlowLoader = true
                }
            } else if (!dismissedLoaderForCurrentRequest) {
                isAutoLoaderOffline = false
                showAutoSlowLoader = true
            }
        } else {
            // Offline: keep visible if a request is active or already sticky from a failed/timed-out request
            if (isAnyRequestActive || offlineLoaderSticky || showAutoSlowLoader || isAutoLoaderOffline) {
                offlineLoaderSticky = true
                isAutoLoaderOffline = true
                if (!dismissedWhileOffline) {
                    showAutoSlowLoader = true
                }
            }
        }
    }

    LaunchedEffect(langOverlayVisible, langOverlayTarget) {
        if (langOverlayVisible) {
            delay(950)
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

    var tactileFeedbackEnabled by remember {
        mutableStateOf(TactilePreferences.isEnabled(context))
    }
    var themeWaveSeq by remember { mutableLongStateOf(0L) }
    var activeThemeWave by remember { mutableStateOf<ThemeWaveEvent?>(null) }

    val handleToggleTactileFeedback: (Boolean) -> Unit = { enabled ->
        tactileFeedbackEnabled = enabled
        TactilePreferences.setEnabled(context, enabled)
    }

    val handleThemeWaveTrigger: (androidx.compose.ui.geometry.Offset, Boolean) -> Unit = { origin, toDark ->
        themeWaveSeq += 1L
        activeThemeWave = ThemeWaveEvent(
            id = themeWaveSeq,
            originInRoot = origin,
            switchingToDark = toDark
        )
    }

    CompositionLocalProvider(
        LocalTactileFeedbackEnabled provides tactileFeedbackEnabled,
        LocalThemeWaveTrigger provides handleThemeWaveTrigger
    ) {
    val isSlowLoaderVisible = showAutoSlowLoader && !showSplash
    val reducedMotion = com.example.ui.components.rememberReducedMotion()
    val backdropBlurRadius by animateDpAsState(
        targetValue = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && isSlowLoaderVisible && !reducedMotion) {
            10.dp
        } else {
            0.dp
        },
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "slow_loader_backdrop_blur"
    )

    DarajaAmbientBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && backdropBlurRadius > 0.1.dp) {
                        Modifier.blur(backdropBlurRadius)
                    } else {
                        Modifier
                    }
                )
        ) {
        val boundaryError = uiState.globalErrorBoundaryMessage
        val showEntryMorph = boundaryError == null &&
            !(uiState.activeSubScreen == DarajaSubScreen.SERVER_CONTRACT_AUDIT && !uiState.isLoggedIn) &&
            (showSplash || !uiState.isLoggedIn)
        val launchStartInLoginMode = rememberSaveable(uiState.isLoggedIn) {
            !showSplash && !uiState.isLoggedIn
        }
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

            uiState.activeSubScreen == DarajaSubScreen.SERVER_CONTRACT_AUDIT && !uiState.isLoggedIn -> {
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

            uiState.isAppLocked && !showSplash -> {
                AppLockOverlayScreen(
                    isBiometricEnabled = uiState.isBiometricLockEnabled,
                    isPinConfigured = uiState.isPinConfigured,
                    pinFailedAttempts = uiState.pinFailedAttempts,
                    pinLockoutUntilMs = uiState.pinLockoutUntilMs,
                    onBiometricSuccess = viewModel::unlockWithBiometricSuccess,
                    onAwaitingSystemBiometric = viewModel::setAwaitingSystemBiometric,
                    onUnlockWithPin = viewModel::unlockWithPin,
                    onFallbackToPasswordLogin = viewModel::fallbackToPasswordLogin
                )
            }

            uiState.isLoggedIn && !showSplash && uiState.activeSubScreen == DarajaSubScreen.AI_ASSISTANT -> {
                com.example.ai.DarajaAiScreen(
                    uiState = uiState,
                    onBack = viewModel::closeSubScreen,
                    toolCallbacks = com.example.ai.DarajaAiToolCallbacks(
                        onNavigate = { target -> viewModel.openSubScreen(target) },
                        onSaveTimetableEntry = { entry -> viewModel.saveCustomTimetableEntry(entry) },
                        onReplaceTimetableEntries = { entries -> viewModel.replaceCustomTimetableEntries(entries) },
                        onCancelReminder = { entryId -> viewModel.deleteCustomTimetableEntry(entryId) },
                        onSetMealAutoBookEnabled = { enabled ->
                            viewModel.updateMealAutoBookConfig(
                                uiState.mealAutoBookConfig.copy(enabled = enabled)
                            )
                        }
                    ),
                    bottomNavVisible = !subScreenNavHidden,
                    onBottomNavVisibilityChange = { visible ->
                        subScreenNavHidden = !visible
                    }
                )
            }

            uiState.isLoggedIn && !showSplash && uiState.activeSubScreen == DarajaSubScreen.DOCUMENT_WALLET -> {
                com.example.wallet.StudentWalletScreen(
                    uiState = uiState,
                    onVerifyPin = viewModel::unlockWithPin,
                    onBack = viewModel::closeSubScreen,
                    bottomNavVisible = !subScreenNavHidden,
                    onBottomNavVisibilityChange = { visible ->
                        subScreenNavHidden = !visible
                    }
                )
            }

            !uiState.isLoggedIn -> {
                // Unauthenticated content is hosted solely inside the persistent EntryMorphOverlay below.
                Box(modifier = Modifier.fillMaxSize())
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
                            val headerInitials = remember(uiState.basicInfo, uiState.detailedInfo, uiState.language) {
                                val first = uiState.basicInfo?.prenomLatin?.takeIf { it.isNotBlank() }
                                    ?: uiState.detailedInfo?.individuPrenomLatin?.takeIf { it.isNotBlank() }
                                    ?: uiState.basicInfo?.prenomArabe.orEmpty()
                                val last = uiState.basicInfo?.nomLatin?.takeIf { it.isNotBlank() }
                                    ?: uiState.detailedInfo?.individuNomLatin?.takeIf { it.isNotBlank() }
                                    ?: uiState.basicInfo?.nomArabe.orEmpty()
                                "${first.firstOrNull() ?: ""}${last.firstOrNull() ?: ""}".uppercase()
                            }
                            val headerLogoAlpha = if (uiState.isLoggedIn && showSplash && !homeLogoRevealed) 0f else 1f
                            DarajaTopHeaderBar(
                                isOnline = !uiState.isStaleOffline,
                                isSyncing = uiState.isLoading,
                                studentPhotoBase64 = uiState.profileImageBase64,
                                universityLogoBase64 = uiState.institutionLogoBase64,
                                studentInitials = headerInitials,
                                showMediaAvatars = true,
                                headerLogoAlpha = headerLogoAlpha,
                                onHeaderLogoPositioned = { center, sizePx ->
                                    homeLogoCenterInRoot = center
                                    homeLogoSizePx = sizePx
                                }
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
                                        if (activeNotice is BannerNotice.SessionExpired) {
                                            viewModel.openReloginFromExpiredBanner()
                                        } else {
                                            viewModel.dismissBannerNotice()
                                            viewModel.refreshAllOfficialData(false)
                                        }
                                    },
                                    onDismiss = viewModel::dismissBannerNotice
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                            }

                            com.example.ui.components.DarajaSpatialPageTransition(
                                targetState = uiState.activeSubScreen to selectedTab,
                                contentKey = { (sub, tab) -> if (sub != DarajaSubScreen.NONE) "sub_${sub.name}" else "tab_${tab.name}" }
                            ) { (activeSub, activeTab) ->
                            when (activeSub) {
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
                                        onApplyAutoBookDays = viewModel::applyAutoBookDaysAndCheckNow,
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
                                        onToggleFavorite = viewModel::toggleFavoriteBusLine,
                                        onRefreshLiveBuses = viewModel::refreshLiveBusPositions
                                    )
                                }

                                DarajaSubScreen.REGISTRATIONS -> {
                                    com.example.ui.screens.RegistrationsScreen(
                                        uiState = uiState,
                                        onLoadHistoricalPreview = viewModel::fetchHistoricalYearSnapshot,
                                        onRefresh = { viewModel.refreshAllOfficialData(false) },
                                        onOpenCertificate = { viewModel.openSubScreen(DarajaSubScreen.ENROLLMENT_CERTIFICATE) },
                                        onBack = viewModel::closeSubScreen
                                    )
                                }

                                DarajaSubScreen.ENROLLMENT_CERTIFICATE -> {
                                    com.example.ui.screens.EnrollmentCertificateScreen(
                                        uiState = uiState,
                                        onLoadHistoricalDetailedInfo = viewModel::fetchHistoricalDetailedInfo,
                                        onBack = viewModel::closeSubScreen
                                    )
                                }

                                DarajaSubScreen.SCHOLARSHIP -> {
                                    com.example.ui.screens.ScholarshipScreen(
                                        studentBirthDate = uiState.basicInfo?.dateNaissance,
                                        onBack = viewModel::closeSubScreen,
                                        onOpenInAppPortal = { showEminhaPortal = true }
                                    )
                                }

                                DarajaSubScreen.FEEDBACK -> {
                                    com.example.ui.screens.FeedbackScreen(
                                        onBack = viewModel::closeSubScreen
                                    )
                                }

                                DarajaSubScreen.ESTIMATED_AVERAGE -> {
                                    com.example.ui.screens.DarajaGpaCalculatorScreen(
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

                                DarajaSubScreen.ABSENCES -> {
                                    com.example.ui.screens.AbsencesScreen(
                                        uiState = uiState,
                                        onLoadHistoricalAbsences = viewModel::fetchHistoricalAbsencesSnapshot,
                                        onRefresh = viewModel::refreshAbsences,
                                        onBack = viewModel::closeSubScreen
                                    )
                                }

                                DarajaSubScreen.OTHER_SERVICES -> {
                                    com.example.ui.screens.OtherServicesScreen(
                                        onOpenSubScreen = viewModel::openSubScreen,
                                        onBack = viewModel::closeSubScreen
                                    )
                                }

                                DarajaSubScreen.AI_ASSISTANT -> Unit

                                DarajaSubScreen.DOCUMENT_WALLET -> Unit

                                DarajaSubScreen.GRADES -> {
                                    androidx.activity.compose.BackHandler(onBack = viewModel::closeSubScreen)
                                    GradesScreen(
                                        uiState = uiState,
                                        onRefresh = { viewModel.refreshAllOfficialData(false) },
                                        onOpenSubScreen = viewModel::openSubScreen,
                                        onSubmitAppeal = viewModel::submitGradeAppeal,
                                        onClearAppealFeedback = viewModel::clearAppealFeedback
                                    )
                                }

                                DarajaSubScreen.EXAMS -> {
                                    androidx.activity.compose.BackHandler(onBack = viewModel::closeSubScreen)
                                    ExamsScreen(
                                        uiState = uiState,
                                        onRefresh = { viewModel.refreshAllOfficialData(false) },
                                        onTriggerUnverifiedExamSchedule = viewModel::refreshExamSchedule,
                                        onOpenAppeals = { viewModel.openSubScreen(DarajaSubScreen.GRADES) }
                                    )
                                }

                                DarajaSubScreen.TIMETABLE -> {
                                    androidx.activity.compose.BackHandler(onBack = viewModel::closeSubScreen)
                                    TimetableScreen(
                                        uiState = uiState,
                                        onRefresh = { viewModel.refreshAllOfficialData(false) },
                                        onPreferCustomChange = viewModel::setPreferCustomTimetable,
                                        onSaveCustomEntry = viewModel::saveCustomTimetableEntry,
                                        onDeleteCustomEntry = viewModel::deleteCustomTimetableEntry,
                                        onToggleCustomReminder = viewModel::toggleCustomClassReminder,
                                        onImportTimetable = viewModel::replaceCustomTimetableEntries
                                    )
                                }

                                DarajaSubScreen.SERVER_CONTRACT_AUDIT -> {
                                    ServerContractAuditSubScreen(
                                        onBack = viewModel::closeSubScreen
                                    )
                                }

                                DarajaSubScreen.NONE -> {
                                    when (activeTab) {
                                        DarajaTab.HOME -> HomeScreen(
                                            uiState = uiState,
                                            onSelectEnrollment = viewModel::selectEnrollment,
                                            onRefresh = { viewModel.refreshAllOfficialData(false) },
                                            onOpenSubScreen = { target ->
                                                if (target == DarajaSubScreen.OTHER_SERVICES) {
                                                    viewModel.closeSubScreen()
                                                    selectedTab = DarajaTab.SERVICES
                                                } else {
                                                    viewModel.openSubScreen(target)
                                                }
                                            },
                                            onNavigateTab = { selectedTab = it },
                                            entranceReady = homeEntranceReady || !showSplash,
                                            entranceAlreadyPlayed = homeEntrancePlayed,
                                            onEntrancePlayed = { homeEntrancePlayed = true }
                                        )

                                        DarajaTab.WALLET, DarajaTab.AI -> {
                                            HomeScreen(
                                                uiState = uiState,
                                                onSelectEnrollment = viewModel::selectEnrollment,
                                                onRefresh = { viewModel.refreshAllOfficialData(false) },
                                                onOpenSubScreen = { target ->
                                                    if (target == DarajaSubScreen.OTHER_SERVICES) {
                                                        viewModel.closeSubScreen()
                                                        selectedTab = DarajaTab.SERVICES
                                                    } else {
                                                        viewModel.openSubScreen(target)
                                                    }
                                                },
                                                onNavigateTab = { selectedTab = it },
                                                entranceReady = true,
                                                entranceAlreadyPlayed = true,
                                                onEntrancePlayed = {}
                                            )
                                        }

                                        DarajaTab.SERVICES -> com.example.ui.screens.OtherServicesScreen(
                                            onOpenSubScreen = viewModel::openSubScreen,
                                            onBack = { selectedTab = DarajaTab.HOME }
                                        )

                                        DarajaTab.SETTINGS -> SettingsScreen(
                                            uiState = uiState,
                                            onSelectLanguage = handleSelectLanguage,
                                            onToggleTheme = viewModel::setDarkTheme,
                                            onSelectThemeMode = viewModel::setThemeMode,
                                            onSelectAccentPalette = viewModel::setAccentPalette,
                                            onSelectNotificationSound = viewModel::setNotificationSound,
                                            onConfigurePin = viewModel::configurePinLock,
                                            onDisablePin = viewModel::disablePinLock,
                                            onToggleScreenshotProtection = viewModel::setScreenshotProtectionEnabled,
                                            onToggleBiometricLock = viewModel::setBiometricLockEnabled,
                                            onToggleNotifications = viewModel::setNotificationsEnabled,
                                            onCheckGradesNow = viewModel::triggerManualGradeCheck,
                                            onOpenSubScreen = viewModel::openSubScreen,
                                            onOpenPermissionsOnboarding = {
                                                val nowNotif = com.example.background.DarajaBackgroundHelper.isNotificationsEnabled(context)
                                                val nowExact = DarajaPermissionHelper.isExactAlarmAllowed(context)
                                                val nowBattery = DarajaPermissionHelper.isBatteryUnrestricted(context)
                                                val nowOemAvailable = com.example.background.DarajaBackgroundHelper.hasResolvableOemAutostartScreen(context)
                                                notifGranted = nowNotif
                                                exactAlarmAllowed = nowExact
                                                batteryUnrestricted = nowBattery
                                                oemAutostartAvailable = nowOemAvailable
                                                oemAutostartConfirmed = false
                                                val freshSteps = DarajaPermissionHelper.buildPendingSteps(
                                                    context = context,
                                                    notificationsGranted = nowNotif,
                                                    batteryUnrestricted = nowBattery,
                                                    exactAlarmAllowed = nowExact,
                                                    oemAutostartAvailable = nowOemAvailable,
                                                    oemAutostartConfirmed = false
                                                )
                                                if (freshSteps.isNotEmpty()) {
                                                    wizardSteps = freshSteps
                                                    wizardStepIndex = 0
                                                    wizardJustGranted = false
                                                    showPermissionOnboarding = true
                                                } else {
                                                    DarajaPermissionHelper.openAppDetailsSettings(context)
                                                }
                                            },
                                            onOpenTimetable = {
                                                viewModel.openSubScreen(DarajaSubScreen.TIMETABLE)
                                            },
                                            onCheckForUpdates = {
                                                showTopLevelUpdatesSheet = true
                                            },
                                            tactileFeedbackEnabled = tactileFeedbackEnabled,
                                            onToggleTactileFeedback = handleToggleTactileFeedback,
                                            onWipeAndLogout = viewModel::wipeAllDataAndLogout
                                        )
                                    }
                                }
                            }
                            }

                            // Generous bottom padding so nothing is hidden behind the Floating Liquid-Glass Nav
                            Spacer(modifier = Modifier.height(148.dp))
                        }
                    }
                }
            }
        }

        // Persistent Dark Neon Lens Floating Bottom Nav across ALL 5 slots (HOME, WALLET, AI, SERVICES, SETTINGS)
        // Smoothly slides down & fades out on active interaction inside Daraja AI or Student Document Wallet.
        val showPersistentBottomNav = boundaryError == null &&
            uiState.isLoggedIn &&
            !showSplash &&
            !uiState.isAppLocked &&
            !showEminhaPortal
        if (showPersistentBottomNav) {
            val isAutoHideScreen = uiState.activeSubScreen == DarajaSubScreen.AI_ASSISTANT ||
                uiState.activeSubScreen == DarajaSubScreen.DOCUMENT_WALLET
            val navSelectedTab = when (uiState.activeSubScreen) {
                DarajaSubScreen.DOCUMENT_WALLET -> DarajaTab.WALLET
                DarajaSubScreen.AI_ASSISTANT -> DarajaTab.AI
                DarajaSubScreen.OTHER_SERVICES -> DarajaTab.SERVICES
                else -> selectedTab
            }
            FloatingGlassBottomNav(
                selectedTab = navSelectedTab,
                onSelectTab = { newTab ->
                    when (newTab) {
                        DarajaTab.WALLET -> viewModel.openSubScreen(DarajaSubScreen.DOCUMENT_WALLET)
                        DarajaTab.AI -> viewModel.openSubScreen(DarajaSubScreen.AI_ASSISTANT)
                        else -> {
                            viewModel.closeSubScreen()
                            selectedTab = newTab
                        }
                    }
                },
                isScrollingDown = if (isAutoHideScreen) false else isScrollingDown,
                isHidden = isAutoHideScreen && subScreenNavHidden,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .zIndex(40f)
            )
        }

        // Top-Level Full-Screen E-MINHA Wrapped Portal OUTSIDE every scroll/wrapper container
        if (showEminhaPortal) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(100f)
            ) {
                com.example.ui.screens.EminhaPortalScreen(
                    registrationNumber = uiState.detailedInfo?.numeroInscription
                        ?: uiState.selectedEnrollment?.numeroInscription,
                    onBack = { showEminhaPortal = false },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // ONE persistent shared-logo Splash -> Login Morph Overlay (stays mounted across Splash -> Morph -> Login)
        if (showEntryMorph) {
            EntryMorphOverlay(
                uiState = uiState,
                shouldShowLoginAfterSplash = !uiState.isLoggedIn,
                startInLoginMode = launchStartInLoginMode,
                onLogin = { u, p ->
                    homeLogoRevealed = true
                    homeEntranceReady = true
                    showSplash = false
                    viewModel.login(u, p)
                },
                onSelectLanguage = handleSelectLanguage,
                onToggleTheme = viewModel::setDarkTheme,
                onSplashDismissed = {
                    homeLogoRevealed = true
                    homeEntranceReady = true
                    showSplash = false
                },
                homeLogoTargetCenterInRoot = homeLogoCenterInRoot,
                homeLogoTargetSizePx = homeLogoSizePx,
                onHomeEntranceStart = { homeEntranceReady = true },
                onHomeLogoReveal = { homeLogoRevealed = true },
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(50f)
            )
        }

        }

        val showOnboardingOverlay = !hasAcceptedPrivacyOnboarding && onboardingReadyToShow
        LaunchedEffect(hasAcceptedPrivacyOnboarding, showSplash, uiState.isLoggedIn, reducedMotion) {
            if (hasAcceptedPrivacyOnboarding) {
                onboardingReadyToShow = false
                return@LaunchedEffect
            }
            if (!uiState.isLoggedIn) {
                // Fresh/logged-out launch: let Splash calligraphy + morph into Login finish smoothly first
                delay(if (reducedMotion) 480L else 3050L)
                onboardingReadyToShow = true
            } else if (!showSplash) {
                // Updating logged-in user: show once right after Splash -> Home morph finishes
                onboardingReadyToShow = true
            }
        }

        // First-Time 5-Page Onboarding & Privacy Agreement Overlay (below language switch overlay at zIndex 120f)
        androidx.compose.animation.AnimatedVisibility(
            visible = showOnboardingOverlay,
            enter = fadeIn(tween(320, easing = FastOutSlowInEasing)),
            exit = fadeOut(tween(260, easing = FastOutSlowInEasing)),
            modifier = Modifier
                .fillMaxSize()
                .zIndex(115f)
        ) {
            com.example.ui.screens.DarajaOnboardingScreen(
                lang = uiState.language,
                onSelectLanguage = handleSelectLanguage,
                onAccepted = {
                    hasAcceptedPrivacyOnboarding = true
                    onboardingReadyToShow = false
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Global Language-Switch Transition Overlay (AR / FR / EN) — renders in a top-level Dialog window above all screens & dialogs
        DarajaLanguageTransitionOverlay(
            visible = langOverlayVisible,
            targetLanguage = langOverlayTarget,
            modifier = Modifier
                .fillMaxSize()
                .zIndex(300f)
        )

        // Automatic Slow-Network / Offline Calligraphic Loader (outside blurred content box)
        DarajaSlowNetworkLoader(
            visible = isSlowLoaderVisible && !showOnboardingOverlay,
            isOffline = isAutoLoaderOffline || !isNetworkAvailable,
            onDismiss = {
                if (!isNetworkAvailable || isAutoLoaderOffline) {
                    dismissedWhileOffline = true
                } else {
                    dismissedLoaderForCurrentRequest = true
                }
                showAutoSlowLoader = false
            },
            modifier = Modifier
                .fillMaxSize()
                .zIndex(110f)
        )

        // Incoming daraja://timetable Deep-Link Preview & Confirmation Dialog
        val deepLinkEntries = pendingDeepLinkTimetable
        if (deepLinkEntries != null) {
            com.example.ui.components.DarajaTimetablePreviewDialog(
                lang = uiState.language,
                entries = deepLinkEntries,
                onDismiss = { pendingDeepLinkTimetable = null },
                onConfirmImport = {
                    viewModel.replaceCustomTimetableEntries(deepLinkEntries)
                    pendingDeepLinkTimetable = null
                    viewModel.openSubScreen(DarajaSubScreen.TIMETABLE)
                    val okMsg = when (uiState.language) {
                        AppLanguage.ARABIC -> "تم استيراد وحفظ الجدول وتحديث الويدجت!"
                        AppLanguage.FRENCH -> "Emploi du temps importé et widget mis à jour !"
                        AppLanguage.ENGLISH -> "Timetable imported and widget updated!"
                    }
                    runCatching { Toast.makeText(context, okMsg, Toast.LENGTH_SHORT).show() }
                }
            )
        }

        // Sequential Step-by-Step Permission Wizard (Notifications -> Battery -> Exact Alarms -> OEM Autostart)
        val activeWizardStep = wizardSteps.getOrNull(wizardStepIndex)
        if (showPermissionOnboarding &&
            activeWizardStep != null &&
            !showSplash &&
            uiState.isLoggedIn &&
            hasAcceptedPrivacyOnboarding &&
            !showEminhaPortal
        ) {
            PermissionOnboardingBottomSheet(
                step = activeWizardStep,
                stepIndex = wizardStepIndex,
                totalSteps = wizardSteps.size,
                stepGranted = wizardJustGranted,
                onEnableStep = {
                    when (activeWizardStep) {
                        com.example.ui.components.DarajaPermissionStep.NOTIFICATIONS -> {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                if (DarajaPermissionHelper.isNotificationPermanentlyDenied(context)) {
                                    DarajaPermissionHelper.openNotificationSettings(context)
                                } else {
                                    DarajaPermissionHelper.markNotificationAskedOnce(context)
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            } else {
                                advanceWizardOrFinish()
                            }
                        }
                        com.example.ui.components.DarajaPermissionStep.BATTERY -> {
                            DarajaPermissionHelper.openBatteryOptimizationSettings(context)
                        }
                        com.example.ui.components.DarajaPermissionStep.EXACT_ALARMS -> {
                            DarajaPermissionHelper.openExactAlarmSettings(context)
                        }
                        com.example.ui.components.DarajaPermissionStep.OEM_AUTOSTART -> {
                            val opened = com.example.background.DarajaBackgroundHelper.openOemAutostartDirect(context)
                            if (!opened) {
                                DarajaPermissionHelper.openAppDetailsSettings(context)
                            }
                        }
                    }
                },
                onConfirmOemAndNext = {
                    DarajaPermissionHelper.setOemAutostartConfirmed(context, true)
                    oemAutostartConfirmed = true
                    advanceWizardOrFinish()
                },
                onSkipStep = {
                    if (activeWizardStep == com.example.ui.components.DarajaPermissionStep.OEM_AUTOSTART) {
                        DarajaPermissionHelper.setOemAutostartConfirmed(context, true)
                        oemAutostartConfirmed = true
                    }
                    advanceWizardOrFinish()
                },
                onDismissAll = {
                    DarajaPermissionHelper.setOnboardingDismissed(context, true)
                    showPermissionOnboarding = false
                    wizardJustGranted = false
                    permissionWizardFinished = true
                }
            )
        }

        // First-Login Biometric Lock Opt-In Dialog — STRICTLY LAST after Permission Wizard completes/skips
        val hasEnrolledBiometrics = remember(showPermissionOnboarding, permissionWizardFinished, uiState.showBiometricOptInDialog) {
            com.example.security.BiometricLockHelper.hasEnrolledBiometrics(context)
        }
        LaunchedEffect(uiState.showBiometricOptInDialog, permissionWizardFinished, hasEnrolledBiometrics) {
            if (uiState.showBiometricOptInDialog && permissionWizardFinished && !hasEnrolledBiometrics) {
                viewModel.declineBiometricOptIn()
            }
        }
        if (uiState.showBiometricOptInDialog &&
            hasEnrolledBiometrics &&
            !showSplash &&
            uiState.isLoggedIn &&
            hasAcceptedPrivacyOnboarding &&
            !showEminhaPortal &&
            !showPermissionOnboarding &&
            permissionWizardFinished
        ) {
            val palette = LocalDarajaPalette.current
            val optInTitle = when (uiState.language) {
                AppLanguage.ARABIC -> "تفعيل القفل بالبصمة أو الوجه"
                AppLanguage.FRENCH -> "Activer le verrouillage biométrique"
                AppLanguage.ENGLISH -> "Enable Biometric App Lock"
            }
            val optInBody = when (uiState.language) {
                AppLanguage.ARABIC -> "تفعيل القفل بالبصمة أو الوجه لحماية حسابك عند فتح التطبيق؟"
                AppLanguage.FRENCH -> "Voulez-vous activer le déverrouillage par empreinte ou visage pour protéger votre compte ?"
                AppLanguage.ENGLISH -> "Enable fingerprint or face unlock to protect your account when reopening the app?"
            }
            val enableText = when (uiState.language) {
                AppLanguage.ARABIC -> "تفعيل"
                AppLanguage.FRENCH -> "Activer"
                AppLanguage.ENGLISH -> "Enable"
            }
            val notNowText = when (uiState.language) {
                AppLanguage.ARABIC -> "ليس الآن"
                AppLanguage.FRENCH -> "Plus tard"
                AppLanguage.ENGLISH -> "Not now"
            }
            AlertDialog(
                onDismissRequest = viewModel::declineBiometricOptIn,
                containerColor = palette.surface,
                shape = RoundedCornerShape(24.dp),
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Fingerprint,
                        contentDescription = null,
                        tint = palette.green,
                        modifier = Modifier.size(34.dp)
                    )
                },
                title = {
                    Text(
                        text = optInTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.ink
                    )
                },
                text = {
                    Text(
                        text = optInBody,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.muted
                    )
                },
                confirmButton = {
                    Button(
                        onClick = viewModel::acceptBiometricOptIn,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.green,
                            contentColor = if (palette.isDark) Color(0xFF061610) else Color.White
                        ),
                        modifier = Modifier.testTag("biometric_opt_in_enable")
                    ) {
                        Text(enableText)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = viewModel::declineBiometricOptIn,
                        modifier = Modifier.testTag("biometric_opt_in_skip")
                    ) {
                        Text(notNowText, color = palette.muted)
                    }
                }
            )
        }

        // Animated In-App Update Banner (slides smoothly from top when newer GitHub release exists)
        val availableUpdate = (silentUpdateResult as? UpdateCheckResult.UpdateAvailable)?.takeIf {
            com.example.updates.SemanticVersion.isNewerVersion(
                it.release.cleanVersion,
                appVersionInfo.normalizedName
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .zIndex(60f),
            contentAlignment = Alignment.TopCenter
        ) {
            AnimatedInAppUpdateBanner(
                visible = availableUpdate != null &&
                    !updateBannerDismissedForSession &&
                    !showSplash &&
                    !uiState.isAppLocked &&
                    !showEminhaPortal &&
                    !showTopLevelUpdatesSheet,
                remoteVersion = availableUpdate?.release?.cleanVersion.orEmpty(),
                onUpdateClick = { showTopLevelUpdatesSheet = true },
                onDismiss = { updateBannerDismissedForSession = true },
                modifier = Modifier.widthIn(max = 560.dp)
            )
        }

        // Centered 3D Animated Post-Update Celebration Dialog (first launch after update)
        if (showUpdateCelebrationDialog &&
            !showSplash &&
            !uiState.isAppLocked &&
            !showEminhaPortal &&
            !showTopLevelUpdatesSheet
        ) {
            UpdateSuccessDialog(
                versionName = appVersionInfo.normalizedName,
                versionCode = appVersionInfo.versionCode,
                onExploreWhatsNew = {
                    AppUpdatePreferences.markVersionAsSeen(context, appVersionInfo)
                    showUpdateCelebrationDialog = false
                    showTopLevelUpdatesSheet = true
                },
                onLater = {
                    AppUpdatePreferences.markVersionAsSeen(context, appVersionInfo)
                    showUpdateCelebrationDialog = false
                }
            )
        }

        // Top-level Updates / What's New Sheet (opened from notification deep-link, celebration dialog, or top banner)
        if (showTopLevelUpdatesSheet) {
            WhatsNewBottomSheet(
                versionName = appVersionInfo.normalizedName,
                versionCode = appVersionInfo.versionCode,
                initialUpdateState = silentUpdateResult,
                autoCheckOnOpen = silentUpdateResult is UpdateCheckResult.Idle,
                onDismiss = { showTopLevelUpdatesSheet = false }
            )
        }

        // One-time Daraja AI feature spotlight popup (never interrupts login, onboarding, permissions, or updates)
        if (!hasSeenAiSpotlight &&
            uiState.isLoggedIn &&
            !showSplash &&
            !uiState.isAppLocked &&
            hasAcceptedPrivacyOnboarding &&
            !showEminhaPortal &&
            !showPermissionOnboarding &&
            permissionWizardFinished &&
            !uiState.showBiometricOptInDialog &&
            !showUpdateCelebrationDialog &&
            !showTopLevelUpdatesSheet &&
            uiState.activeSubScreen == DarajaSubScreen.NONE &&
            selectedTab == DarajaTab.HOME
        ) {
            com.example.ai.DarajaAiSpotlightDialog(
                appLang = uiState.language,
                onTryNow = {
                    com.example.ai.DarajaAiSpotlightPreferences.markSpotlightSeen(context)
                    hasSeenAiSpotlight = true
                    viewModel.openSubScreen(DarajaSubScreen.AI_ASSISTANT)
                },
                onLater = {
                    com.example.ai.DarajaAiSpotlightPreferences.markSpotlightSeen(context)
                    hasSeenAiSpotlight = true
                }
            )
        }

        // Circular Theme Reveal Wave (950ms silky radial wash from exact tap coordinates)
        CircularThemeWave(
            event = activeThemeWave,
            onFinished = { finishedId ->
                if (activeThemeWave?.id == finishedId) {
                    activeThemeWave = null
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .zIndex(200f)
        )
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
    val isDark = LocalIsDarkTheme.current
    val borderColor = if (isDark) MatteDarkBorder else MatteCardBorder

    val lang = com.example.ui.theme.LocalAppLanguage.current
    val (text, isError) = when (notice) {
        is BannerNotice.ClassifiedFailure -> strings.serverDownError to true
        is BannerNotice.StepFailure -> strings.serverDownError to true
        is BannerNotice.SchemaMismatch -> strings.schemaValidationError to true
        is BannerNotice.UnverifiedFeature -> strings.notPublishedYet to false
        is BannerNotice.ServerDown -> strings.serverDownError to false
        is BannerNotice.NoNetwork -> strings.noNetworkError to false
        is BannerNotice.SessionExpired -> when (lang) {
            com.example.i18n.AppLanguage.ARABIC ->
                "انتهت صلاحية الجلسة — بياناتك المحفوظة معروضة، اضغط لتحديث الدخول"
            com.example.i18n.AppLanguage.FRENCH ->
                "Session expirée — données en cache affichées, appuyez pour vous reconnecter"
            com.example.i18n.AppLanguage.ENGLISH ->
                "Session expired — cached data stays visible. Tap to refresh login."
        } to false
        is BannerNotice.WrongCredentials -> strings.wrongCredentialsError to true
    }
    val actionLabel = if (notice is BannerNotice.SessionExpired) {
        when (lang) {
            com.example.i18n.AppLanguage.ARABIC -> "تحديث الدخول"
            com.example.i18n.AppLanguage.FRENCH -> "Reconnecter"
            com.example.i18n.AppLanguage.ENGLISH -> "Refresh login"
        }
    } else {
        strings.retryButton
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
                    text = actionLabel,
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

/**
 * Minimal lifecycle-safe connectivity observer backed by `ConnectivityManager.NetworkCallback`
 * (reuses already-declared `ACCESS_NETWORK_STATE` permission; no new dependencies or permissions).
 */
@Composable
private fun rememberIsNetworkAvailable(
    lifecycleOwner: androidx.lifecycle.LifecycleOwner,
    fallbackCheck: () -> Boolean
): Boolean {
    val context = LocalContext.current
    var isConnected by remember { mutableStateOf(fallbackCheck()) }

    DisposableEffect(context, lifecycleOwner) {
        val cm = context.getSystemService(ConnectivityManager::class.java)

        fun queryConnected(): Boolean = try {
            if (cm == null) {
                fallbackCheck()
            } else {
                val network = cm.activeNetwork
                val caps = network?.let { cm.getNetworkCapabilities(it) }
                caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
            }
        } catch (_: Exception) {
            fallbackCheck()
        }

        isConnected = queryConnected()

        val networkCallback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                isConnected = queryConnected()
            }

            override fun onLost(network: Network) {
                val active = cm?.activeNetwork
                isConnected = if (active == null || active == network) false else queryConnected()
            }

            override fun onCapabilitiesChanged(
                network: Network,
                networkCapabilities: NetworkCapabilities
            ) {
                isConnected = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            }
        }

        val registered = if (cm != null) {
            runCatching { cm.registerDefaultNetworkCallback(networkCallback) }.isSuccess
        } else {
            false
        }

        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isConnected = queryConnected()
            }
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            if (registered && cm != null) {
                runCatching { cm.unregisterNetworkCallback(networkCallback) }
            }
        }
    }

    return isConnected
}
