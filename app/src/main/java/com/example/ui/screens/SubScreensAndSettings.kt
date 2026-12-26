package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DarkMode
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
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WarningAmber
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.material.icons.rounded.AlarmOn
import androidx.compose.material.icons.rounded.BatteryChargingFull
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
    tactileFeedbackEnabled: Boolean = true,
    onToggleTactileFeedback: (Boolean) -> Unit = {},
    onReplaySplash: () -> Unit = {},
    onWipeAndLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalDarajaStrings.current
    val palette = LocalDarajaPalette.current
    val lang = LocalAppLanguage.current
    val isArabic = lang == AppLanguage.ARABIC

    var showPinSetupInput by rememberSaveable { mutableStateOf(false) }
    var newPinValue by rememberSaveable { mutableStateOf("") }
    var showDiagnostics by rememberSaveable { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showWhatsNewSheet by remember { mutableStateOf(false) }
    var showAccentSheet by remember { mutableStateOf(false) }
    var showSoundSheet by remember { mutableStateOf(false) }
    val settingsContext = androidx.compose.ui.platform.LocalContext.current
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val appVersionInfo = remember(settingsContext) {
        com.example.updates.AppVersionInfo.current(settingsContext)
    }
    val appVersionName = appVersionInfo.normalizedName
    val appVersionCode = appVersionInfo.versionCode

    var isNotifGranted by remember {
        mutableStateOf(com.example.ui.components.DarajaPermissionHelper.isNotificationGranted(settingsContext))
    }
    var isBatteryUnrestricted by remember {
        mutableStateOf(com.example.ui.components.DarajaPermissionHelper.isBatteryUnrestricted(settingsContext))
    }
    var canExactAlarm by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                runCatching {
                    val am = settingsContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
                    am?.canScheduleExactAlarms() ?: true
                }.getOrDefault(true)
            } else true
        )
    }
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                isNotifGranted = com.example.ui.components.DarajaPermissionHelper.isNotificationGranted(settingsContext)
                isBatteryUnrestricted = com.example.ui.components.DarajaPermissionHelper.isBatteryUnrestricted(settingsContext)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    canExactAlarm = runCatching {
                        val am = settingsContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
                        am?.canScheduleExactAlarms() ?: true
                    }.getOrDefault(true)
                }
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
        AppLanguage.ARABIC -> "درجة (Daraja) هو تطبيق غير رسمي ومستقل تم تطويره لتسهيل تجربة الطالب، ولا يتبع أو يُمثّل وزارة التعليم العالي والبحث العلمي (MESRS) أو منصة PROGRES / WebEtu أو الديوان الوطني للخدمات الجامعية (ONOU)."
        AppLanguage.FRENCH -> "Daraja est une application non officielle et indépendante développée pour faciliter la vie étudiante. Elle n'est ni affiliée ni représentative du MESRS, de PROGRES / WebEtu ou de l'ONOU."
        AppLanguage.ENGLISH -> "Daraja is an unofficial, independent student companion app and is not affiliated with or representing MESRS, PROGRES / WebEtu, or ONOU."
    }
    val disclaimerP2 = when (lang) {
        AppLanguage.ARABIC -> "يتصل التطبيق مباشرة من جهاز الطالب بالخوادم الرسمية باستخدام بيانات حسابه الخاصة، وتُحفظ الجلسة والبيانات محليًا ومشفرة داخل الهاتف فقط دون إرسالها إلى أي خادم خارجي."
        AppLanguage.FRENCH -> "L'application se connecte directement depuis l'appareil de l'étudiant aux serveurs officiels. La session et les données sont stockées localement et chiffrées sur le téléphone uniquement."
        AppLanguage.ENGLISH -> "The app connects directly from your device to official servers using your own credentials. Session tokens and data are stored locally and encrypted on your phone only."
    }
    val disclaimerP3 = when (lang) {
        AppLanguage.ARABIC -> "تبقى المنصات الرسمية هي المرجع المعتمد لأي قرارات أكاديمية أو حجوزات أو طعون."
        AppLanguage.FRENCH -> "Les plateformes officielles restent la seule référence pour toute décision académique, réservation ou recours."
        AppLanguage.ENGLISH -> "Official platforms remain the authoritative reference for any academic decisions, bookings, or appeals."
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        DarajaScreenHeader(
            title = if (isArabic) "الإعدادات" else strings.settingsScreenTitle,
            lastSyncedIso = uiState.lastSyncedIso,
            isStaleOffline = uiState.isStaleOffline
        )

        // ══════════════════════════════════════════════════════════════════
        // 1. الحساب والأمان (Account & Security)
        // ══════════════════════════════════════════════════════════════════
        SettingsGroupTitle(
            text = when (lang) {
                AppLanguage.ARABIC -> "الحساب والأمان"
                AppLanguage.FRENCH -> "Compte et sécurité"
                AppLanguage.ENGLISH -> "Account & Security"
            }
        )
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = palette.surface.copy(alpha = 1f),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // بيانات الحساب / البطاقة الرقمية
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onOpenSubScreen(DarajaSubScreen.STUDENT_CARD) }
                        .padding(vertical = 4.dp)
                        .testTag("settings_open_student_card"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    com.example.ui.components.Daraja3DIconBadge(
                        icon = Icons.Rounded.Badge,
                        topColor = Color(0xFF34C77B),
                        bottomColor = Color(0xFF157A4B),
                        size = 42.dp,
                        cornerRadius = 14.dp,
                        iconSize = 21.dp,
                        elevation = 5.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (studentName.isNotBlank()) BidiText.auto(studentName) else strings.digitalCardTitle,
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                            color = palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (!regNum.isNullOrBlank()) BidiText.ltr(regNum) else strings.digitalCardSubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.muted
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = null,
                        tint = palette.muted,
                        modifier = Modifier.size(22.dp)
                    )
                }

                HorizontalDivider(thickness = 1.dp, color = palette.border)

                // القفل بالبصمة أو الوجه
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
                        com.example.ui.components.Daraja3DIconBadge(
                            icon = Icons.Rounded.Fingerprint,
                            topColor = Color(0xFF2DD4BF),
                            bottomColor = Color(0xFF0F766E),
                            size = 42.dp,
                            cornerRadius = 14.dp,
                            iconSize = 21.dp,
                            elevation = 5.dp
                        )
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

                HorizontalDivider(thickness = 1.dp, color = palette.border)

                // القفل التلقائي برمز PIN
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    com.example.ui.components.Daraja3DIconBadge(
                        icon = Icons.Rounded.Lock,
                        topColor = Color(0xFFA77BFF),
                        bottomColor = Color(0xFF6B3FD1),
                        size = 42.dp,
                        cornerRadius = 14.dp,
                        iconSize = 20.dp,
                        elevation = 5.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isArabic) "القفل التلقائي (PIN)" else strings.appLockPinTitle,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.ink
                        )
                        Text(
                            text = strings.appLockPinSubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.muted
                        )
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("disable_pin_button")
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
                            onValueChange = {
                                if (it.length <= 4 && it.all { ch -> ch.isDigit() }) {
                                    newPinValue = it
                                }
                            },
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
                            modifier = Modifier
                                .weight(1f)
                                .testTag("setup_pin_input")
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
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.green,
                                contentColor = Color.White
                            ),
                            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("save_pin_button")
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("enable_pin_button")
                    ) {
                        Text(strings.setPinButton, color = palette.green, fontWeight = FontWeight.Bold)
                    }
                }

                HorizontalDivider(thickness = 1.dp, color = palette.border)

                // حماية لقطات الشاشة (FLAG_SECURE)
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
                        com.example.ui.components.Daraja3DIconBadge(
                            icon = Icons.Rounded.Shield,
                            topColor = Color(0xFF3FA9F5),
                            bottomColor = Color(0xFF1865B5),
                            size = 42.dp,
                            cornerRadius = 14.dp,
                            iconSize = 20.dp,
                            elevation = 5.dp
                        )
                        Column {
                            Text(
                                text = strings.screenshotProtectionActive,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.ink
                            )
                            Text(
                                text = strings.aesGcmCacheActive,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.muted
                            )
                        }
                    }
                    DarajaPillToggle(
                        checked = uiState.screenshotProtectionEnabled,
                        onCheckedChange = onToggleScreenshotProtection,
                        testTag = "flag_secure_toggle_switch"
                    )
                }

                HorizontalDivider(thickness = 1.dp, color = palette.border)

                // تسجيل الخروج
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onWipeAndLogout)
                        .padding(vertical = 4.dp)
                        .testTag("wipe_and_logout_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    com.example.ui.components.Daraja3DIconBadge(
                        icon = Icons.AutoMirrored.Rounded.Logout,
                        topColor = Color(0xFFFB7185),
                        bottomColor = Color(0xFFBE2F4A),
                        size = 42.dp,
                        cornerRadius = 14.dp,
                        iconSize = 20.dp,
                        elevation = 5.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isArabic) "تسجيل الخروج" else strings.wipeAndLogoutButton,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.danger
                        )
                        Text(
                            text = if (isArabic) "مسح الجلسة والبيانات المحلية" else "Clear local session & cache",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.muted
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = null,
                        tint = palette.danger.copy(alpha = 0.7f),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // ══════════════════════════════════════════════════════════════════
        // 2. الإشعارات والتنبيهات (Notifications & Alerts)
        // ══════════════════════════════════════════════════════════════════
        SettingsGroupTitle(
            text = when (lang) {
                AppLanguage.ARABIC -> "الإشعارات والتنبيهات"
                AppLanguage.FRENCH -> "Notifications et alertes"
                AppLanguage.ENGLISH -> "Notifications & Alerts"
            }
        )
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = palette.surface.copy(alpha = 1f),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // تفضيلات الإشعارات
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
                        com.example.ui.components.Daraja3DIconBadge(
                            icon = Icons.Rounded.Notifications,
                            topColor = Color(0xFFFFA94D),
                            bottomColor = Color(0xFFD96B16),
                            size = 42.dp,
                            cornerRadius = 14.dp,
                            iconSize = 21.dp,
                            elevation = 5.dp
                        )
                        Column {
                            Text(
                                text = strings.backgroundGradeCheckTitle,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.ink
                            )
                            Text(
                                text = strings.backgroundGradeCheckSubtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.muted
                            )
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("manual_check_grades_button")
                ) {
                    Text(strings.checkGradesNowButton, color = palette.green, fontWeight = FontWeight.Bold)
                }

                HorizontalDivider(thickness = 1.dp, color = palette.border)

                // نغمات التنبيه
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
                        com.example.ui.components.Daraja3DIconBadge(
                            icon = Icons.Rounded.VolumeUp,
                            topColor = Color(0xFF3FA9F5),
                            bottomColor = Color(0xFF1865B5),
                            size = 42.dp,
                            cornerRadius = 14.dp,
                            iconSize = 21.dp,
                            elevation = 5.dp
                        )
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
                            Text(
                                text = currentSoundName,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.muted
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = null,
                        tint = palette.muted,
                        modifier = Modifier.size(22.dp)
                    )
                }

                HorizontalDivider(thickness = 1.dp, color = palette.border)

                // الصلاحيات والبطارية في الخلفية (re-opens the 3-permission onboarding sheet)
                val allPermsReady = isNotifGranted && canExactAlarm && isBatteryUnrestricted
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onOpenPermissionsOnboarding() }
                        .padding(vertical = 4.dp)
                        .testTag("settings_battery_optimization_row"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    com.example.ui.components.Daraja3DIconBadge(
                        icon = Icons.Rounded.BatteryChargingFull,
                        topColor = if (allPermsReady) Color(0xFF34D399) else Color(0xFFFBBF24),
                        bottomColor = if (allPermsReady) Color(0xFF047857) else Color(0xFFD97706),
                        size = 42.dp,
                        cornerRadius = 14.dp,
                        iconSize = 21.dp,
                        elevation = 5.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "الصلاحيات والبطارية في الخلفية"
                                AppLanguage.FRENCH -> "Permissions & batterie"
                                AppLanguage.ENGLISH -> "Permissions & Background Battery"
                            },
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.ink
                        )
                        Text(
                            text = if (isArabic) "الإشعارات، المنبهات الدقيقة، وإلغاء قيود البطارية" else "Notifications, exact alarms & battery",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.muted
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (allPermsReady) palette.validatedBg else palette.pendingBg
                    ) {
                        Text(
                            text = if (allPermsReady) {
                                if (isArabic) "مفعّل" else "Ready"
                            } else {
                                if (isArabic) "ضبط" else "Setup"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (allPermsReady) palette.validatedFg else palette.pendingFg,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = null,
                        tint = palette.muted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // ══════════════════════════════════════════════════════════════════
        // 3. المظهر والتخصيص (Appearance & Customization)
        // ══════════════════════════════════════════════════════════════════
        SettingsGroupTitle(
            text = when (lang) {
                AppLanguage.ARABIC -> "المظهر والتخصيص"
                AppLanguage.FRENCH -> "Apparence et personnalisation"
                AppLanguage.ENGLISH -> "Appearance & Customization"
            }
        )
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = palette.surface.copy(alpha = 1f),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // الوضع الداكن toggle with circular theme wave origin capture
                val themeWaveTrigger = com.example.ui.components.LocalThemeWaveTrigger.current
                var darkToggleOrigin by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
                val tactile = com.example.ui.components.rememberDarajaTactileController()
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
                        com.example.ui.components.Daraja3DIconBadge(
                            icon = Icons.Rounded.DarkMode,
                            topColor = Color(0xFF6366F1),
                            bottomColor = Color(0xFF3730A3),
                            size = 42.dp,
                            cornerRadius = 14.dp,
                            iconSize = 21.dp,
                            elevation = 5.dp
                        )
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
                            Text(
                                text = darkStatusSubtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.muted
                            )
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

                // 3-chip mode selector (تلقائي / فاتح / داكن)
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
                                .height(48.dp)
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

                HorizontalDivider(thickness = 1.dp, color = palette.border)

                // الصوت والاهتزاز اللمسي (Tactile sound & micro-haptics toggle)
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
                        com.example.ui.components.Daraja3DIconBadge(
                            icon = Icons.Rounded.VolumeUp,
                            topColor = palette.greenLight,
                            bottomColor = palette.greenDark,
                            size = 42.dp,
                            cornerRadius = 14.dp,
                            iconSize = 21.dp,
                            elevation = 5.dp
                        )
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

                HorizontalDivider(thickness = 1.dp, color = palette.border)

                // اللغة — Frosted glass dropdown popover (AR / FR / EN)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        com.example.ui.components.Daraja3DIconBadge(
                            icon = Icons.Rounded.Language,
                            topColor = Color(0xFF38BDF8),
                            bottomColor = Color(0xFF0369A1),
                            size = 42.dp,
                            cornerRadius = 14.dp,
                            iconSize = 21.dp,
                            elevation = 5.dp
                        )
                        Column {
                            Text(
                                text = strings.languageSection,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.ink
                            )
                            Text(
                                text = uiState.language.nativeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.muted
                            )
                        }
                    }
                    com.example.ui.components.GlassLanguageDropdownButton(
                        selectedLanguage = uiState.language,
                        onSelectLanguage = onSelectLanguage,
                        compact = false,
                        testTag = "settings_language_dropdown"
                    )
                }

                HorizontalDivider(thickness = 1.dp, color = palette.border)

                // الألوان الرئيسية الـ 8
                val currentAccent = uiState.accentPalette
                val currentAccentDot = if (palette.isDark) currentAccent.darkPrimary else currentAccent.lightPrimary
                val currentAccentName = when (lang) {
                    AppLanguage.ARABIC -> currentAccent.labelAr
                    AppLanguage.FRENCH -> currentAccent.labelFr
                    AppLanguage.ENGLISH -> currentAccent.labelEn
                }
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
                        com.example.ui.components.Daraja3DIconBadge(
                            icon = Icons.Rounded.Palette,
                            topColor = Color(0xFFFB7185),
                            bottomColor = Color(0xFFBE2F4A),
                            size = 42.dp,
                            cornerRadius = 14.dp,
                            iconSize = 21.dp,
                            elevation = 5.dp
                        )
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(currentAccentDot)
                                )
                                Text(
                                    text = currentAccentName,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.muted
                                )
                            }
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = null,
                        tint = palette.muted,
                        modifier = Modifier.size(22.dp)
                    )
                }

                HorizontalDivider(thickness = 1.dp, color = palette.border)

                // إعادة شاشة البداية (Replay Splash -> Login Morph)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            tactile.tap()
                            onReplaySplash()
                        }
                        .padding(vertical = 4.dp)
                        .testTag("settings_replay_splash_row"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        com.example.ui.components.Daraja3DIconBadge(
                            icon = Icons.Rounded.Refresh,
                            topColor = palette.greenLight,
                            bottomColor = palette.greenDark,
                            size = 42.dp,
                            cornerRadius = 14.dp,
                            iconSize = 21.dp,
                            elevation = 5.dp
                        )
                        Column {
                            Text(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "↻ إعادة شاشة البداية"
                                    AppLanguage.FRENCH -> "↻ Rejouer l'animation d'accueil"
                                    AppLanguage.ENGLISH -> "↻ Replay Splash Animation"
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.ink
                            )
                            Text(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "معاينة حركة تحوّل الشعار إلى تسجيل الدخول"
                                    AppLanguage.FRENCH -> "Aperçu du morphing Splash → Connexion"
                                    AppLanguage.ENGLISH -> "Preview Splash → Login morph transition"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.muted
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = null,
                        tint = palette.muted,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // ══════════════════════════════════════════════════════════════════
        // 4. الخدمات والأدوات (Services & Tools)
        // ══════════════════════════════════════════════════════════════════
        SettingsGroupTitle(
            text = when (lang) {
                AppLanguage.ARABIC -> "الخدمات والأدوات"
                AppLanguage.FRENCH -> "Services et outils"
                AppLanguage.ENGLISH -> "Services & Tools"
            }
        )
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = palette.surface.copy(alpha = 1f),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // شهادة التسجيل PDF
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onOpenSubScreen(DarajaSubScreen.ENROLLMENT_CERTIFICATE) }
                        .padding(vertical = 4.dp)
                        .testTag("settings_open_certificate_pdf"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    com.example.ui.components.Daraja3DIconBadge(
                        icon = Icons.Rounded.PictureAsPdf,
                        topColor = Color(0xFFFB7185),
                        bottomColor = Color(0xFFBE2F4A),
                        size = 42.dp,
                        cornerRadius = 14.dp,
                        iconSize = 21.dp,
                        elevation = 5.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isArabic) "شهادة التسجيل PDF" else "Enrollment Certificate PDF",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.ink
                        )
                        Text(
                            text = if (isArabic) "معاينة وتنزيل شهادة مدرسية بصيغة A4" else "Generate A4 certificate from PROGRES",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.muted
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = null,
                        tint = palette.muted,
                        modifier = Modifier.size(22.dp)
                    )
                }

                HorizontalDivider(thickness = 1.dp, color = palette.border)

                // مساعد المنحة
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onOpenSubScreen(DarajaSubScreen.SCHOLARSHIP) }
                        .padding(vertical = 4.dp)
                        .testTag("settings_open_scholarship"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    com.example.ui.components.Daraja3DIconBadge(
                        icon = Icons.Rounded.School,
                        topColor = Color(0xFF34C77B),
                        bottomColor = Color(0xFF157A4B),
                        size = 42.dp,
                        cornerRadius = 14.dp,
                        iconSize = 21.dp,
                        elevation = 5.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isArabic) "مساعد المنحة" else "Scholarship Assistant",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.ink
                        )
                        Text(
                            text = if (isArabic) "تجهيز ملفات منحتي وبوابة E-MINHA" else "Prepare checklist & Eminha portal",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.muted
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = null,
                        tint = palette.muted,
                        modifier = Modifier.size(22.dp)
                    )
                }

                HorizontalDivider(thickness = 1.dp, color = palette.border)

                // الجدول الأسبوعي
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onOpenTimetable() }
                        .padding(vertical = 4.dp)
                        .testTag("settings_open_timetable"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    com.example.ui.components.Daraja3DIconBadge(
                        icon = Icons.Rounded.CalendarMonth,
                        topColor = Color(0xFFA77BFF),
                        bottomColor = Color(0xFF6B3FD1),
                        size = 42.dp,
                        cornerRadius = 14.dp,
                        iconSize = 21.dp,
                        elevation = 5.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isArabic) "الجدول الأسبوعي" else "Weekly Timetable",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.ink
                        )
                        Text(
                            text = if (isArabic) "توقيت الحصص والتذكيرات المخصصة" else "Schedule & custom class reminders",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.muted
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
        }

        // ══════════════════════════════════════════════════════════════════
        // 5. حول التطبيق والدعم (About & Support)
        // ══════════════════════════════════════════════════════════════════
        SettingsGroupTitle(
            text = when (lang) {
                AppLanguage.ARABIC -> "حول التطبيق والدعم"
                AppLanguage.FRENCH -> "À propos et support"
                AppLanguage.ENGLISH -> "About & Support"
            }
        )
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = palette.surface.copy(alpha = 1f),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // البلاغات والاقتراحات
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onOpenSubScreen(DarajaSubScreen.FEEDBACK) }
                        .padding(vertical = 4.dp)
                        .testTag("settings_open_feedback"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    com.example.ui.components.Daraja3DIconBadge(
                        icon = Icons.Rounded.Feedback,
                        topColor = Color(0xFFFFA94D),
                        bottomColor = Color(0xFFD96B16),
                        size = 42.dp,
                        cornerRadius = 14.dp,
                        iconSize = 20.dp,
                        elevation = 5.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "البلاغات والاقتراحات"
                                AppLanguage.FRENCH -> "Signalements & Suggestions"
                                AppLanguage.ENGLISH -> "Reports & Suggestions"
                            },
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.ink
                        )
                        Text(
                            text = BidiText.ltr(DEVELOPER_EMAIL),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.muted
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = null,
                        tint = palette.muted,
                        modifier = Modifier.size(22.dp)
                    )
                }

                HorizontalDivider(thickness = 1.dp, color = palette.border)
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
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(palette.greenSoft)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = palette.green,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "درجة | Daraja",
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.ink
                            )
                            Text(
                                text = versionText,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.green
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = null,
                        tint = palette.muted,
                        modifier = Modifier.size(22.dp)
                    )
                }

                HorizontalDivider(thickness = 1.dp, color = palette.border)

                // Exact App Version + Modern "What's New" Bottom Sheet Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showWhatsNewSheet = true }
                        .padding(vertical = 4.dp)
                        .testTag("settings_whats_new_row"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(palette.greenSoft)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = palette.green,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "إصدار التطبيق وأبرز التحسينات"
                                AppLanguage.FRENCH -> "Version & nouveautés"
                                AppLanguage.ENGLISH -> "App Version & What's New"
                            },
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.ink
                        )
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "تحقق من تحديثات GitHub وسجل المميزات"
                                AppLanguage.FRENCH -> "Vérifier les mises à jour GitHub"
                                AppLanguage.ENGLISH -> "Check GitHub updates & release notes"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = palette.muted
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.greenSoft,
                        border = BorderStroke(1.dp, palette.green.copy(alpha = 0.25f))
                    ) {
                        Text(
                            text = BidiText.ltr("v$appVersionName • #$appVersionCode"),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.green,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            maxLines = 1
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = null,
                        tint = palette.muted,
                        modifier = Modifier.size(22.dp)
                    )
                }

                // Clear, formatted unofficial disclaimer block
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.surface2)
                        .border(1.dp, palette.border, RoundedCornerShape(16.dp))
                        .padding(14.dp)
                        .testTag("settings_unofficial_disclaimer")
                ) {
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

                // Diagnostics: collapsed and off by default
                OutlinedButton(
                    onClick = { showDiagnostics = !showDiagnostics },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, palette.border),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = palette.surface2,
                        contentColor = palette.muted
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_diagnostics_toggle")
                ) {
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
                        Text(
                            text = strings.diagnosticsTitle,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = palette.green
                        )
                        if (uiState.syncStepDiagnostics.isEmpty()) {
                            Text(
                                text = strings.noDiagnosticsRecorded,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.muted
                            )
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
                                        Text(
                                            text = BidiText.ltr(diag.stepName),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.muted,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = BidiText.ltr(diag.detail),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = statusColor
                                        )
                                    }
                                    if (diag.technicalDetails != null) {
                                        Text(
                                            text = BidiText.ltr(diag.technicalDetails.formatMultiLineReport()),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.muted
                                        )
                                    }
                                }
                            }
                        }
                        if (!uiState.photoFetchDebugNote.isNullOrBlank()) {
                            Text(
                                text = BidiText.ltr("Student photo: ${uiState.photoFetchDebugNote}"),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.pendingFg
                            )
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
            containerColor = palette.surface,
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
            containerColor = palette.surface,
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

@Composable
private fun SettingsGroupTitle(text: String) {
    val palette = LocalDarajaPalette.current
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        color = palette.muted,
        modifier = Modifier.padding(horizontal = 4.dp)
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

@Composable
fun EstimatedAverageSubScreen(
    uiState: DarajaUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val strings = LocalDarajaStrings.current
    val palette = LocalDarajaPalette.current
    val isArabic = LocalAppLanguage.current == AppLanguage.ARABIC

    val estimate = remember(
        uiState.examResults,
        uiState.continuousAssessments,
        uiState.courseCoefficients
    ) {
        EstimatedAverageCalculator.computeEstimate(
            examResults = uiState.examResults,
            continuousAssessments = uiState.continuousAssessments,
            courseCoefficients = uiState.courseCoefficients
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SubScreenTopBar(title = strings.estimateScreenTitle, onBack = onBack)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(palette.pendingBg)
                .border(1.dp, palette.pendingFg.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                .padding(16.dp)
                .testTag("estimate_not_official_banner")
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = palette.pendingFg,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.estimateNotOfficialBadge,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.pendingFg
                    )
                }
                Text(
                    text = strings.estimateExplanation,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.ink
                )
            }
        }

        GlassCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val estNumber = estimate.estimatedAverage?.let {
                    VerbatimNumber(
                        rawText = String.format(Locale.US, "%.2f", it),
                        numericValue = it
                    )
                }
                VerbatimCircularAverageRing(
                    average = estNumber,
                    label = strings.estimateNotOfficialBadge
                )
                Text(
                    text = "${strings.publishedModulesCountLabel} ${BidiText.ltr("${estimate.completeModulesCount} / ${estimate.totalModulesCount}")}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.green
                )
            }
        }

        if (estimate.items.isEmpty()) {
            AuroraStateIllustration(
                title = strings.notPublishedYet,
                accentColor = palette.green,
                badgeBgColor = palette.greenSoft
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                estimate.items.forEach { item ->
                    GlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = BidiText.auto(if (isArabic) item.subjectLabelAr else item.subjectLabelFr),
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.ink,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val coeffDisplay = item.subjectCoefficient?.toString() ?: strings.missingDash
                                Text(
                                    text = "${strings.coefficientShort}: ${BidiText.ltr(coeffDisplay)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.muted
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            val itemEst = item.estimatedModuleAverage?.let {
                                VerbatimNumber(
                                    rawText = String.format(Locale.US, "%.2f", it),
                                    numericValue = it
                                )
                            }
                            VerbatimGradeBadge(number = itemEst)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AcademicDebtsSubScreen(
    uiState: DarajaUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val strings = LocalDarajaStrings.current
    val palette = LocalDarajaPalette.current
    val isArabic = LocalAppLanguage.current == AppLanguage.ARABIC

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SubScreenTopBar(title = strings.debtsScreenTitle, onBack = onBack)
        OfficialSourceHeader(
            lastSyncedIso = uiState.lastSyncedIso,
            isStaleOffline = uiState.isStaleOffline
        )

        if (uiState.isLoading && uiState.academicDebts.isEmpty()) {
            DarajaLoadingSkeleton(cardCount = 2)
        } else if (uiState.academicDebts.isEmpty()) {
            AuroraStateIllustration(
                title = strings.noDebtsRecorded,
                accentColor = palette.validatedFg,
                badgeBgColor = palette.validatedBg
            )
        } else {
            uiState.academicDebts.forEach { yearDebt ->
                Text(
                    text = BidiText.ltr(yearDebt.annee),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.green
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    yearDebt.dette.forEach { course ->
                        GlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = BidiText.auto(if (isArabic) course.mcAr else course.mcFr),
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.ink,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val subText = if (isArabic) {
                                        "${BidiText.auto(course.nar)} • ${BidiText.auto(course.par)}"
                                    } else {
                                        "${BidiText.auto(course.nfr)} • ${BidiText.auto(course.pfr)}"
                                    }
                                    Text(
                                        text = subText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.muted
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                VerbatimGradeBadge(number = course.md ?: course.m)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AcademicDischargeSubScreen(
    uiState: DarajaUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val strings = LocalDarajaStrings.current
    val palette = LocalDarajaPalette.current
    val discharge = uiState.studentDischarge

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SubScreenTopBar(title = strings.dischargeScreenTitle, onBack = onBack)
        OfficialSourceHeader(
            lastSyncedIso = uiState.lastSyncedIso,
            isStaleOffline = uiState.isStaleOffline
        )

        if (uiState.isLoading && discharge == null) {
            DarajaLoadingSkeleton(cardCount = 3)
        } else if (discharge == null) {
            AuroraStateIllustration(
                title = strings.notPublishedYet,
                accentColor = palette.green,
                badgeBgColor = palette.greenSoft
            )
        } else {
            val rows = listOf(
                strings.deptStatus to discharge.sitDep,
                strings.facLibraryStatus to discharge.sitBf,
                strings.centralLibraryStatus to discharge.sitBc,
                strings.residenceStatus to discharge.sitRu,
                strings.scholarshipStatus to discharge.sitBrs
            )
            GlassCard(cornerRadius = 22.dp, contentPadding = 6.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    rows.forEachIndexed { idx, (label, cleared) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                color = palette.ink,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (cleared) palette.validatedBg else palette.pendingBg)
                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = if (cleared) strings.clearedBadge else strings.pendingBadge,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (cleared) palette.validatedFg else palette.pendingFg
                                )
                            }
                        }
                        if (idx < rows.lastIndex) {
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = palette.border,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ServerContractAuditSubScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val strings = LocalDarajaStrings.current
    val palette = LocalDarajaPalette.current

    val verifiedEndpoints = listOf(
        "POST /authentication/v1/",
        "GET  /infos/bac/{uuid}/individu",
        "GET  /infos/bac/{uuid}/dias",
        "GET  /infos/AnneeAcademiqueEncours",
        "GET  /infos/bac/{uuid}/anneeAcademique/{academicYearId}/dia",
        "GET  /infos/image/{uuid}",
        "GET  /infos/logoEtablissement/{etablissementId}",
        "GET  /infos/niveau/{niveauId}/periodes",
        "GET  /infos/planningSession/dia/{cardId}/noteExamens",
        "GET  /infos/controleContinue/dia/{cardId}/notesCC",
        "GET  /infos/bac/{uuid}/dias/{enrollmentId}/periode/bilans",
        "GET  /infos/bac/{uuid}/dia/{enrollmentId}/annuel/bilan",
        "GET  /infos/offreFormation/{ofId}/niveau/{niveauId}/Coefficients",
        "GET  /infos/dia/{cardId}/groups",
        "GET  /infos/seanceEmploi/inscription/{enrollmentId}",
        "GET  /infos/dettes/{uuid}",
        "GET  /{uuid}/qitus"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("server_contract_audit_screen"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SubScreenTopBar(title = strings.diagnosticsTitle, onBack = onBack)

        GlassCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                verifiedEndpoints.forEach { ep ->
                    Text(
                        text = BidiText.ltr(ep),
                        style = TabularGradeTextStyle,
                        color = palette.ink
                    )
                }
            }
        }
    }
}

@Composable
private fun SubScreenTopBar(
    title: String,
    onBack: () -> Unit
) {
    val palette = LocalDarajaPalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("subscreen_back_button")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.surface)
                    .border(1.dp, palette.border, RoundedCornerShape(14.dp))
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = title,
                    tint = palette.ink,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = palette.ink
        )
    }
}
