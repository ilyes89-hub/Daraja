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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.GradeAmber
import com.example.ui.theme.GradeCoral
import com.example.ui.theme.GradeEmerald
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDarajaStrings
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.MintAccent
import com.example.ui.theme.MintNavActiveStart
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
    val accentColor = if (isDark) MintAccent else EmeraldDeep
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
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    when {
                                        selected && isDark -> MintAccent.copy(alpha = 0.24f)
                                        selected -> MintNavActiveStart
                                        isDark -> Color.White.copy(alpha = 0.05f)
                                        else -> Color.White.copy(alpha = 0.72f)
                                    }
                                )
                                .border(
                                    1.dp,
                                    when {
                                        selected -> accentColor
                                        isDark -> Color.White.copy(alpha = 0.12f)
                                        else -> Color.White.copy(alpha = 0.95f)
                                    },
                                    RoundedCornerShape(18.dp)
                                )
                                .clickable { onSelectLanguage(lang) }
                                .padding(horizontal = 4.dp)
                                .testTag("settings_lang_${lang.code}")
                        ) {
                            Text(
                                text = lang.nativeLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) accentColor else MaterialTheme.colorScheme.onSurface,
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
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                when {
                                    darkSelected && isDark -> MintAccent.copy(alpha = 0.24f)
                                    darkSelected -> MintNavActiveStart
                                    isDark -> Color.White.copy(alpha = 0.05f)
                                    else -> Color.White.copy(alpha = 0.72f)
                                }
                            )
                            .border(
                                1.dp,
                                when {
                                    darkSelected -> accentColor
                                    isDark -> Color.White.copy(alpha = 0.12f)
                                    else -> Color.White.copy(alpha = 0.95f)
                                },
                                RoundedCornerShape(18.dp)
                            )
                            .clickable { onToggleTheme(true) }
                            .testTag("theme_aurora_dark_button")
                    ) {
                        Text(
                            text = strings.auroraDarkTheme,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (darkSelected) accentColor else MaterialTheme.colorScheme.onSurface,
                            fontWeight = if (darkSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                when {
                                    !darkSelected && isDark -> MintAccent.copy(alpha = 0.24f)
                                    !darkSelected -> MintNavActiveStart
                                    isDark -> Color.White.copy(alpha = 0.05f)
                                    else -> Color.White.copy(alpha = 0.72f)
                                }
                            )
                            .border(
                                1.dp,
                                when {
                                    !darkSelected -> accentColor
                                    isDark -> Color.White.copy(alpha = 0.12f)
                                    else -> Color.White.copy(alpha = 0.95f)
                                },
                                RoundedCornerShape(18.dp)
                            )
                            .clickable { onToggleTheme(false) }
                            .testTag("theme_pearl_light_button")
                    ) {
                        Text(
                            text = strings.pearlLightTheme,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (!darkSelected) accentColor else MaterialTheme.colorScheme.onSurface,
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
                        icon = Icons.Outlined.Shield,
                        containerSize = 36.dp,
                        iconSize = 18.dp,
                        cornerRadius = 15.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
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
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = if (uiState.screenshotProtectionEnabled) GradeEmerald else accentColor,
                            modifier = Modifier.size(16.dp)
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
                            checkedTrackColor = accentColor
                        ),
                        modifier = Modifier.testTag("flag_secure_toggle_switch")
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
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
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, GradeAmber.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("disable_pin_button")
                    ) {
                        Text(strings.disablePinButton, color = GradeAmber)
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
                            shape = RoundedCornerShape(16.dp),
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
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldDeep,
                                contentColor = Color.White
                            ),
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
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("enable_pin_button")
                    ) {
                        Text(strings.setPinButton, color = accentColor)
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
                            icon = Icons.Outlined.Notifications,
                            containerSize = 36.dp,
                            iconSize = 18.dp,
                            cornerRadius = 15.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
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
                            checkedTrackColor = accentColor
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
                    color = accentColor
                )

                OutlinedButton(
                    onClick = onCheckGradesNow,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("manual_check_grades_button")
                ) {
                    Text(strings.checkGradesNowButton, color = accentColor)
                }
            }
        }

        // 5. About (Unofficial Disclaimer appears ONCE here + Collapsed Diagnostics off by default)
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MintIconBadge(
                        icon = Icons.Outlined.Info,
                        containerSize = 36.dp,
                        iconSize = 18.dp,
                        cornerRadius = 15.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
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
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f)),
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
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f))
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
                                    StepStatus.SUCCESS -> GradeEmerald
                                    StepStatus.CACHED_OFFLINE -> GradeAmber
                                    StepStatus.LOADING -> accentColor
                                    StepStatus.FAILED -> GradeCoral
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
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = GradeCoral.copy(alpha = 0.14f),
                contentColor = GradeCoral
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .border(1.dp, GradeCoral.copy(alpha = 0.42f), RoundedCornerShape(18.dp))
                .testTag("wipe_and_logout_button")
        ) {
            Icon(
                imageVector = Icons.Outlined.DeleteOutline,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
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
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(GradeAmber.copy(alpha = 0.14f))
                .border(1.dp, GradeAmber.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                .padding(16.dp)
                .testTag("estimate_not_official_banner")
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.WarningAmber,
                        contentDescription = null,
                        tint = GradeAmber,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.estimateNotOfficialBadge,
                        style = MaterialTheme.typography.titleMedium,
                        color = GradeAmber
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
            AuroraStateIllustration(
                title = strings.noDebtsRecorded,
                accentColor = GradeEmerald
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
                            val color = if (cleared) GradeEmerald else GradeAmber
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(color.copy(alpha = 0.14f))
                                    .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = if (cleared) strings.clearedBadge else strings.pendingBadge,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = color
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
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("subscreen_back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
