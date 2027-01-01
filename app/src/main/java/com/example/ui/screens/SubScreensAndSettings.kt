package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Feedback
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import android.app.AlarmManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.compose.material.icons.rounded.AlarmOn
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.NotificationsActive
import com.example.R
import com.example.background.DarajaBackgroundHelper
import androidx.compose.material.icons.rounded.Widgets
import com.example.ui.components.Daraja3DPngIcon
import com.example.ui.components.DarajaClayStyle
import com.example.ui.components.WidgetCustomizationDialog
import com.example.ui.components.darajaSectionReveal
import com.example.ui.components.darajaTactile
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Update
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.api.EstimatedAverageCalculator
import com.example.api.VerbatimNumber
import com.example.i18n.AppLanguage
import com.example.i18n.BidiText
import com.example.ui.components.AuroraStateIllustration
import com.example.ui.components.DarajaLoadingSkeleton
import com.example.ui.components.DarajaScreenHeader
import com.example.ui.components.GlassCard
import com.example.ui.components.OfficialSourceHeader
import com.example.ui.components.VerbatimCircularAverageRing
import com.example.ui.components.VerbatimGradeBadge
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDarajaPalette
import com.example.ui.theme.LocalDarajaStrings
import com.example.ui.theme.TabularGradeTextStyle
import com.example.viewmodel.DarajaSubScreen
import com.example.viewmodel.DarajaUiState
import com.example.viewmodel.StepStatus
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: DarajaUiState,
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleTheme: (Boolean) -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit = {},
    onSelectAccentPalette: (com.example.ui.theme.DarajaAccentPalette) -> Unit = {},
    onSelectNotificationSound: (com.example.notifications.DarajaNotificationSound) -> Unit = {},
    onConfigurePin: (String) -> Unit,
    onDisablePin: () -> Unit,
    onToggleScreenshotProtection: (Boolean) -> Unit = {},
    onToggleBiometricLock: (Boolean) -> Unit = {},
    onToggleNotifications: (Boolean) -> Unit,
    onCheckGradesNow: () -> Unit,
    onOpenSubScreen: (DarajaSubScreen) -> Unit = {},
    onOpenPermissionsOnboarding: () -> Unit = {},
    onOpenTimetable: () -> Unit = {},
    onCheckForUpdates: () -> Unit = {},
    tactileFeedbackEnabled: Boolean = true,
    onToggleTactileFeedback: (Boolean) -> Unit = {},
    onWipeAndLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalDarajaStrings.current
    val palette = LocalDarajaPalette.current
    val lang = LocalAppLanguage.current
    val isArabic = lang == AppLanguage.ARABIC

    var activeHub by remember { mutableStateOf<SettingsHubCategory?>(null) }
    var showPinSetupInput by rememberSaveable { mutableStateOf(false) }
    var newPinValue by remember { mutableStateOf("") }
    var showDiagnostics by rememberSaveable { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showTelegramDialog by remember { mutableStateOf(false) }
    var showPrivacyPolicyDialog by remember { mutableStateOf(false) }
    var showWhatsNewSheet by remember { mutableStateOf(false) }
    var showAccentSheet by remember { mutableStateOf(false) }
    var showSoundSheet by remember { mutableStateOf(false) }
    var showWidgetCustomizationDialog by remember { mutableStateOf(false) }
    var widgetAppearanceTick by remember { mutableStateOf(0) }
    val settingsContext = androidx.compose.ui.platform.LocalContext.current
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val appVersionInfo = remember(settingsContext) {
        com.example.updates.AppVersionInfo.current(settingsContext)
    }
    val appVersionName = appVersionInfo.normalizedName
    val appVersionCode = appVersionInfo.versionCode

    BackHandler(enabled = activeHub != null) {
        activeHub = null
    }

    var isNotifGranted by remember {
        mutableStateOf(DarajaBackgroundHelper.isNotificationsEnabled(settingsContext))
    }
    var isBatteryUnrestricted by remember {
        mutableStateOf(DarajaBackgroundHelper.isIgnoringBatteryOptimizations(settingsContext))
    }
    var canExactAlarm by remember {
        mutableStateOf(DarajaBackgroundHelper.canScheduleExactAlarms(settingsContext))
    }
    var canInstallUnknownApps by remember {
        mutableStateOf(com.example.ui.components.DarajaPermissionHelper.canRequestPackageInstalls(settingsContext))
    }
    var lastAutoBookRun by remember {
        mutableStateOf(DarajaBackgroundHelper.getLastAutoBookingRun(settingsContext))
    }
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                isNotifGranted = DarajaBackgroundHelper.isNotificationsEnabled(settingsContext)
                isBatteryUnrestricted = DarajaBackgroundHelper.isIgnoringBatteryOptimizations(settingsContext)
                canExactAlarm = DarajaBackgroundHelper.canScheduleExactAlarms(settingsContext)
                canInstallUnknownApps = com.example.ui.components.DarajaPermissionHelper.canRequestPackageInstalls(settingsContext)
                lastAutoBookRun = DarajaBackgroundHelper.getLastAutoBookingRun(settingsContext)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val basic = uiState.basicInfo
    val detailed = uiState.detailedInfo
    val studentName = remember(basic, detailed, isArabic) {
        when {
            basic != null -> if (isArabic) "${basic.prenomArabe} ${basic.nomArabe}" else "${basic.prenomLatin} ${basic.nomLatin}"
            detailed != null -> if (isArabic) "${detailed.individuPrenomArabe} ${detailed.individuNomArabe}" else "${detailed.individuPrenomLatin} ${detailed.individuNomLatin}"
            else -> ""
        }.trim()
    }
    val regNum = detailed?.numeroInscription ?: uiState.selectedEnrollment?.numeroInscription

    val themeShort = when (uiState.themeMode) {
        AppThemeMode.DARK -> when (lang) {
            AppLanguage.ARABIC -> "داكن"
            AppLanguage.FRENCH -> "Sombre"
            AppLanguage.ENGLISH -> "Dark"
        }
        AppThemeMode.LIGHT -> when (lang) {
            AppLanguage.ARABIC -> "فاتح"
            AppLanguage.FRENCH -> "Clair"
            AppLanguage.ENGLISH -> "Light"
        }
        AppThemeMode.SYSTEM -> when (lang) {
            AppLanguage.ARABIC -> "تلقائي"
            AppLanguage.FRENCH -> "Système"
            AppLanguage.ENGLISH -> "Auto"
        }
    }
    val darkStatusSubtitle = when (uiState.themeMode) {
        AppThemeMode.DARK -> when (lang) {
            AppLanguage.ARABIC -> "مفعّل"
            AppLanguage.FRENCH -> "Activé"
            AppLanguage.ENGLISH -> "Enabled"
        }
        AppThemeMode.LIGHT -> when (lang) {
            AppLanguage.ARABIC -> "معطّل"
            AppLanguage.FRENCH -> "Désactivé"
            AppLanguage.ENGLISH -> "Disabled"
        }
        AppThemeMode.SYSTEM -> when (lang) {
            AppLanguage.ARABIC -> "يتبع النظام حالياً"
            AppLanguage.FRENCH -> "Suit le système"
            AppLanguage.ENGLISH -> "Following system"
        }
    }
    val currentAccent = uiState.accentPalette
    val currentAccentDot = if (palette.isDark) currentAccent.darkPrimary else currentAccent.lightPrimary
    val currentAccentName = when (lang) {
        AppLanguage.ARABIC -> currentAccent.labelAr
        AppLanguage.FRENCH -> currentAccent.labelFr
        AppLanguage.ENGLISH -> currentAccent.labelEn
    }
    val missingPermsCount = listOf(
        isNotifGranted,
        canExactAlarm,
        isBatteryUnrestricted,
        canInstallUnknownApps
    ).count { !it }
    val allPermsReady = missingPermsCount == 0

    val aboutTitle = when (lang) {
        AppLanguage.ARABIC -> "حول التطبيق"
        AppLanguage.FRENCH -> "À propos de Daraja"
        AppLanguage.ENGLISH -> "About Daraja"
    }
    val versionText = when (lang) {
        AppLanguage.ARABIC -> "الإصدار $appVersionName"
        AppLanguage.FRENCH -> "Version $appVersionName"
        AppLanguage.ENGLISH -> "Version $appVersionName"
    }
    val disclaimerP1 = when (lang) {
        AppLanguage.ARABIC -> "درجة (Daraja) هو تطبيق غير رسمي ومستقل ومفتوح المصدر تم تطويره لتسهيل تجربة الطالب، ولا يتبع أو يُمثّل وزارة التعليم العالي والبحث العلمي (MESRS) أو منصة PROGRES / WebEtu أو الديوان الوطني للخدمات الجامعية (ONOU)."
        AppLanguage.FRENCH -> "Daraja est une application non officielle, indépendante et open-source développée pour faciliter la vie étudiante. Elle n'est ni affiliée ni représentative du MESRS, de PROGRES / WebEtu ou de l'ONOU."
        AppLanguage.ENGLISH -> "Daraja is an unofficial, independent, open-source student companion app and is not affiliated with or representing MESRS, PROGRES / WebEtu, or ONOU."
    }
    val disclaimerP2 = when (lang) {
        AppLanguage.ARABIC -> "يتصل التطبيق مباشرة من جهاز الطالب بالخوادم الرسمية باستخدام بيانات حسابه الخاصة، وتُحفظ الجلسة والبيانات محليًا ومشفرة داخل الهاتف فقط."
        AppLanguage.FRENCH -> "L'application se connecte directement depuis l'appareil de l'étudiant aux serveurs officiels. La session et les données sont stockées localement et chiffrées sur le téléphone uniquement."
        AppLanguage.ENGLISH -> "The app connects directly from your device to official servers using your own credentials. Session tokens and data are stored locally and encrypted on your phone only."
    }
    val disclaimerP3 = when (lang) {
        AppLanguage.ARABIC -> "تبقى المنصات الرسمية هي المرجع المعتمد لأي قرارات أكاديمية أو حجوزات أو طعون."
        AppLanguage.FRENCH -> "Les plateformes officielles restent la seule référence pour toute décision académique, réservation ou recours."
        AppLanguage.ENGLISH -> "Official platforms remain the authoritative reference for any academic decisions, bookings, or appeals."
    }

    // Dynamic 1-line summaries for the 7 clean, focused categories
    val appearanceSummary = "$themeShort • $currentAccentName"
    val languageSummary = uiState.language.nativeLabel
    val securitySummary = buildList {
        if (uiState.isBiometricLockEnabled) {
            add(when (lang) { AppLanguage.ARABIC -> "بصمة"; AppLanguage.FRENCH -> "Biométrie"; AppLanguage.ENGLISH -> "Biometric" })
        }
        if (uiState.isPinConfigured) add("PIN")
        if (uiState.screenshotProtectionEnabled) {
            add(when (lang) { AppLanguage.ARABIC -> "حماية الشاشة"; AppLanguage.FRENCH -> "Anti-capture"; AppLanguage.ENGLISH -> "No screenshots" })
        }
        if (isEmpty()) {
            add(when (lang) { AppLanguage.ARABIC -> "تشفير AES-256"; AppLanguage.FRENCH -> "Chiffré AES-256"; AppLanguage.ENGLISH -> "AES-256 local" })
        }
    }.joinToString(" • ")
    val notifSummary = if (!uiState.notificationsEnabled) {
        when (lang) { AppLanguage.ARABIC -> "معطّلة"; AppLanguage.FRENCH -> "Désactivées"; AppLanguage.ENGLISH -> "Disabled" }
    } else if (allPermsReady) {
        when (lang) { AppLanguage.ARABIC -> "مفعّلة • جاهز"; AppLanguage.FRENCH -> "Activées • Prêt"; AppLanguage.ENGLISH -> "Active • Ready" }
    } else {
        when (lang) { AppLanguage.ARABIC -> "صلاحيات مفقودة ($missingPermsCount)"; AppLanguage.FRENCH -> "$missingPermsCount permission(s) à régler"; AppLanguage.ENGLISH -> "$missingPermsCount permission(s) to fix" }
    }
    val currentWidgetAppearance = remember(settingsContext, widgetAppearanceTick) {
        com.example.widgets.DarajaWidgetSnapshotStore.getWidgetAppearance(settingsContext)
    }
    val widgetSummary = "${currentWidgetAppearance.theme.label(lang)} • ${currentWidgetAppearance.shape.label(lang)} • ${currentWidgetAppearance.opacity.label(lang)}"
    val toolsSummary = when (lang) {
        AppLanguage.ARABIC -> "الـ Widgets، شهادة PDF، مساعد المنحة"
        AppLanguage.FRENCH -> "Widgets, certificat PDF, bourse"
        AppLanguage.ENGLISH -> "Widgets, PDF certificate, scholarship"
    }
    val updatesSummary = when (lang) {
        AppLanguage.ARABIC -> "الإصدار الحالي v$appVersionName • #$appVersionCode"
        AppLanguage.FRENCH -> "Actuelle v$appVersionName • #$appVersionCode"
        AppLanguage.ENGLISH -> "Current v$appVersionName • #$appVersionCode"
    }
    val aboutSummary = when (lang) {
        AppLanguage.ARABIC -> "البلاغات، البريد، تلغرام، GitHub"
        AppLanguage.FRENCH -> "Support, e-mail, Telegram, GitHub"
        AppLanguage.ENGLISH -> "Feedback, email, Telegram, GitHub"
    }

    val themeWaveTrigger = com.example.ui.components.LocalThemeWaveTrigger.current
    var darkToggleOrigin by remember { mutableStateOf(Offset.Zero) }
    val tactile = com.example.ui.components.rememberDarajaTactileController()
    val layoutDir = LocalLayoutDirection.current
    val dirSign = if (layoutDir == LayoutDirection.Rtl) -1 else 1

    AnimatedContent(
        targetState = activeHub,
        transitionSpec = {
            val pushing = targetState != null
            val enterOffset = if (pushing) dirSign else -dirSign
            val exitOffset = -enterOffset
            (slideInHorizontally(
                animationSpec = tween(durationMillis = 260, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)),
                initialOffsetX = { fullWidth -> enterOffset * (fullWidth / 4) }
            ) + fadeIn(tween(durationMillis = 220))) togetherWith
                (slideOutHorizontally(
                    animationSpec = tween(durationMillis = 210, easing = CubicBezierEasing(0.4f, 0f, 1f, 1f)),
                    targetOffsetX = { fullWidth -> exitOffset * (fullWidth / 5) }
                ) + fadeOut(tween(durationMillis = 150)))
        },
        label = "settings_subpage_transition",
        modifier = modifier.fillMaxWidth()
    ) { currentHub ->
        when (currentHub) {
            null -> {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DarajaScreenHeader(
                        title = if (isArabic) "الإعدادات" else strings.settingsScreenTitle,
                        lastSyncedIso = uiState.lastSyncedIso,
                        isStaleOffline = uiState.isStaleOffline,
                        leadingIconResId = R.drawable.ic_3d_settings
                    )

                    // Compact Student Profile / Digital Student Card anchor
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = palette.surface.copy(alpha = if (palette.isDark) 0.92f else 0.96f),
                        border = BorderStroke(1.dp, palette.border.copy(alpha = if (palette.isDark) 0.85f else 0.9f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .darajaSectionReveal(index = 0)
                            .clip(RoundedCornerShape(24.dp))
                            .darajaTactile(onClick = { onOpenSubScreen(DarajaSubScreen.STUDENT_CARD) })
                            .testTag("settings_open_student_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(13.dp)
                        ) {
                            Daraja3DPngIcon(resId = R.drawable.ic_3d_profile, size = 48.dp)
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (studentName.isNotBlank()) BidiText.auto(studentName) else strings.digitalCardTitle,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = palette.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (!regNum.isNullOrBlank()) BidiText.ltr(regNum) else strings.digitalCardSubtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.muted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = null,
                                tint = palette.muted,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    // 7 Focused Full-Page Category Cards (each with a unique icon!)
                    SettingsHubCard(
                        iconResId = R.drawable.ic_3d_theme,
                        title = when (lang) {
                            AppLanguage.ARABIC -> "المظهر"
                            AppLanguage.FRENCH -> "Apparence"
                            AppLanguage.ENGLISH -> "Appearance"
                        },
                        subtitle = appearanceSummary,
                        staggerIndex = 1,
                        testTag = "settings_hub_appearance",
                        onClick = { activeHub = SettingsHubCategory.APPEARANCE }
                    )

                    SettingsHubCard(
                        iconResId = R.drawable.ic_3d_language,
                        title = when (lang) {
                            AppLanguage.ARABIC -> "اللغة"
                            AppLanguage.FRENCH -> "Langue"
                            AppLanguage.ENGLISH -> "Language"
                        },
                        subtitle = languageSummary,
                        staggerIndex = 2,
                        testTag = "settings_hub_language",
                        onClick = { activeHub = SettingsHubCategory.LANGUAGE }
                    )

                    SettingsHubCard(
                        iconResId = R.drawable.ic_3d_security,
                        title = when (lang) {
                            AppLanguage.ARABIC -> "الأمان والخصوصية"
                            AppLanguage.FRENCH -> "Sécurité & Confidentialité"
                            AppLanguage.ENGLISH -> "Security & Privacy"
                        },
                        subtitle = securitySummary,
                        badgeText = if (uiState.isBiometricLockEnabled || uiState.isPinConfigured) {
                            when (lang) { AppLanguage.ARABIC -> "محمي"; AppLanguage.FRENCH -> "Protégé"; AppLanguage.ENGLISH -> "Protected" }
                        } else null,
                        badgeOk = true,
                        staggerIndex = 3,
                        testTag = "settings_hub_security",
                        onClick = { activeHub = SettingsHubCategory.SECURITY }
                    )

                    SettingsHubCard(
                        iconResId = R.drawable.ic_3d_notifications,
                        title = when (lang) {
                            AppLanguage.ARABIC -> "الإشعارات والخلفية"
                            AppLanguage.FRENCH -> "Notifications & Arrière-plan"
                            AppLanguage.ENGLISH -> "Notifications & Background"
                        },
                        subtitle = notifSummary,
                        badgeText = if (allPermsReady) {
                            when (lang) { AppLanguage.ARABIC -> "جاهز"; AppLanguage.FRENCH -> "Prêt"; AppLanguage.ENGLISH -> "Ready" }
                        } else {
                            when (lang) { AppLanguage.ARABIC -> "ضبط ($missingPermsCount)"; AppLanguage.FRENCH -> "Fix ($missingPermsCount)"; AppLanguage.ENGLISH -> "Fix ($missingPermsCount)" }
                        },
                        badgeOk = allPermsReady,
                        staggerIndex = 4,
                        testTag = "settings_hub_notifications",
                        onClick = { activeHub = SettingsHubCategory.NOTIFICATIONS }
                    )

                    SettingsHubVectorCard(
                        icon = Icons.Rounded.Widgets,
                        title = when (lang) {
                            AppLanguage.ARABIC -> "الأدوات والويدجت"
                            AppLanguage.FRENCH -> "Outils & Widgets"
                            AppLanguage.ENGLISH -> "Tools & Widgets"
                        },
                        subtitle = toolsSummary,
                        staggerIndex = 5,
                        testTag = "settings_hub_tools",
                        onClick = { activeHub = SettingsHubCategory.TOOLS_WIDGETS }
                    )

                    SettingsHubCard(
                        iconResId = R.drawable.ic_3d_updates,
                        title = when (lang) {
                            AppLanguage.ARABIC -> "الإصدار والتحديثات"
                            AppLanguage.FRENCH -> "Version & Mises à jour"
                            AppLanguage.ENGLISH -> "Version & Updates"
                        },
                        subtitle = updatesSummary,
                        staggerIndex = 6,
                        testTag = "settings_hub_updates",
                        onClick = { activeHub = SettingsHubCategory.UPDATES }
                    )

                    SettingsHubCard(
                        iconResId = R.drawable.ic_3d_support,
                        title = when (lang) {
                            AppLanguage.ARABIC -> "حول التطبيق والدعم"
                            AppLanguage.FRENCH -> "À propos & Support"
                            AppLanguage.ENGLISH -> "About & Support"
                        },
                        subtitle = aboutSummary,
                        staggerIndex = 7,
                        testTag = "settings_hub_about",
                        onClick = { activeHub = SettingsHubCategory.ABOUT }
                    )

                    // Subtle version footer
                    Text(
                        text = "درجة | Daraja • ${BidiText.ltr("v$appVersionName")}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = palette.muted.copy(alpha = 0.78f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 4.dp)
                    )
                }
            }

            SettingsHubCategory.APPEARANCE -> {
                SettingsSubPageScaffold(
                    title = when (lang) {
                        AppLanguage.ARABIC -> "المظهر"
                        AppLanguage.FRENCH -> "Apparence"
                        AppLanguage.ENGLISH -> "Appearance"
                    },
                    subtitle = appearanceSummary,
                    iconResId = R.drawable.ic_3d_theme,
                    onBack = { activeHub = null }
                ) {
                    // Light / Dark Mode toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val nextDark = !palette.isDark
                                tactile.tap()
                                themeWaveTrigger(darkToggleOrigin, nextDark)
                                onToggleTheme(nextDark)
                                onSelectThemeMode(if (nextDark) AppThemeMode.DARK else AppThemeMode.LIGHT)
                            }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            SettingsVectorBadge(icon = Icons.Rounded.DarkMode)
                            Column {
                                Text(
                                    text = when (lang) {
                                        AppLanguage.ARABIC -> "الوضع الفاتح / الداكن"
                                        AppLanguage.FRENCH -> "Mode clair / sombre"
                                        AppLanguage.ENGLISH -> "Light / Dark Mode"
                                    },
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.ink
                                )
                                Text(text = darkStatusSubtitle, style = MaterialTheme.typography.labelSmall, color = palette.muted)
                            }
                        }
                        DarajaPillToggle(
                            checked = palette.isDark,
                            onCheckedChange = { checked ->
                                themeWaveTrigger(darkToggleOrigin, checked)
                                onToggleTheme(checked)
                                onSelectThemeMode(if (checked) AppThemeMode.DARK else AppThemeMode.LIGHT)
                            },
                            onCenterPositioned = { darkToggleOrigin = it },
                            testTag = "dark_mode_pill_toggle"
                        )
                    }

                    // 3-chip mode selector (Auto / Light / Dark)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.surface2)
                            .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val modes = listOf(
                            AppThemeMode.SYSTEM to (if (isArabic) "تلقائي" else if (lang == AppLanguage.FRENCH) "Système" else "Auto"),
                            AppThemeMode.LIGHT to (if (isArabic) "فاتح" else if (lang == AppLanguage.FRENCH) "Clair" else "Light"),
                            AppThemeMode.DARK to (if (isArabic) "داكن" else if (lang == AppLanguage.FRENCH) "Sombre" else "Dark")
                        )
                        modes.forEach { (mode, label) ->
                            val active = uiState.themeMode == mode
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(if (active) palette.green else Color.Transparent)
                                    .clickable {
                                        tactile.tap()
                                        if (mode == AppThemeMode.DARK || mode == AppThemeMode.LIGHT) {
                                            themeWaveTrigger(darkToggleOrigin, mode == AppThemeMode.DARK)
                                        }
                                        onSelectThemeMode(mode)
                                    }
                                    .testTag("theme_mode_${mode.code}")
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (active) {
                                        if (palette.isDark) Color(0xFF061610) else Color.White
                                    } else {
                                        palette.muted
                                    },
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    SettingsHubDivider()

                    // 8 Accent Colors picker
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { showAccentSheet = true }
                            .padding(vertical = 4.dp)
                            .testTag("settings_accent_picker_row"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Daraja3DPngIcon(resId = R.drawable.ic_3d_palette, size = 38.dp)
                            Column {
                                Text(
                                    text = when (lang) {
                                        AppLanguage.ARABIC -> "الألوان الرئيسية الـ 8"
                                        AppLanguage.FRENCH -> "8 couleurs principales"
                                        AppLanguage.ENGLISH -> "8 Accent Colors"
                                    },
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.ink
                                )
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(currentAccentDot))
                                    Text(text = currentAccentName, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = palette.muted)
                                }
                            }
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null, tint = palette.muted, modifier = Modifier.size(20.dp))
                    }

                    SettingsHubDivider()

                    // Sound & Tactile Haptics toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleTactileFeedback(!tactileFeedbackEnabled) }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            SettingsVectorBadge(icon = Icons.Rounded.Vibration)
                            Column {
                                Text(
                                    text = when (lang) {
                                        AppLanguage.ARABIC -> "الصوت والاهتزاز اللمسي"
                                        AppLanguage.FRENCH -> "Son et retour haptique"
                                        AppLanguage.ENGLISH -> "Sound & Tactile Haptics"
                                    },
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.ink
                                )
                                Text(
                                    text = when (lang) {
                                        AppLanguage.ARABIC -> "نقر خفيف واهتزاز ناعم عند لمس الأزرار"
                                        AppLanguage.FRENCH -> "Clic doux et vibration subtile au toucher"
                                        AppLanguage.ENGLISH -> "Soft click & light haptic feel on tap"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.muted
                                )
                            }
                        }
                        DarajaPillToggle(
                            checked = tactileFeedbackEnabled,
                            onCheckedChange = onToggleTactileFeedback,
                            testTag = "tactile_feedback_pill_toggle"
                        )
                    }
                }
            }

            SettingsHubCategory.LANGUAGE -> {
                SettingsSubPageScaffold(
                    title = when (lang) {
                        AppLanguage.ARABIC -> "اللغة"
                        AppLanguage.FRENCH -> "Langue"
                        AppLanguage.ENGLISH -> "Language"
                    },
                    subtitle = languageSummary,
                    iconResId = R.drawable.ic_3d_language,
                    onBack = { activeHub = null }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            SettingsVectorBadge(icon = Icons.Rounded.Language)
                            Column {
                                Text(
                                    text = strings.languageSection,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.ink
                                )
                                Text(text = uiState.language.nativeLabel, style = MaterialTheme.typography.labelSmall, color = palette.muted)
                            }
                        }
                        com.example.ui.components.GlassLanguageDropdownButton(
                            selectedLanguage = uiState.language,
                            onSelectLanguage = onSelectLanguage,
                            compact = false,
                            testTag = "settings_language_dropdown"
                        )
                    }

                    SettingsHubDivider()

                    // Dedicated interactive AR / FR / EN selection cards
                    val langOptions = listOf(
                        Triple(AppLanguage.ARABIC, "AR", "العربية • RTL"),
                        Triple(AppLanguage.FRENCH, "FR", "Français • LTR"),
                        Triple(AppLanguage.ENGLISH, "EN", "English • LTR")
                    )
                    langOptions.forEach { (optionLang, code, detail) ->
                        val active = uiState.language == optionLang
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (active) palette.greenSoft else palette.surface2,
                            border = BorderStroke(
                                width = if (active) 1.4.dp else 1.dp,
                                color = if (active) palette.green else palette.border
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .darajaTactile(onClick = { onSelectLanguage(optionLang) })
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(if (active) palette.green else palette.surface)
                                        .border(1.dp, if (active) palette.green else palette.border, RoundedCornerShape(11.dp))
                                ) {
                                    Text(
                                        text = code,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = if (active) Color.White else palette.ink
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = optionLang.nativeLabel,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (active) palette.green else palette.ink
                                    )
                                    Text(
                                        text = BidiText.ltr(detail),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.muted
                                    )
                                }
                                if (active) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = palette.green,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            SettingsHubCategory.SECURITY -> {
                SettingsSubPageScaffold(
                    title = when (lang) {
                        AppLanguage.ARABIC -> "الأمان والخصوصية"
                        AppLanguage.FRENCH -> "Sécurité & Confidentialité"
                        AppLanguage.ENGLISH -> "Security & Privacy"
                    },
                    subtitle = securitySummary,
                    iconResId = R.drawable.ic_3d_security,
                    onBack = { activeHub = null }
                ) {
                    // Biometric lock toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleBiometricLock(!uiState.isBiometricLockEnabled) }
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            SettingsVectorBadge(icon = Icons.Rounded.Fingerprint)
                            Column {
                                Text(
                                    text = when (lang) {
                                        AppLanguage.ARABIC -> "القفل بالبصمة أو الوجه"
                                        AppLanguage.FRENCH -> "Verrouillage biométrique"
                                        AppLanguage.ENGLISH -> "Fingerprint / Face Lock"
                                    },
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.ink
                                )
                                Text(
                                    text = when (lang) {
                                        AppLanguage.ARABIC -> "حماية الحساب تلقائياً عند فتح التطبيق"
                                        AppLanguage.FRENCH -> "Protège le compte à chaque ouverture"
                                        AppLanguage.ENGLISH -> "Protect account when reopening app"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.muted
                                )
                            }
                        }
                        DarajaPillToggle(
                            checked = uiState.isBiometricLockEnabled,
                            onCheckedChange = onToggleBiometricLock,
                            testTag = "biometric_lock_toggle_switch"
                        )
                    }

                    SettingsHubDivider()

                    // 4-digit PIN lock setup / disable (strictly `remember` for PIN input)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        SettingsVectorBadge(icon = Icons.Rounded.Lock)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isArabic) "القفل التلقائي (PIN)" else strings.appLockPinTitle,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.ink
                            )
                            Text(text = strings.appLockPinSubtitle, style = MaterialTheme.typography.labelSmall, color = palette.muted)
                        }
                    }

                    if (uiState.isPinConfigured) {
                        OutlinedButton(
                            onClick = onDisablePin,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, palette.pendingFg.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = palette.pendingBg,
                                contentColor = palette.pendingFg
                            ),
                            modifier = Modifier.fillMaxWidth().height(46.dp).testTag("disable_pin_button")
                        ) {
                            Text(strings.disablePinButton, color = palette.pendingFg, fontWeight = FontWeight.Bold)
                        }
                    } else if (showPinSetupInput) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = newPinValue,
                                onValueChange = { if (it.length <= 4 && it.all { ch -> ch.isDigit() }) newPinValue = it },
                                label = { Text(strings.pinDigitsLabel) },
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = palette.green,
                                    unfocusedBorderColor = palette.border,
                                    focusedContainerColor = palette.surface2,
                                    unfocusedContainerColor = palette.surface2,
                                    focusedTextColor = palette.ink,
                                    unfocusedTextColor = palette.ink
                                ),
                                modifier = Modifier.weight(1f).testTag("setup_pin_input")
                            )
                            Button(
                                onClick = {
                                    if (newPinValue.length == 4) {
                                        onConfigurePin(newPinValue)
                                        newPinValue = ""
                                        showPinSetupInput = false
                                    }
                                },
                                enabled = newPinValue.length == 4,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = palette.green, contentColor = Color.White),
                                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                                modifier = Modifier.height(48.dp).testTag("save_pin_button")
                            ) {
                                Text(strings.confirmButton, fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = { showPinSetupInput = true },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, palette.border),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = palette.surface2,
                                contentColor = palette.green
                            ),
                            modifier = Modifier.fillMaxWidth().height(46.dp).testTag("enable_pin_button")
                        ) {
                            Text(strings.setPinButton, color = palette.green, fontWeight = FontWeight.Bold)
                        }
                    }

                    SettingsHubDivider()

                    // Encrypted Student Document Wallet shortcut & note
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.greenSoft)
                            .clickable {
                                activeHub = null
                                onOpenSubScreen(DarajaSubScreen.DOCUMENT_WALLET)
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("settings_open_document_wallet"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Daraja3DPngIcon(resId = R.drawable.ic_3d_security, size = 36.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "خزنة وثائق الطالب (AES-256)"
                                    AppLanguage.FRENCH -> "Coffre documents (AES-256)"
                                    AppLanguage.ENGLISH -> "Student Document Wallet (AES-256)"
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.ink
                            )
                            Text(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "محلية 100% ومشفرة • تستخدم نفس قفل البصمة/PIN"
                                    AppLanguage.FRENCH -> "100% hors-ligne • Protégée par biométrie/PIN"
                                    AppLanguage.ENGLISH -> "100% offline • Uses your Biometric/PIN lock"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.green
                            )
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null, tint = palette.green, modifier = Modifier.size(20.dp))
                    }

                    SettingsHubDivider()

                    // Screenshot protection (FLAG_SECURE)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            SettingsVectorBadge(icon = Icons.Rounded.Shield)
                            Column {
                                Text(
                                    text = strings.screenshotProtectionActive,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.ink
                                )
                                Text(text = strings.aesGcmCacheActive, style = MaterialTheme.typography.labelSmall, color = palette.muted)
                            }
                        }
                        DarajaPillToggle(
                            checked = uiState.screenshotProtectionEnabled,
                            onCheckedChange = onToggleScreenshotProtection,
                            testTag = "flag_secure_toggle_switch"
                        )
                    }

                    SettingsHubDivider()

                    // Privacy Policy viewer
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .darajaTactile(onClick = { showPrivacyPolicyDialog = true })
                            .padding(vertical = 4.dp)
                            .testTag("settings_open_privacy_policy"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SettingsVectorBadge(icon = Icons.Rounded.Description)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "سياسة الخصوصية"
                                    AppLanguage.FRENCH -> "Politique de confidentialité"
                                    AppLanguage.ENGLISH -> "Privacy Policy"
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.ink
                            )
                            Text(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "اتصال مباشر • بدون إعلانات أو تتبّع"
                                    AppLanguage.FRENCH -> "HTTPS direct • Sans pub ni traceur"
                                    AppLanguage.ENGLISH -> "Direct HTTPS • Zero ads or trackers"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.muted
                            )
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null, tint = palette.muted, modifier = Modifier.size(20.dp))
                    }

                    SettingsHubDivider()

                    // Clear local data / Logout
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(
                                onClick = {
                                    activeHub = null
                                    onWipeAndLogout()
                                }
                            )
                            .padding(vertical = 4.dp)
                            .testTag("wipe_and_logout_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        com.example.ui.components.Daraja3DIconBadge(
                            icon = Icons.AutoMirrored.Rounded.Logout,
                            style = DarajaClayStyle.SILVER_CLAY,
                            size = 38.dp,
                            cornerRadius = 12.dp,
                            iconSize = 19.dp,
                            elevation = 4.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isArabic) "تسجيل الخروج ومسح البيانات" else strings.wipeAndLogoutButton,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.danger
                            )
                            Text(
                                text = if (isArabic) "يمسح الجلسة والبيانات والوثائق المشفرة محلياً" else "Clears local session, AI data & encrypted wallet",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.muted
                            )
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null, tint = palette.danger.copy(alpha = 0.7f), modifier = Modifier.size(20.dp))
                    }
                }
            }

            SettingsHubCategory.NOTIFICATIONS -> {
                SettingsSubPageScaffold(
                    title = when (lang) {
                        AppLanguage.ARABIC -> "الإشعارات والخلفية"
                        AppLanguage.FRENCH -> "Notifications & Arrière-plan"
                        AppLanguage.ENGLISH -> "Notifications & Background"
                    },
                    subtitle = notifSummary,
                    iconResId = R.drawable.ic_3d_notifications,
                    onBack = { activeHub = null }
                ) {
                    // Background Grade Check toggle + timer + Check Now
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Daraja3DPngIcon(resId = R.drawable.ic_3d_notifications, size = 38.dp)
                            Column {
                                Text(
                                    text = strings.backgroundGradeCheckTitle,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.ink
                                )
                                Text(text = strings.backgroundGradeCheckSubtitle, style = MaterialTheme.typography.labelSmall, color = palette.muted)
                            }
                        }
                        DarajaPillToggle(
                            checked = uiState.notificationsEnabled,
                            onCheckedChange = onToggleNotifications,
                            testTag = "notifications_toggle_switch"
                        )
                    }

                    Text(
                        text = "${strings.nextScheduledCheckPrefix} ${BidiText.ltr(uiState.nextBackgroundCheckMinutes.toString())} ${strings.minutesUnit}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.green
                    )

                    OutlinedButton(
                        onClick = onCheckGradesNow,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, palette.green.copy(alpha = 0.25f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = palette.greenSoft,
                            contentColor = palette.green
                        ),
                        modifier = Modifier.fillMaxWidth().height(46.dp).testTag("manual_check_grades_button")
                    ) {
                        Text(strings.checkGradesNowButton, color = palette.green, fontWeight = FontWeight.Bold)
                    }

                    SettingsHubDivider()

                    // Notification Sound picker
                    val currentSound = uiState.notificationSound
                    val currentSoundName = when (lang) {
                        AppLanguage.ARABIC -> currentSound.labelAr
                        AppLanguage.FRENCH -> currentSound.labelFr
                        AppLanguage.ENGLISH -> currentSound.labelEn
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { showSoundSheet = true }
                            .padding(vertical = 4.dp)
                            .testTag("settings_sound_picker_row"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Daraja3DPngIcon(resId = R.drawable.ic_3d_sound, size = 38.dp)
                            Column {
                                Text(
                                    text = when (lang) {
                                        AppLanguage.ARABIC -> "نغمات التنبيه"
                                        AppLanguage.FRENCH -> "Son des notifications"
                                        AppLanguage.ENGLISH -> "Notification Sound"
                                    },
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.ink
                                )
                                Text(text = currentSoundName, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = palette.muted)
                            }
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null, tint = palette.muted, modifier = Modifier.size(20.dp))
                    }

                    SettingsHubDivider()

                    // Sequential Permission Wizard trigger
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                activeHub = null
                                onOpenPermissionsOnboarding()
                            }
                            .padding(vertical = 4.dp)
                            .testTag("settings_battery_optimization_row"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Daraja3DPngIcon(resId = R.drawable.ic_3d_battery, size = 38.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "معالج الصلاحيات والبطارية"
                                    AppLanguage.FRENCH -> "Permissions & batterie"
                                    AppLanguage.ENGLISH -> "Permission Wizard & Battery"
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.ink
                            )
                            Text(
                                text = if (allPermsReady) {
                                    if (isArabic) "جميع الصلاحيات الأساسية مفعّلة" else "All essential permissions ready"
                                } else {
                                    if (isArabic) "صلاحيات مفقودة ($missingPermsCount): اضغط للاستكمال" else "$missingPermsCount permission(s) missing — tap to fix"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (allPermsReady) palette.muted else palette.pendingFg
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (allPermsReady) palette.validatedBg else palette.pendingBg
                        ) {
                            Text(
                                text = if (allPermsReady) (if (isArabic) "مفعّل" else "Ready") else (if (isArabic) "ضبط ($missingPermsCount)" else "Fix ($missingPermsCount)"),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (allPermsReady) palette.validatedFg else palette.pendingFg,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }

                    SettingsHubDivider()

                    // Weekly Timetable & Class Reminders shortcut
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                activeHub = null
                                onOpenTimetable()
                            }
                            .padding(vertical = 4.dp)
                            .testTag("settings_open_timetable"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Daraja3DPngIcon(resId = R.drawable.ic_3d_timetable, size = 38.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isArabic) "تذكير الحصص والجدول الأسبوعي" else if (lang == AppLanguage.FRENCH) "Rappels de cours & Emploi" else "Class Reminders & Timetable",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.ink
                            )
                            Text(
                                text = if (isArabic) "توقيت الحصص والتذكيرات المخصصة" else "Schedule & custom class reminders",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.muted
                            )
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null, tint = palette.muted, modifier = Modifier.size(20.dp))
                    }

                    // Full Background Health Card + 5s Test Alert + OEM Autostart
                    DarajaBackgroundHealthCard(
                        context = settingsContext,
                        lang = lang,
                        isNotifEnabled = isNotifGranted,
                        canExactAlarms = canExactAlarm,
                        isBatteryUnrestricted = isBatteryUnrestricted,
                        lastAutoBookRun = lastAutoBookRun
                    )
                }
            }

            SettingsHubCategory.TOOLS_WIDGETS -> {
                SettingsSubPageScaffold(
                    title = when (lang) {
                        AppLanguage.ARABIC -> "الأدوات والويدجت"
                        AppLanguage.FRENCH -> "Outils & Widgets"
                        AppLanguage.ENGLISH -> "Tools & Widgets"
                    },
                    subtitle = toolsSummary,
                    iconVector = Icons.Rounded.Widgets,
                    onBack = { activeHub = null }
                ) {
                    // Home-screen widgets customization shortcut
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { showWidgetCustomizationDialog = true }
                            .padding(vertical = 4.dp)
                            .testTag("settings_widget_customize_row"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            SettingsVectorBadge(icon = Icons.Rounded.Widgets, filledEmerald = true)
                            Column {
                                Text(
                                    text = when (lang) {
                                        AppLanguage.ARABIC -> "تخصيص الـ Widgets"
                                        AppLanguage.FRENCH -> "Personnaliser les widgets"
                                        AppLanguage.ENGLISH -> "Customize Widgets"
                                    },
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.ink
                                )
                                Text(text = widgetSummary, style = MaterialTheme.typography.labelSmall, color = palette.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null, tint = palette.muted, modifier = Modifier.size(20.dp))
                    }

                    SettingsHubDivider()

                    // Enrollment Certificate PDF shortcut
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                activeHub = null
                                onOpenSubScreen(DarajaSubScreen.ENROLLMENT_CERTIFICATE)
                            }
                            .padding(vertical = 4.dp)
                            .testTag("settings_open_certificate_pdf"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Daraja3DPngIcon(resId = R.drawable.ic_3d_certificate, size = 38.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isArabic) "شهادة التسجيل PDF" else if (lang == AppLanguage.FRENCH) "Certificat de scolarité PDF" else "Enrollment Certificate PDF",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.ink
                            )
                            Text(
                                text = if (isArabic) "معاينة وتنزيل شهادة مدرسية بصيغة A4" else "Generate A4 certificate from PROGRES",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.muted
                            )
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null, tint = palette.muted, modifier = Modifier.size(20.dp))
                    }

                    SettingsHubDivider()

                    // Scholarship Assistant shortcut
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                activeHub = null
                                onOpenSubScreen(DarajaSubScreen.SCHOLARSHIP)
                            }
                            .padding(vertical = 4.dp)
                            .testTag("settings_open_scholarship"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Daraja3DPngIcon(resId = R.drawable.ic_3d_scholarship, size = 38.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isArabic) "مساعد المنحة" else if (lang == AppLanguage.FRENCH) "Assistant Bourse" else "Scholarship Assistant",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.ink
                            )
                            Text(
                                text = if (isArabic) "تجهيز ملفات منحتي وبوابة E-MINHA" else "Prepare checklist & Eminha portal",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.muted
                            )
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null, tint = palette.muted, modifier = Modifier.size(20.dp))
                    }
                }
            }

            SettingsHubCategory.UPDATES -> {
                SettingsSubPageScaffold(
                    title = when (lang) {
                        AppLanguage.ARABIC -> "الإصدار والتحديثات"
                        AppLanguage.FRENCH -> "Version & Mises à jour"
                        AppLanguage.ENGLISH -> "Version & Updates"
                    },
                    subtitle = updatesSummary,
                    iconResId = R.drawable.ic_3d_updates,
                    onBack = { activeHub = null }
                ) {
                    // Current version banner
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SettingsVectorBadge(icon = Icons.Rounded.NewReleases, filledEmerald = true)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "الإصدار المثبّت حالياً"
                                    AppLanguage.FRENCH -> "Version installée"
                                    AppLanguage.ENGLISH -> "Installed Version"
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.ink
                            )
                            Text(
                                text = BidiText.ltr("Daraja v$appVersionName (build #$appVersionCode)"),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.muted
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = palette.greenSoft,
                            border = BorderStroke(1.dp, palette.green.copy(alpha = 0.25f))
                        ) {
                            Text(
                                text = BidiText.ltr("v$appVersionName"),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = palette.green,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                maxLines = 1
                            )
                        }
                    }

                    SettingsHubDivider()

                    // Check for Updates button (APK updater)
                    Button(
                        onClick = onCheckForUpdates,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.green, contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_check_updates_button")
                    ) {
                        Icon(Icons.Rounded.Update, contentDescription = null, modifier = Modifier.size(19.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "التحقق من وجود تحديثات"
                                AppLanguage.FRENCH -> "Vérifier les mises à jour"
                                AppLanguage.ENGLISH -> "Check for Updates"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }

                    SettingsHubDivider()

                    // What's New
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { showWhatsNewSheet = true }
                            .padding(vertical = 4.dp)
                            .testTag("settings_whats_new_row"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Daraja3DPngIcon(resId = R.drawable.ic_3d_updates, size = 38.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "أبرز المميزات وما الجديد"
                                    AppLanguage.FRENCH -> "Nouveautés de cette version"
                                    AppLanguage.ENGLISH -> "What's New"
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.ink
                            )
                            Text(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "تحديثات GitHub الرسمية وسجل التغييرات"
                                    AppLanguage.FRENCH -> "Mises à jour GitHub officielles"
                                    AppLanguage.ENGLISH -> "Official GitHub releases & changelog"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.muted
                            )
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null, tint = palette.muted, modifier = Modifier.size(20.dp))
                    }
                }
            }

            SettingsHubCategory.ABOUT -> {
                SettingsSubPageScaffold(
                    title = when (lang) {
                        AppLanguage.ARABIC -> "حول التطبيق والدعم"
                        AppLanguage.FRENCH -> "À propos & Support"
                        AppLanguage.ENGLISH -> "About & Support"
                    },
                    subtitle = versionText,
                    iconResId = R.drawable.ic_3d_support,
                    onBack = { activeHub = null }
                ) {
                    // Send Feedback + Direct Email button
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                activeHub = null
                                onOpenSubScreen(DarajaSubScreen.FEEDBACK)
                            }
                            .padding(vertical = 4.dp)
                            .testTag("settings_open_feedback"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Daraja3DPngIcon(resId = R.drawable.ic_3d_support, size = 38.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "البلاغات والاقتراحات"
                                    AppLanguage.FRENCH -> "Signalements & Suggestions"
                                    AppLanguage.ENGLISH -> "Send Feedback & Reports"
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.ink
                            )
                            Text(text = BidiText.ltr(DEVELOPER_EMAIL), style = MaterialTheme.typography.labelSmall, color = palette.muted)
                        }
                        IconButton(
                            onClick = {
                                val ticketId = generateFeedbackTicketId()
                                val quickCategory = when (lang) {
                                    AppLanguage.ARABIC -> "تواصل عام"
                                    AppLanguage.FRENCH -> "Contact général"
                                    AppLanguage.ENGLISH -> "General Inquiry"
                                }
                                launchDarajaEmailIntent(
                                    context = settingsContext,
                                    lang = lang,
                                    subject = formatFeedbackEmailSubject(
                                        lang = lang,
                                        versionName = appVersionName,
                                        ticketId = ticketId,
                                        category = quickCategory
                                    ),
                                    body = formatFeedbackEmailBody(
                                        lang = lang,
                                        ticketId = ticketId,
                                        category = quickCategory,
                                        versionName = appVersionName,
                                        versionCode = BuildConfig.VERSION_CODE,
                                        userMessage = ""
                                    )
                                )
                            },
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.greenSoft)
                                .testTag("settings_direct_email_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Email,
                                contentDescription = when (lang) {
                                    AppLanguage.ARABIC -> "إرسال بريد إلكتروني"
                                    AppLanguage.FRENCH -> "Envoyer un e-mail"
                                    AppLanguage.ENGLISH -> "Send Email"
                                },
                                tint = palette.green,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    SettingsHubDivider()

                    // Share Daraja
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .darajaTactile(onClick = { shareDarajaApp(settingsContext, lang) })
                            .padding(vertical = 4.dp)
                            .testTag("settings_share_daraja"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SettingsVectorBadge(icon = Icons.Rounded.Share, filledEmerald = true)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "مشاركة درجة مع زملائك"
                                    AppLanguage.FRENCH -> "Partager Daraja"
                                    AppLanguage.ENGLISH -> "Share Daraja"
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.ink
                            )
                            Text(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "رابط التحميل المباشر وقناة التحديثات"
                                    AppLanguage.FRENCH -> "Lien APK et chaîne Telegram"
                                    AppLanguage.ENGLISH -> "Direct APK link & updates channel"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.muted
                            )
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null, tint = palette.muted, modifier = Modifier.size(20.dp))
                    }

                    SettingsHubDivider()

                    // Telegram Updates Channel
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .darajaTactile(onClick = { showTelegramDialog = true })
                            .padding(vertical = 4.dp)
                            .testTag("settings_open_telegram"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Daraja3DPngIcon(resId = R.drawable.ic_3d_telegram, size = 38.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "قناة التحديثات على تلغرام"
                                    AppLanguage.FRENCH -> "Chaîne Telegram des mises à jour"
                                    AppLanguage.ENGLISH -> "Telegram Updates Channel"
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.ink
                            )
                            Text(text = BidiText.ltr("@daraja_app"), style = MaterialTheme.typography.labelSmall, color = palette.muted)
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null, tint = palette.muted, modifier = Modifier.size(20.dp))
                    }

                    SettingsHubDivider()

                    // GitHub Repository link
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .darajaTactile(
                                onClick = {
                                    runCatching {
                                        settingsContext.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/ilyes89-hub/Daraja"))
                                        )
                                    }
                                }
                            )
                            .padding(vertical = 4.dp)
                            .testTag("settings_open_github_repo"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(palette.surface2).border(1.dp, palette.border, RoundedCornerShape(12.dp))
                        ) {
                            Icon(Icons.Rounded.Code, contentDescription = null, tint = palette.ink, modifier = Modifier.size(19.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "مستودع المشروع (GitHub)"
                                    AppLanguage.FRENCH -> "Dépôt GitHub open-source"
                                    AppLanguage.ENGLISH -> "GitHub Repository"
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.ink
                            )
                            Text(text = BidiText.ltr("github.com/ilyes89-hub/Daraja"), style = MaterialTheme.typography.labelSmall, color = palette.muted)
                        }
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, tint = palette.muted, modifier = Modifier.size(18.dp))
                    }

                    SettingsHubDivider()

                    // About Daraja row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { showAboutDialog = true }
                            .padding(vertical = 4.dp)
                            .testTag("settings_about_row"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            SettingsVectorBadge(icon = Icons.Rounded.Info)
                            Column {
                                Text(text = "درجة | Daraja", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = palette.ink)
                                Text(text = versionText, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = palette.green)
                            }
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null, tint = palette.muted, modifier = Modifier.size(20.dp))
                    }

                    // Unofficial open-source disclaimer block
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(palette.surface2)
                            .border(1.dp, palette.border, RoundedCornerShape(16.dp))
                            .padding(12.dp)
                            .testTag("settings_unofficial_disclaimer")
                    ) {
                        Text(text = disclaimerP1, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = palette.ink)
                        Text(text = disclaimerP2, style = MaterialTheme.typography.bodySmall, color = palette.muted)
                        Text(text = disclaimerP3, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = palette.amberFg)
                    }

                    // Diagnostics toggle & panel (collapsed by default)
                    OutlinedButton(
                        onClick = { showDiagnostics = !showDiagnostics },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, palette.border),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = palette.surface2, contentColor = palette.muted),
                        modifier = Modifier.fillMaxWidth().height(44.dp).testTag("settings_diagnostics_toggle")
                    ) {
                        Icon(Icons.Rounded.BugReport, contentDescription = null, tint = palette.muted, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (showDiagnostics) strings.hideDiagnosticsLabel else strings.showDiagnosticsLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.muted
                        )
                    }

                    if (showDiagnostics) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(palette.surface2)
                                .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                                .padding(12.dp)
                                .testTag("settings_diagnostics_panel")
                        ) {
                            Text(text = strings.diagnosticsTitle, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = palette.green)
                            if (uiState.syncStepDiagnostics.isEmpty()) {
                                Text(text = strings.noDiagnosticsRecorded, style = MaterialTheme.typography.labelSmall, color = palette.muted)
                            } else {
                                uiState.syncStepDiagnostics.forEach { diag ->
                                    val statusColor = when (diag.status) {
                                        StepStatus.SUCCESS -> palette.validatedFg
                                        StepStatus.CACHED_OFFLINE -> palette.pendingFg
                                        StepStatus.LOADING -> palette.green
                                        StepStatus.FAILED -> palette.danger
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(text = BidiText.ltr(diag.stepName), style = MaterialTheme.typography.labelSmall, color = palette.muted, modifier = Modifier.weight(1f))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(text = BidiText.ltr(diag.detail), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = statusColor)
                                        }
                                        if (diag.technicalDetails != null) {
                                            Text(text = BidiText.ltr(diag.technicalDetails.formatMultiLineReport()), style = MaterialTheme.typography.labelSmall, color = palette.muted)
                                        }
                                    }
                                }
                            }
                            if (!uiState.photoFetchDebugNote.isNullOrBlank()) {
                                Text(text = BidiText.ltr("Student photo: ${uiState.photoFetchDebugNote}"), style = MaterialTheme.typography.labelSmall, color = palette.pendingFg)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            containerColor = palette.surface.copy(alpha = 1f),
            tonalElevation = 0.dp,
            shape = RoundedCornerShape(24.dp),
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = aboutTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.ink
                    )
                    Text(
                        text = "درجة | Daraja — ${BidiText.ltr("v$appVersionName • #$appVersionCode")}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.green
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = disclaimerP1,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.ink
                    )
                    Text(
                        text = disclaimerP2,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted
                    )
                    Text(
                        text = disclaimerP3,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.amberFg
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) {
                    Text(
                        text = if (isArabic) "حسناً" else "OK",
                        color = palette.green,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        )
    }

    if (showTelegramDialog) {
        DarajaTelegramPreviewDialog(
            lang = lang,
            onDismiss = { showTelegramDialog = false },
            onVisitChannel = {
                showTelegramDialog = false
                try {
                    settingsContext.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/daraja_app"))
                    )
                } catch (_: ActivityNotFoundException) {
                    // No browser or Telegram client installed
                }
            }
        )
    }

    if (showWidgetCustomizationDialog) {
        WidgetCustomizationDialog(
            lang = lang,
            onDismiss = { showWidgetCustomizationDialog = false },
            onApplied = { widgetAppearanceTick += 1 }
        )
    }

    if (showPrivacyPolicyDialog) {
        DarajaPrivacyPolicyDialog(
            lang = lang,
            onDismiss = { showPrivacyPolicyDialog = false }
        )
    }

    if (showWhatsNewSheet) {
        com.example.ui.components.WhatsNewBottomSheet(
            versionName = appVersionName,
            versionCode = appVersionCode,
            onDismiss = { showWhatsNewSheet = false }
        )
    }

    if (showAccentSheet) {
        val accentSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showAccentSheet = false },
            sheetState = accentSheetState,
            containerColor = palette.surface.copy(alpha = 1f),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = palette.green,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "اللون الرئيسي للتطبيق"
                            AppLanguage.FRENCH -> "Couleur principale"
                            AppLanguage.ENGLISH -> "Primary Accent Color"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.ink
                    )
                }

                val accentOptions = com.example.ui.theme.DarajaAccentPalette.entries
                accentOptions.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { option ->
                            val active = uiState.accentPalette == option
                            val primarySwatch = if (palette.isDark) option.darkPrimary else option.lightPrimary
                            val secondarySwatch = if (palette.isDark) option.lightDeep else option.darkPrimary
                            val label = when (lang) {
                                AppLanguage.ARABIC -> option.labelAr
                                AppLanguage.FRENCH -> option.labelFr
                                AppLanguage.ENGLISH -> option.labelEn
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (active) primarySwatch.copy(alpha = 0.14f) else palette.surface2)
                                    .border(
                                        width = if (active) 1.75.dp else 1.dp,
                                        color = if (active) primarySwatch else palette.border,
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .clickable {
                                        onSelectAccentPalette(option)
                                        showAccentSheet = false
                                    }
                                    .padding(horizontal = 12.dp)
                                    .testTag("accent_palette_${option.code}")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(primarySwatch)
                                ) {
                                    if (active) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(secondarySwatch.copy(alpha = 0.6f))
                                        )
                                    }
                                }
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold
                                    ),
                                    color = palette.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSoundSheet) {
        val soundSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSoundSheet = false },
            sheetState = soundSheetState,
            containerColor = palette.surface.copy(alpha = 1f),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VolumeUp,
                        contentDescription = null,
                        tint = palette.green,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "نغمة الإشعارات"
                            AppLanguage.FRENCH -> "Son des notifications"
                            AppLanguage.ENGLISH -> "Notification Sound"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.ink
                    )
                }

                com.example.notifications.DarajaNotificationSound.entries.forEach { sound ->
                    val active = uiState.notificationSound == sound
                    val label = when (lang) {
                        AppLanguage.ARABIC -> sound.labelAr
                        AppLanguage.FRENCH -> sound.labelFr
                        AppLanguage.ENGLISH -> sound.labelEn
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (active) palette.greenSoft else palette.surface2)
                            .border(
                                if (active) 1.5.dp else 1.dp,
                                if (active) palette.green else palette.border,
                                RoundedCornerShape(16.dp)
                            )
                            .clickable {
                                onSelectNotificationSound(sound)
                                showSoundSheet = false
                            }
                            .padding(start = 10.dp, end = 6.dp, top = 4.dp, bottom = 4.dp)
                            .testTag("notif_sound_${sound.key}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            RadioButton(
                                selected = active,
                                onClick = {
                                    onSelectNotificationSound(sound)
                                    showSoundSheet = false
                                },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = palette.green,
                                    unselectedColor = palette.muted
                                )
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold
                                ),
                                color = palette.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = {
                                com.example.notifications.NotificationSoundManager.playPreview(settingsContext, sound)
                            },
                            modifier = Modifier.testTag("notif_sound_preview_${sound.key}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(palette.green.copy(alpha = 0.14f))
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Preview",
                                    tint = palette.green,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private enum class SettingsHubCategory {
    APPEARANCE,
    LANGUAGE,
    SECURITY,
    NOTIFICATIONS,
    TOOLS_WIDGETS,
    UPDATES,
    ABOUT
}

@Composable
private fun SettingsHubCard(
    @androidx.annotation.DrawableRes iconResId: Int,
    title: String,
    subtitle: String,
    staggerIndex: Int,
    testTag: String,
    onClick: () -> Unit,
    badgeText: String? = null,
    badgeOk: Boolean = true
) {
    val palette = LocalDarajaPalette.current
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = palette.surface.copy(alpha = if (palette.isDark) 0.92f else 0.96f),
        border = BorderStroke(1.dp, palette.border.copy(alpha = if (palette.isDark) 0.85f else 0.9f)),
        modifier = Modifier
            .fillMaxWidth()
            .darajaSectionReveal(index = staggerIndex)
            .clip(RoundedCornerShape(24.dp))
            .darajaTactile(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            Daraja3DPngIcon(resId = iconResId, size = 44.dp)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = palette.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (badgeText != null) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (badgeOk) palette.validatedBg else palette.pendingBg
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (badgeOk) palette.validatedFg else palette.pendingFg,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = null,
                tint = palette.muted,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

@Composable
private fun SettingsHubVectorCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    staggerIndex: Int,
    testTag: String,
    onClick: () -> Unit,
    badgeText: String? = null,
    badgeOk: Boolean = true
) {
    val palette = LocalDarajaPalette.current
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = palette.surface.copy(alpha = if (palette.isDark) 0.92f else 0.96f),
        border = BorderStroke(1.dp, palette.border.copy(alpha = if (palette.isDark) 0.85f else 0.9f)),
        modifier = Modifier
            .fillMaxWidth()
            .darajaSectionReveal(index = staggerIndex)
            .clip(RoundedCornerShape(24.dp))
            .darajaTactile(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.verticalGradient(
                            if (palette.isDark) listOf(Color(0xFF1D6F52), Color(0xFF0F3B2B))
                            else listOf(Color(0xFF24B47E), Color(0xFF0F6A4A))
                        )
                    )
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color(0xFFECFDF5),
                    modifier = Modifier.size(23.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = palette.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (badgeText != null) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (badgeOk) palette.validatedBg else palette.pendingBg
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (badgeOk) palette.validatedFg else palette.pendingFg,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = null,
                tint = palette.muted,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

@Composable
private fun SettingsVectorBadge(
    icon: ImageVector,
    filledEmerald: Boolean = false
) {
    val palette = LocalDarajaPalette.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (filledEmerald) {
                    Brush.verticalGradient(
                        if (palette.isDark) listOf(Color(0xFF1D6F52), Color(0xFF0F3B2B))
                        else listOf(Color(0xFF24B47E), Color(0xFF0F6A4A))
                    )
                } else {
                    Brush.verticalGradient(listOf(palette.greenSoft, palette.greenSoft))
                }
            )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (filledEmerald) Color(0xFFECFDF5) else palette.green,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SettingsSubPageScaffold(
    title: String,
    subtitle: String,
    @androidx.annotation.DrawableRes iconResId: Int? = null,
    iconVector: ImageVector? = null,
    onBack: () -> Unit,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    val palette = LocalDarajaPalette.current
    val strings = LocalDarajaStrings.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Full-page RTL-aware Top Bar with Back button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("settings_subpage_back_button")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.surface)
                        .border(BorderStroke(1.dp, palette.border), RoundedCornerShape(14.dp))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = strings.backButtonLabel,
                        tint = palette.ink,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            if (iconResId != null) {
                Daraja3DPngIcon(resId = iconResId, size = 40.dp)
            } else if (iconVector != null) {
                SettingsVectorBadge(icon = iconVector, filledEmerald = true)
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Surface(
            color = palette.surface.copy(alpha = if (palette.isDark) 0.94f else 0.98f),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = content
            )
        }
    }
}

@Composable
private fun SettingsHubDivider() {
    val palette = LocalDarajaPalette.current
    HorizontalDivider(
        modifier = Modifier.padding(start = 50.dp),
        thickness = 0.5.dp,
        color = palette.border.copy(alpha = if (palette.isDark) 0.65f else 0.55f)
    )
}

@Composable
private fun SettingsGroupTitle(text: String) {
    val palette = LocalDarajaPalette.current
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge.copy(
            fontWeight = FontWeight.ExtraBold
        ),
        color = palette.muted,
        modifier = Modifier.padding(start = 6.dp, end = 6.dp, top = 4.dp)
    )
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    tint: Color? = null,
    iconBg: Color? = null,
    testTag: String,
    onClick: () -> Unit
) {
    val palette = LocalDarajaPalette.current
    val resolvedTint = tint ?: palette.green
    val resolvedBg = iconBg ?: palette.greenSoft
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(resolvedBg)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = resolvedTint,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = tint ?: palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
            contentDescription = null,
            tint = tint ?: palette.muted,
            modifier = Modifier.size(22.dp)
        )
    }
}

