package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.api.EstimatedAverageCalculator
import com.example.api.VerbatimNumber
import com.example.i18n.AppLanguage
import com.example.i18n.BidiText
import com.example.ui.components.AuroraStateIllustration
import com.example.ui.components.DarajaLoadingSkeleton
import com.example.ui.components.DarajaScreenHeader
import com.example.ui.components.GlassCard
import com.example.ui.components.MintIconBadge
import com.example.ui.components.OfficialSourceHeader
import com.example.ui.components.VerbatimCircularAverageRing
import com.example.ui.components.VerbatimGradeBadge
import com.example.ui.theme.BadgeSettingsBg
import com.example.ui.theme.BadgeSettingsFg
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDarajaStrings
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.MatteCardBorder
import com.example.ui.theme.MatteCardSurface
import com.example.ui.theme.MatteDarkBorder
import com.example.ui.theme.MatteDarkPrimary
import com.example.ui.theme.MatteDarkSurface
import com.example.ui.theme.MatteDarkTinted
import com.example.ui.theme.MatteHeroSurface
import com.example.ui.theme.MattePrimary
import com.example.ui.theme.MatteTintedSurface
import com.example.ui.theme.StatusErrorBg
import com.example.ui.theme.StatusErrorFg
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessFg
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.StatusWarningFg
import com.example.ui.theme.TabularGradeTextStyle
import com.example.viewmodel.DarajaSubScreen
import com.example.viewmodel.DarajaUiState
import com.example.viewmodel.StepStatus
import java.util.Locale