/**
 * Custom animated 48.dp × 26.dp rounded pill toggle with 20.dp white thumb, spring slide,
 * optional root-center reporter for circular reveal waves, and 48.dp minimum interactive target.
 */
@Composable
private fun DarajaPillToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    onCenterPositioned: ((androidx.compose.ui.geometry.Offset) -> Unit)? = null
) {
    val palette = LocalDarajaPalette.current
    val tactile = com.example.ui.components.rememberDarajaTactileController()
    val trackColor by animateColorAsState(
        targetValue = if (checked) palette.green else palette.muted.copy(alpha = if (palette.isDark) 0.34f else 0.24f),
        label = "pill_track_color"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "pill_thumb_offset"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .onGloballyPositioned { coords ->
                if (onCenterPositioned != null) {
                    val pos = coords.positionInRoot()
                    onCenterPositioned(
                        androidx.compose.ui.geometry.Offset(
                            pos.x + coords.size.width / 2f,
                            pos.y + coords.size.height / 2f
                        )
                    )
                }
            }
            .size(width = 48.dp, height = 26.dp)
            .clip(RoundedCornerShape(99.dp))
            .background(trackColor)
            .clickable {
                tactile.tap()
                onCheckedChange(!checked)
            }
            .padding(3.dp)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = thumbOffset)
                .size(20.dp)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

/**
 * Centered frosted-glass preview popup for the Daraja Telegram Updates Channel (`@daraja_app`).
 * Uses GPU-accelerated `graphicsLayer` scale (0.90f -> 1f) + alpha (0f -> 1f) entrance and exit.
 */
@Composable
private fun DarajaTelegramPreviewDialog(
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onVisitChannel: () -> Unit
) {
    val palette = LocalDarajaPalette.current
    val scope = rememberCoroutineScope()
    val reducedMotion = com.example.ui.components.rememberReducedMotion()
    val easing = remember { CubicBezierEasing(0.22f, 1f, 0.36f, 1f) }
    val progress = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val scrimInteraction = remember { MutableInteractionSource() }
    var isClosing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!reducedMotion) {
            progress.animateTo(1f, tween(durationMillis = 260, easing = easing))
        }
    }

    val closeWithAnimation: (() -> Unit) -> Unit = { afterClose ->
        if (isClosing) {
            Unit
        } else if (reducedMotion) {
            afterClose()
        } else {
            isClosing = true
            scope.launch {
                progress.animateTo(0f, tween(durationMillis = 190, easing = easing))
                afterClose()
            }
        }
    }

    val title = when (lang) {
        AppLanguage.ARABIC -> "قناة التحديثات على تلغرام"
        AppLanguage.FRENCH -> "Chaîne Telegram des mises à jour"
        AppLanguage.ENGLISH -> "Telegram Updates Channel"
    }
    val visitLabel = when (lang) {
        AppLanguage.ARABIC -> "زيارة القناة"
        AppLanguage.FRENCH -> "Visiter la chaîne"
        AppLanguage.ENGLISH -> "Visit Channel"
    }
    val closeLabel = when (lang) {
        AppLanguage.ARABIC -> "إغلاق"
        AppLanguage.FRENCH -> "Fermer"
        AppLanguage.ENGLISH -> "Close"
    }

    val benefits = when (lang) {
        AppLanguage.ARABIC -> listOf(
            Triple(Icons.Rounded.NewReleases, Color(0xFF229ED9), "أحدث الإصدارات والروابط المباشرة فور نزولها"),
            Triple(Icons.Rounded.Update, Color(0xFF10B981), "ملخص التغييرات والإصلاحات في كل تحديث"),
            Triple(Icons.Rounded.Campaign, Color(0xFFF59E0B), "أخبار الميزات القادمة وتنبيهات الصيانة"),
            Triple(Icons.Rounded.BugReport, Color(0xFF8B5CF6), "مشاركة الاقتراحات والإبلاغ عن أي مشكلة")
        )
        AppLanguage.FRENCH -> listOf(
            Triple(Icons.Rounded.NewReleases, Color(0xFF229ED9), "Dernières versions et liens directs dès leur sortie"),
            Triple(Icons.Rounded.Update, Color(0xFF10B981), "Résumé des nouveautés et correctifs"),
            Triple(Icons.Rounded.Campaign, Color(0xFFF59E0B), "Annonces des fonctionnalités à venir"),
            Triple(Icons.Rounded.BugReport, Color(0xFF8B5CF6), "Suggestions et signalement de bugs")
        )
        AppLanguage.ENGLISH -> listOf(
            Triple(Icons.Rounded.NewReleases, Color(0xFF229ED9), "Latest releases and direct download links"),
            Triple(Icons.Rounded.Update, Color(0xFF10B981), "Clear changelog and fix summaries"),
            Triple(Icons.Rounded.Campaign, Color(0xFFF59E0B), "Upcoming features and important notices"),
            Triple(Icons.Rounded.BugReport, Color(0xFF8B5CF6), "Feedback and bug reporting")
        )
    }

    val p = progress.value.coerceIn(0f, 1f)
    val cardScale = 0.90f + 0.10f * p
    val cardShape = RoundedCornerShape(28.dp)
    val telegramBlue = Color(0xFF229ED9)
    val scrimColor = if (palette.isDark) {
        Color(0xFF040E0A).copy(alpha = 0.70f * p)
    } else {
        Color(0xFF0B251B).copy(alpha = 0.42f * p)
    }
    val cardBg = if (palette.isDark) {
        Color(0xFF0E2119).copy(alpha = 0.96f)
    } else {
        Color(0xFFFCFFFD).copy(alpha = 0.97f)
    }
    val borderBrush = Brush.linearGradient(
        colors = if (palette.isDark) {
            listOf(
                Color(0xFF37AEE2).copy(alpha = 0.42f),
                Color(0xFF34D399).copy(alpha = 0.16f),
                Color.White.copy(alpha = 0.08f)
            )
        } else {
            listOf(
                Color.White.copy(alpha = 0.98f),
                Color(0xFFBAE6FD).copy(alpha = 0.85f),
                Color(0xFF229ED9).copy(alpha = 0.16f)
            )
        }
    )

    Dialog(
        onDismissRequest = { closeWithAnimation(onDismiss) },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(scrimColor)
                .clickable(
                    interactionSource = scrimInteraction,
                    indication = null,
                    onClick = { closeWithAnimation(onDismiss) }
                )
                .padding(horizontal = 24.dp)
                .testTag("telegram_preview_dialog")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 390.dp)
                    .wrapContentSize()
                    .graphicsLayer {
                        alpha = p
                        scaleX = cardScale
                        scaleY = cardScale
                    }
                    .shadow(
                        elevation = 24.dp,
                        shape = cardShape,
                        ambientColor = telegramBlue.copy(alpha = 0.30f),
                        spotColor = Color(0xFF0B251B).copy(alpha = if (palette.isDark) 0.55f else 0.22f)
                    )
                    .clip(cardShape)
                    .background(cardBg)
                    .border(BorderStroke(1.dp, borderBrush), cardShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .padding(horizontal = 24.dp, vertical = 24.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Emblem with subtle radial Telegram-blue glow halo
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(92.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val r = size.minDimension / 2f
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        telegramBlue.copy(alpha = if (palette.isDark) 0.38f else 0.26f),
                                        telegramBlue.copy(alpha = if (palette.isDark) 0.12f else 0.08f),
                                        Color.Transparent
                                    ),
                                    center = center,
                                    radius = r
                                ),
                                radius = r,
                                center = center
                            )
                        }
                        Daraja3DPngIcon(
                        resId = R.drawable.ic_3d_telegram,
                        size = 68.dp
                    )
                    }

                    // Title + @daraja_app handle badge
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = palette.ink,
                            textAlign = TextAlign.Center
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(telegramBlue.copy(alpha = if (palette.isDark) 0.20f else 0.12f))
                                .border(
                                    BorderStroke(1.dp, telegramBlue.copy(alpha = 0.30f)),
                                    RoundedCornerShape(999.dp)
                                )
                                .padding(horizontal = 14.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = BidiText.ltr("@daraja_app"),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = if (palette.isDark) Color(0xFF7DD3FC) else Color(0xFF0284C7),
                                maxLines = 1
                            )
                        }
                    }

                    // Benefit rows
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(palette.surface2.copy(alpha = if (palette.isDark) 0.72f else 0.85f))
                            .border(BorderStroke(1.dp, palette.border), RoundedCornerShape(18.dp))
                            .padding(horizontal = 12.dp, vertical = 12.dp)
                    ) {
                        benefits.forEach { (icon, tint, label) ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(tint.copy(alpha = if (palette.isDark) 0.22f else 0.13f))
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (palette.isDark) tint.copy(alpha = 0.95f) else tint,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = palette.ink,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Action buttons
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .shadow(
                                    elevation = 10.dp,
                                    shape = RoundedCornerShape(16.dp),
                                    ambientColor = telegramBlue.copy(alpha = 0.38f),
                                    spotColor = Color(0xFF1E96C8).copy(alpha = 0.35f)
                                )
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(Color(0xFF37AEE2), Color(0xFF1E96C8)),
                                        start = Offset.Zero,
                                        end = Offset(400f, 120f)
                                    )
                                )
                                .darajaTactile(
                                    pressedScale = 0.97f,
                                    onClick = { closeWithAnimation(onVisitChannel) }
                                )
                                .testTag("telegram_dialog_visit_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = visitLabel,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = Color.White
                                )
                            }
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .darajaTactile(
                                    pressedScale = 0.97f,
                                    onClick = { closeWithAnimation(onDismiss) }
                                )
                                .testTag("telegram_dialog_close_button")
                        ) {
                            Text(
                                text = closeLabel,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = palette.muted
                            )
                        }
                    }
                }
            }
        }
    }
}

private const val DARAJA_APK_DOWNLOAD_URL =
    "https://github.com/ilyes89-hub/Daraja/releases/latest/download/daraja-release.apk"
private const val DARAJA_TELEGRAM_CHANNEL_URL =
    "https://t.me/daraja_app"

/**
 * Opens the native Android share sheet (`ACTION_SEND`, `text/plain`) with localized
 * AR / FR / EN copy containing both the direct auto-updating APK link and the official
 * Telegram updates channel. Safe on devices with no share handlers installed.
 */
fun shareDarajaApp(context: Context, language: AppLanguage) {
    val chooserTitle = when (language) {
        AppLanguage.ARABIC -> "مشاركة درجة مع زملائك"
        AppLanguage.FRENCH -> "Partager Daraja"
        AppLanguage.ENGLISH -> "Share Daraja"
    }
    val shareSubject = when (language) {
        AppLanguage.ARABIC -> "تطبيق درجة (Daraja) للطلبة الجامعيين في الجزائر"
        AppLanguage.FRENCH -> "Daraja — L'application étudiante algérienne"
        AppLanguage.ENGLISH -> "Daraja — Companion App for Algerian University Students"
    }
    val shareText = when (language) {
        AppLanguage.ARABIC -> buildString {
            append("جرّب تطبيق درجة (Daraja) — واجهة حديثة وسريعة لمتابعة النقاط، الامتحانات، جدول التوقيت، الإطعام، النقل الجامعي، البطاقات ثلاثية الأبعاد والويدجت بدون إعلانات أو تتبّع.\n\n")
            append("تحميل أحدث نسخة مباشرة (APK):\n")
            append(DARAJA_APK_DOWNLOAD_URL)
            append("\n\nقناة التحديثات الرسمية على تلغرام:\n")
            append(DARAJA_TELEGRAM_CHANNEL_URL)
        }
        AppLanguage.FRENCH -> buildString {
            append("Découvre Daraja — une application moderne et rapide pour suivre tes notes, examens, emploi du temps, repas, transport universitaire, cartes 3D et widgets, sans publicité ni traceur.\n\n")
            append("Téléchargement direct du dernier APK :\n")
            append(DARAJA_APK_DOWNLOAD_URL)
            append("\n\nChaîne Telegram officielle des mises à jour :\n")
            append(DARAJA_TELEGRAM_CHANNEL_URL)
        }
        AppLanguage.ENGLISH -> buildString {
            append("Try Daraja — a fast, modern companion app for grades, exams, timetable, meals, university transport, 3D cards, and customizable widgets with zero ads or trackers.\n\n")
            append("Direct download (latest APK):\n")
            append(DARAJA_APK_DOWNLOAD_URL)
            append("\n\nOfficial Telegram updates channel:\n")
            append(DARAJA_TELEGRAM_CHANNEL_URL)
        }
    }

    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, shareSubject)
        putExtra(Intent.EXTRA_TEXT, shareText)
    }
    val chooser = Intent.createChooser(sendIntent, chooserTitle).apply {
        putExtra(Intent.EXTRA_TITLE, chooserTitle)
    }
    try {
        context.startActivity(chooser)
    } catch (_: ActivityNotFoundException) {
        // No app available to handle share intent
    } catch (_: Exception) {
        // Guard against unexpected launcher/OS intent errors
    }
}