@Composable
fun SettingsScreen(
    uiState: DarajaUiState,
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleTheme: (Boolean) -> Unit,
    onConfigurePin: (String) -> Unit,
    onDisablePin: () -> Unit,
    onToggleScreenshotProtection: (Boolean) -> Unit = {},
    onToggleNotifications: (Boolean) -> Unit,
    onCheckGradesNow: () -> Unit,
    onOpenSubScreen: (DarajaSubScreen) -> Unit = {},
    onWipeAndLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalDarajaStrings.current
    val isDark = LocalIsDarkTheme.current
    val accentColor = if (isDark) MatteDarkPrimary else MattePrimary
    val borderColor = if (isDark) MatteDarkBorder else MatteCardBorder
    val tintedBg = if (isDark) MatteDarkTinted else MatteTintedSurface
    val settingsFg = if (isDark) MatteDarkPrimary else BadgeSettingsFg
    val settingsBg = if (isDark) MatteDarkTinted else BadgeSettingsBg
    val successFg = if (isDark) Color(0xFF6CD3A4) else StatusSuccessFg
    val warningFg = if (isDark) Color(0xFFE8A472) else StatusWarningFg
    val warningBg = if (isDark) Color(0xFF3A281A) else StatusWarningBg
    val errorFg = if (isDark) Color(0xFFE58288) else StatusErrorFg
    val errorBg = if (isDark) Color(0xFF3C1A1E) else StatusErrorBg
    var showPinSetupInput by rememberSaveable { mutableStateOf(false) }
    var newPinValue by rememberSaveable { mutableStateOf("") }
    // Settings -> About -> Diagnostics: collapsed and off by default
    var showDiagnostics by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        DarajaScreenHeader(
            title = strings.settingsScreenTitle,
            lastSyncedIso = uiState.lastSyncedIso,
            isStaleOffline = uiState.isStaleOffline
        )

        // 1. Language
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = strings.languageSection,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppLanguage.entries.forEach { lang ->
                        val selected = uiState.language == lang
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) MatteHeroSurface else tintedBg)
                                .border(
                                    1.dp,
                                    if (selected) MatteHeroSurface else borderColor,
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable { onSelectLanguage(lang) }
                                .padding(horizontal = 4.dp)
                                .testTag("settings_lang_${lang.code}")
                        ) {
                            Text(
                                text = lang.nativeLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 2. Theme
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = strings.themeSection,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val darkSelected = uiState.isDarkTheme
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (darkSelected) MatteHeroSurface else tintedBg)
                            .border(
                                1.dp,
                                if (darkSelected) MatteHeroSurface else borderColor,
                                RoundedCornerShape(14.dp)
                            )
                            .clickable { onToggleTheme(true) }
                            .testTag("theme_aurora_dark_button")
                    ) {
                        Text(
                            text = strings.auroraDarkTheme,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (darkSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                            fontWeight = if (darkSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (!darkSelected) MatteHeroSurface else tintedBg)
                            .border(
                                1.dp,
                                if (!darkSelected) MatteHeroSurface else borderColor,
                                RoundedCornerShape(14.dp)
                            )
                            .clickable { onToggleTheme(false) }
                            .testTag("theme_pearl_light_button")
                    ) {
                        Text(
                            text = strings.pearlLightTheme,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (!darkSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                            fontWeight = if (!darkSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        // 3. Security & Privacy
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MintIconBadge(
                        icon = Icons.Rounded.Shield,
                        tint = settingsFg,
                        backgroundColor = settingsBg,
                        containerSize = 44.dp,
                        iconSize = 24.dp,
                        cornerRadius = 14.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = strings.securitySection,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Text(
                    text = strings.appLockPinTitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = strings.appLockPinSubtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = if (uiState.screenshotProtectionEnabled) successFg else settingsFg,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.screenshotProtectionActive,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Switch(
                        checked = uiState.screenshotProtectionEnabled,
                        onCheckedChange = onToggleScreenshotProtection,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = MatteHeroSurface
                        ),
                        modifier = Modifier.testTag("flag_secure_toggle_switch")
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = settingsFg,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.aesGcmCacheActive,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (uiState.isPinConfigured) {
                    OutlinedButton(
                        onClick = onDisablePin,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, warningFg),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = warningBg,
                            contentColor = warningFg
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("disable_pin_button")
                    ) {
                        Text(strings.disablePinButton, color = warningFg, fontWeight = FontWeight.SemiBold)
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
                                focusedBorderColor = MattePrimary,
                                unfocusedBorderColor = borderColor,
                                focusedContainerColor = tintedBg,
                                unfocusedContainerColor = tintedBg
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
                                containerColor = MatteHeroSurface,
                                contentColor = Color.White
                            ),
                            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("save_pin_button")
                        ) {
                            Text(strings.confirmButton)
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = { showPinSetupInput = true },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, borderColor),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = tintedBg,
                            contentColor = accentColor
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("enable_pin_button")
                    ) {
                        Text(strings.setPinButton, color = accentColor, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // 4. Notifications
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        MintIconBadge(
                            icon = Icons.Rounded.Notifications,
                            tint = settingsFg,
                            backgroundColor = settingsBg,
                            containerSize = 44.dp,
                            iconSize = 24.dp,
                            cornerRadius = 14.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = strings.notificationsSection,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Switch(
                        checked = uiState.notificationsEnabled,
                        onCheckedChange = onToggleNotifications,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = MatteHeroSurface
                        ),
                        modifier = Modifier.testTag("notifications_toggle_switch")
                    )
                }

                Text(
                    text = strings.backgroundGradeCheckTitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = strings.backgroundGradeCheckSubtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${strings.nextScheduledCheckPrefix} ${BidiText.ltr(uiState.nextBackgroundCheckMinutes.toString())} ${strings.minutesUnit}",
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor,
                    fontWeight = FontWeight.SemiBold
                )

                OutlinedButton(
                    onClick = onCheckGradesNow,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, borderColor),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = tintedBg,
                        contentColor = accentColor
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("manual_check_grades_button")
                ) {
                    Text(strings.checkGradesNowButton, color = accentColor, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // 5. About (Unofficial Disclaimer appears ONCE here + Collapsed Diagnostics off by default)
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MintIconBadge(
                        icon = Icons.Rounded.Info,
                        tint = settingsFg,
                        backgroundColor = settingsBg,
                        containerSize = 44.dp,
                        iconSize = 24.dp,
                        cornerRadius = 14.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = strings.aboutSectionTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Text(
                    text = "${strings.appName} — ${strings.appSubtitle}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium
                )

                Text(
                    text = strings.officialSource,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Mandatory Disclaimer (appears once, in Settings -> About)
                Text(
                    text = strings.unofficialDisclaimer,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_unofficial_disclaimer")
                )

                // Diagnostics: collapsed and off by default
                OutlinedButton(
                    onClick = { showDiagnostics = !showDiagnostics },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, borderColor),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = tintedBg,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_diagnostics_toggle")
                ) {
                    Text(
                        text = if (showDiagnostics) strings.hideDiagnosticsLabel else strings.showDiagnosticsLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (showDiagnostics) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(tintedBg)
                            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
                            .padding(12.dp)
                            .testTag("settings_diagnostics_panel")
                    ) {
                        Text(
                            text = strings.diagnosticsTitle,
                            style = MaterialTheme.typography.labelLarge,
                            color = accentColor
                        )
                        if (uiState.syncStepDiagnostics.isEmpty()) {
                            Text(
                                text = strings.noDiagnosticsRecorded,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            uiState.syncStepDiagnostics.forEach { diag ->
                                val statusColor = when (diag.status) {
                                    StepStatus.SUCCESS -> successFg
                                    StepStatus.CACHED_OFFLINE -> warningFg
                                    StepStatus.LOADING -> accentColor
                                    StepStatus.FAILED -> errorFg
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
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = BidiText.ltr(diag.detail),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = statusColor
                                        )
                                    }
                                    if (diag.technicalDetails != null) {
                                        Text(
                                            text = BidiText.ltr(diag.technicalDetails.formatMultiLineReport()),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6. Wipe All Data & Sign Out
        Button(
            onClick = onWipeAndLogout,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = errorBg,
                contentColor = errorFg
            ),
            border = BorderStroke(1.dp, borderColor),
            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("wipe_and_logout_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(strings.wipeAndLogoutButton, fontWeight = FontWeight.SemiBold)
        }
    }
}

/**
 * Separate "Estimated average" screen labeled "Estimate – not official",
 * computed ONLY from official coefficients/credits and published marks in the data.
 * Never replaces official averages.
 */
@Composable
fun EstimatedAverageSubScreen(
    uiState: DarajaUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val strings = LocalDarajaStrings.current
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
        SubScreenTopBar(
            title = strings.estimateScreenTitle,
            onBack = onBack
        )

        // Prominent Badge: "Estimate – not official"
        val isDark = LocalIsDarkTheme.current
        val warnFg = if (isDark) Color(0xFFE8A472) else StatusWarningFg
        val warnBg = if (isDark) Color(0xFF3A281A) else StatusWarningBg
        val borderColor = if (isDark) MatteDarkBorder else MatteCardBorder
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(warnBg)
                .border(1.dp, borderColor, RoundedCornerShape(16.dp))
                .padding(16.dp)
                .testTag("estimate_not_official_banner")
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = warnFg,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.estimateNotOfficialBadge,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = warnFg
                    )
                }
                Text(
                    text = strings.estimateExplanation,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        GlassCard(modifier = Modifier.fillMaxWidth()) {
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
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        if (estimate.items.isEmpty()) {
            AuroraStateIllustration(
                title = strings.notPublishedYet
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                estimate.items.forEach { item ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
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
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val coeffDisplay = item.subjectCoefficient?.toString() ?: strings.missingDash
                                Text(
                                    text = "${strings.coefficientShort}: ${BidiText.ltr(coeffDisplay)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
            val isDark = LocalIsDarkTheme.current
            AuroraStateIllustration(
                title = strings.noDebtsRecorded,
                accentColor = if (isDark) Color(0xFF6CD3A4) else StatusSuccessFg,
                badgeBgColor = if (isDark) Color(0xFF19382A) else StatusSuccessBg
            )
        } else {
            uiState.academicDebts.forEach { yearDebt ->
                Text(
                    text = BidiText.ltr(yearDebt.annee),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    yearDebt.dette.forEach { course ->
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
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
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Medium,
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
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
                title = strings.notPublishedYet
            )
        } else {
            val rows = listOf(
                strings.deptStatus to discharge.sitDep,
                strings.facLibraryStatus to discharge.sitBf,
                strings.centralLibraryStatus to discharge.sitBc,
                strings.residenceStatus to discharge.sitRu,
                strings.scholarshipStatus to discharge.sitBrs
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rows.forEach { (label, cleared) ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            val isDark = LocalIsDarkTheme.current
                            val badgeFg = if (cleared) {
                                if (isDark) Color(0xFF6CD3A4) else StatusSuccessFg
                            } else {
                                if (isDark) Color(0xFFE8A472) else StatusWarningFg
                            }
                            val badgeBg = if (cleared) {
                                if (isDark) Color(0xFF19382A) else StatusSuccessBg
                            } else {
                                if (isDark) Color(0xFF3A281A) else StatusWarningBg
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(badgeBg)
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = if (cleared) strings.clearedBadge else strings.pendingBadge,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = badgeFg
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
fun ServerContractAuditSubScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val strings = LocalDarajaStrings.current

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
        SubScreenTopBar(
            title = strings.diagnosticsTitle,
            onBack = onBack
        )

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                verifiedEndpoints.forEach { ep ->
                    Text(
                        text = BidiText.ltr(ep),
                        style = TabularGradeTextStyle,
                        color = MaterialTheme.colorScheme.onSurface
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
    val isDark = LocalIsDarkTheme.current
    val borderColor = if (isDark) MatteDarkBorder else MatteCardBorder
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
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isDark) MatteDarkSurface else MatteCardSurface)
                    .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