@Composable
private fun DarajaBackgroundHealthCard(
    context: Context,
    lang: AppLanguage,
    isNotifEnabled: Boolean,
    canExactAlarms: Boolean,
    isBatteryUnrestricted: Boolean,
    lastAutoBookRun: com.example.background.BackgroundRunSnapshot
) {
    val palette = LocalDarajaPalette.current
    val oemBrand = remember { DarajaBackgroundHelper.detectOemBrand() }
    val allHealthy = isNotifEnabled && canExactAlarms && isBatteryUnrestricted

    val lastRunLabel = DarajaBackgroundHelper.formatRunTime(lastAutoBookRun.timestampMs, lang)
    val lastRunHealthy = lastAutoBookRun.timestampMs > 0L && !lastAutoBookRun.isError

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = palette.surface.copy(alpha = if (palette.isDark) 0.92f else 0.96f),
        border = BorderStroke(
            1.dp,
            if (allHealthy) palette.green.copy(alpha = 0.28f)
            else palette.border.copy(alpha = if (palette.isDark) 0.85f else 0.9f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .darajaSectionReveal(index = 2)
            .testTag("settings_background_health_card")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header row + OEM badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    tint = if (allHealthy) palette.green else palette.pendingFg,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "صحّة العمل في الخلفية"
                        AppLanguage.FRENCH -> "Santé d'arrière-plan"
                        AppLanguage.ENGLISH -> "Background Health"
                    },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = palette.ink,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = palette.surface2,
                    border = BorderStroke(0.7.dp, palette.border)
                ) {
                    Text(
                        text = oemBrand.label(lang),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.muted,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }

            // 2×2 Grid of live clickable status pills
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BackgroundHealthPill(
                        label = when (lang) {
                            AppLanguage.ARABIC -> "الإشعارات"
                            AppLanguage.FRENCH -> "Notifications"
                            AppLanguage.ENGLISH -> "Notifications"
                        },
                        value = if (isNotifEnabled) {
                            when (lang) {
                                AppLanguage.ARABIC -> "مفعّلة"
                                AppLanguage.FRENCH -> "Activées"
                                AppLanguage.ENGLISH -> "Enabled"
                            }
                        } else {
                            when (lang) {
                                AppLanguage.ARABIC -> "ضبط"
                                AppLanguage.FRENCH -> "Activer"
                                AppLanguage.ENGLISH -> "Fix"
                            }
                        },
                        isOk = isNotifEnabled,
                        onClick = { DarajaBackgroundHelper.openNotificationSettings(context) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("bg_health_notifications_pill")
                    )
                    BackgroundHealthPill(
                        label = when (lang) {
                            AppLanguage.ARABIC -> "المنبّهات الدقيقة"
                            AppLanguage.FRENCH -> "Alarmes exactes"
                            AppLanguage.ENGLISH -> "Exact Alarms"
                        },
                        value = if (canExactAlarms) {
                            when (lang) {
                                AppLanguage.ARABIC -> "مفعّلة"
                                AppLanguage.FRENCH -> "Autorisées"
                                AppLanguage.ENGLISH -> "Allowed"
                            }
                        } else {
                            when (lang) {
                                AppLanguage.ARABIC -> "ضبط"
                                AppLanguage.FRENCH -> "Autoriser"
                                AppLanguage.ENGLISH -> "Fix"
                            }
                        },
                        isOk = canExactAlarms,
                        onClick = { DarajaBackgroundHelper.openExactAlarmSettings(context) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("bg_health_exact_alarms_pill")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BackgroundHealthPill(
                        label = when (lang) {
                            AppLanguage.ARABIC -> "استثناء البطارية"
                            AppLanguage.FRENCH -> "Batterie"
                            AppLanguage.ENGLISH -> "Battery Exempt"
                        },
                        value = if (isBatteryUnrestricted) {
                            when (lang) {
                                AppLanguage.ARABIC -> "بدون قيود"
                                AppLanguage.FRENCH -> "Libre"
                                AppLanguage.ENGLISH -> "Unrestricted"
                            }
                        } else {
                            when (lang) {
                                AppLanguage.ARABIC -> "ضبط"
                                AppLanguage.FRENCH -> "Corriger"
                                AppLanguage.ENGLISH -> "Fix"
                            }
                        },
                        isOk = isBatteryUnrestricted,
                        onClick = { DarajaBackgroundHelper.openIgnoreBatteryOptimizations(context) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("bg_health_battery_pill")
                    )
                    BackgroundHealthPill(
                        label = when (lang) {
                            AppLanguage.ARABIC -> "آخر حجز تلقائي"
                            AppLanguage.FRENCH -> "Dernier auto-book"
                            AppLanguage.ENGLISH -> "Last Auto-Book"
                        },
                        value = lastRunLabel,
                        isOk = lastRunHealthy,
                        isNeutral = lastAutoBookRun.timestampMs <= 0L,
                        onClick = { DarajaBackgroundHelper.openOemAutostartSettings(context) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("bg_health_autobook_pill")
                    )
                }
            }

            // Concise 2-line OEM-specific tip
            Text(
                text = DarajaBackgroundHelper.oemBackgroundTip(oemBrand, lang),
                style = MaterialTheme.typography.labelSmall,
                color = palette.muted,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.surface2)
                    .padding(horizontal = 11.dp, vertical = 8.dp)
            )

            // Action row: Test Background Alert (5s AlarmManager) + OEM Autostart shortcut
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        if (!isNotifEnabled) {
                            val msg = when (lang) {
                                AppLanguage.ARABIC -> "يرجى تفعيل الإشعارات أولاً لإجراء الاختبار"
                                AppLanguage.FRENCH -> "Activez d'abord les notifications pour tester"
                                AppLanguage.ENGLISH -> "Enable notifications first to run the test"
                            }
                            runCatching { Toast.makeText(context, msg, Toast.LENGTH_SHORT).show() }
                            DarajaBackgroundHelper.openNotificationSettings(context)
                        } else {
                            val mode = DarajaBackgroundHelper.scheduleTestBackgroundAlert(context)
                            val msg = when {
                                mode == null -> when (lang) {
                                    AppLanguage.ARABIC -> "تعذر جدولة اختبار التنبيه"
                                    AppLanguage.FRENCH -> "Impossible de planifier le test"
                                    AppLanguage.ENGLISH -> "Could not schedule test alert"
                                }
                                mode == "exact" -> when (lang) {
                                    AppLanguage.ARABIC -> "سيصلك تنبيه تجريبي بعد 5 ثوانٍ ✓ (دقيق)"
                                    AppLanguage.FRENCH -> "Alerte test dans 5 s ✓ (exacte)"
                                    AppLanguage.ENGLISH -> "Test alert scheduled in 5s ✓ (exact)"
                                }
                                else -> when (lang) {
                                    AppLanguage.ARABIC -> "تمت جدولة تنبيه تجريبي (قد يتأخر قليلاً بدون المنبّه الدقيق)"
                                    AppLanguage.FRENCH -> "Alerte test planifiée (peut tarder sans alarme exacte)"
                                    AppLanguage.ENGLISH -> "Test alert scheduled (may delay without exact alarms)"
                                }
                            }
                            runCatching { Toast.makeText(context, msg, Toast.LENGTH_LONG).show() }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.green,
                        contentColor = if (palette.isDark) Color(0xFF061610) else Color.White
                    ),
                    modifier = Modifier
                        .weight(1.35f)
                        .height(42.dp)
                        .testTag("settings_test_background_alert_btn")
                ) {
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "اختبار التنبيه (5ث)"
                            AppLanguage.FRENCH -> "Tester l'alerte (5s)"
                            AppLanguage.ENGLISH -> "Test Alert (5s)"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = { DarajaBackgroundHelper.openOemAutostartSettings(context) },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .testTag("settings_oem_autostart_btn")
                ) {
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "التشغيل التلقائي"
                            AppLanguage.FRENCH -> "Démarrage auto"
                            AppLanguage.ENGLISH -> "Autostart"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun BackgroundHealthPill(
    label: String,
    value: String,
    isOk: Boolean,
    isNeutral: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalDarajaPalette.current
    val fg = when {
        isNeutral -> palette.muted
        isOk -> palette.validatedFg
        else -> palette.pendingFg
    }
    val bg = when {
        isNeutral -> palette.surface2
        isOk -> palette.validatedBg
        else -> palette.pendingBg
    }
    val borderColor = when {
        isNeutral -> palette.border
        isOk -> palette.validatedFg.copy(alpha = 0.25f)
        else -> palette.pendingFg.copy(alpha = 0.30f)
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(0.8.dp, borderColor, RoundedCornerShape(14.dp))
            .darajaTactile(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

