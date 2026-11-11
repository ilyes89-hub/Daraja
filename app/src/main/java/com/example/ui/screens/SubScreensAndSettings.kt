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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.WarningAmber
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.api.EstimatedAverageCalculator
import com.example.api.VerbatimNumber
import com.example.i18n.AppLanguage
import com.example.ui.components.AuroraStateIllustration
import com.example.ui.components.GlassCard
import com.example.ui.components.OfficialSourceHeader
import com.example.ui.components.VerbatimCircularAverageRing
import com.example.ui.components.VerbatimGradeBadge
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.AuroraMagenta
import com.example.ui.theme.AuroraViolet
import com.example.ui.theme.GradeAmber
import com.example.ui.theme.GradeCoral
import com.example.ui.theme.GradeEmerald
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDarajaStrings
import com.example.ui.theme.TabularGradeTextStyle
import com.example.ui.theme.gradeColorFor
import com.example.viewmodel.DarajaSubScreen
import com.example.viewmodel.DarajaUiState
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
    onOpenSubScreen: (DarajaSubScreen) -> Unit,
    onWipeAndLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalDarajaStrings.current
    var showPinSetupInput by rememberSaveable { mutableStateOf(false) }
    var newPinValue by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = strings.settingsScreenTitle,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        // 1. Language & RTL/LTR Direction
        GlassCard(glowColor = AuroraCyan, modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (selected) AuroraViolet.copy(alpha = 0.30f)
                                    else Color.White.copy(alpha = 0.05f)
                                )
                                .border(
                                    1.dp,
                                    if (selected) AuroraCyan else Color.White.copy(alpha = 0.12f),
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable { onSelectLanguage(lang) }
                                .padding(vertical = 10.dp)
                                .testTag("settings_lang_${lang.code}")
                        ) {
                            Text(
                                text = lang.nativeLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) AuroraCyan else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // 2. Theme (Aurora Dark #0B0B1A / Pearl Light #F5F6FF)
        GlassCard(glowColor = AuroraViolet, modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = strings.themeSection,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val darkSelected = uiState.isDarkTheme
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (darkSelected) AuroraViolet.copy(alpha = 0.30f)
                                else Color.White.copy(alpha = 0.05f)
                            )
                            .border(
                                1.dp,
                                if (darkSelected) AuroraCyan else Color.White.copy(alpha = 0.12f),
                                RoundedCornerShape(14.dp)
                            )
                            .clickable { onToggleTheme(true) }
                            .padding(vertical = 12.dp)
                            .testTag("theme_aurora_dark_button")
                    ) {
                        Text(
                            text = strings.auroraDarkTheme,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (darkSelected) AuroraCyan else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (!darkSelected) AuroraViolet.copy(alpha = 0.30f)
                                else Color.White.copy(alpha = 0.05f)
                            )
                            .border(
                                1.dp,
                                if (!darkSelected) AuroraCyan else Color.White.copy(alpha = 0.12f),
                                RoundedCornerShape(14.dp)
                            )
                            .clickable { onToggleTheme(false) }
                            .padding(vertical = 12.dp)
                            .testTag("theme_pearl_light_button")
                    ) {
                        Text(
                            text = strings.pearlLightTheme,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (!darkSelected) AuroraCyan else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // 3. Security & PIN Auto-Lock (60s) + FLAG_SECURE + AES-GCM
        GlassCard(glowColor = GradeEmerald, modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = null,
                        tint = GradeEmerald,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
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
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = strings.appLockPinSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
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
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = if (uiState.screenshotProtectionEnabled) GradeEmerald else AuroraCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.screenshotProtectionActive,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (uiState.screenshotProtectionEnabled) GradeEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = uiState.screenshotProtectionEnabled,
                        onCheckedChange = onToggleScreenshotProtection,
                        colors = SwitchDefaults.colors(checkedThumbColor = GradeEmerald),
                        modifier = Modifier.testTag("flag_secure_toggle_switch")
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = AuroraCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.aesGcmCacheActive,
                        style = MaterialTheme.typography.labelSmall,
                        color = AuroraCyan
                    )
                }

                if (uiState.isPinConfigured) {
                    OutlinedButton(
                        onClick = onDisablePin,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, GradeAmber.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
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
                            label = { Text("4-Digit PIN") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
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
                            colors = ButtonDefaults.buttonColors(containerColor = AuroraViolet),
                            modifier = Modifier.testTag("save_pin_button")
                        ) {
                            Text("OK")
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = { showPinSetupInput = true },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, AuroraCyan.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("enable_pin_button")
                    ) {
                        Text(strings.setPinButton, color = AuroraCyan)
                    }
                }
            }
        }

        // 4. Periodic Background New-Grade Notifications (30-60m with jitter)
        GlassCard(glowColor = AuroraCyan, modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = AuroraCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.notificationsSection,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Switch(
                        checked = uiState.notificationsEnabled,
                        onCheckedChange = onToggleNotifications,
                        colors = SwitchDefaults.colors(checkedThumbColor = AuroraCyan),
                        modifier = Modifier.testTag("notifications_toggle_switch")
                    )
                }

                Text(
                    text = strings.backgroundGradeCheckTitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = strings.backgroundGradeCheckSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${strings.nextScheduledCheckPrefix} ${uiState.nextBackgroundCheckMinutes} min",
                    style = TabularGradeTextStyle.copy(fontSize = 13.sp),
                    color = AuroraCyan
                )

                OutlinedButton(
                    onClick = onCheckGradesNow,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, AuroraCyan.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_check_grades_button")
                ) {
                    Text(strings.checkGradesNowButton, color = AuroraCyan)
                }
            }
        }

        // 5. Server Contract & Unverified Audit Sheet
        GlassCard(glowColor = AuroraViolet, modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = strings.contractAndAuditSection,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                OutlinedButton(
                    onClick = { onOpenSubScreen(DarajaSubScreen.SERVER_CONTRACT_AUDIT) },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, AuroraViolet.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_open_contract_audit_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Code,
                        contentDescription = null,
                        tint = AuroraCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.viewServerContractButton, color = AuroraCyan)
                }
            }
        }

        // 6. Wipe All Data & Sign Out
        Button(
            onClick = onWipeAndLogout,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = GradeCoral.copy(alpha = 0.22f),
                contentColor = GradeCoral
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .border(1.dp, GradeCoral.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                .testTag("wipe_and_logout_button")
        ) {
            Icon(imageVector = Icons.Default.DeleteForever, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(strings.wipeAndLogoutButton, fontWeight = FontWeight.Bold)
        }

        // 7. Mandatory Disclaimer
        Text(
            text = strings.unofficialDisclaimer,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
                .testTag("settings_unofficial_disclaimer")
        )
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

        // Mandatory Prominent Badge: "Estimate – not official"
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(GradeAmber.copy(alpha = 0.16f))
                .border(1.dp, GradeAmber.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                .padding(14.dp)
                .testTag("estimate_not_official_banner")
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.WarningAmber,
                        contentDescription = null,
                        tint = GradeAmber,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.estimateNotOfficialBadge,
                        style = MaterialTheme.typography.titleMedium,
                        color = GradeAmber,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = strings.estimateExplanation,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        GlassCard(glowColor = AuroraViolet, modifier = Modifier.fillMaxWidth()) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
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
                    text = "${strings.publishedModulesCountLabel} ${estimate.completeModulesCount} / ${estimate.totalModulesCount}",
                    style = TabularGradeTextStyle.copy(fontSize = 13.sp),
                    color = AuroraCyan
                )
            }
        }

        if (estimate.items.isEmpty()) {
            AuroraStateIllustration(
                title = strings.notPublishedYet,
                subtitle = strings.estimateNotOfficialBadge,
                accentColor = AuroraViolet
            )
        } else {
            estimate.items.forEach { item ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isArabic) item.subjectLabelAr else item.subjectLabelFr,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val coeffDisplay = item.subjectCoefficient?.toString() ?: strings.missingDash
                            Text(
                                text = "${strings.coefficientShort}: $coeffDisplay",
                                style = TabularGradeTextStyle.copy(fontSize = 12.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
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

        if (uiState.academicDebts.isEmpty()) {
            AuroraStateIllustration(
                title = strings.noDebtsRecorded,
                subtitle = "/infos/dettes/{uuid}",
                accentColor = GradeEmerald
            )
        } else {
            uiState.academicDebts.forEach { yearDebt ->
                Text(
                    text = yearDebt.annee,
                    style = MaterialTheme.typography.titleLarge,
                    color = AuroraCyan
                )
                yearDebt.dette.forEach { course ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isArabic) course.mcAr else course.mcFr,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isArabic) "${course.nar} • ${course.par}" else "${course.nfr} • ${course.pfr}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            VerbatimGradeBadge(number = course.md ?: course.m)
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

        if (discharge == null) {
            AuroraStateIllustration(
                title = strings.notPublishedYet,
                subtitle = "https://quittance.mesrs.dz/api/{uuid}/qitus",
                accentColor = AuroraCyan
            )
        } else {
            val rows = listOf(
                strings.deptStatus to discharge.sitDep,
                strings.facLibraryStatus to discharge.sitBf,
                strings.centralLibraryStatus to discharge.sitBc,
                strings.residenceStatus to discharge.sitRu,
                strings.scholarshipStatus to discharge.sitBrs
            )
            rows.forEach { (label, cleared) ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val color = if (cleared) GradeEmerald else GradeAmber
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(color.copy(alpha = 0.16f))
                                .border(1.dp, color.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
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

@Composable
fun ServerContractAuditSubScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val verifiedEndpoints = listOf(
        "POST https://progres.mesrs.dz/api/authentication/v1/",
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
        "GET  https://quittance.mesrs.dz/api/{uuid}/qitus"
    )

    val unverifiedItems = listOf(
        "transcriptPdfDownload -> undefined (Throws NotConfiguredError: PDF file download endpoint is not present in attached github.com/AliAkrem/progres source; only JSON bilans are verified)",
        "examScheduleTimetable -> undefined (Throws NotConfiguredError: Dedicated exam date/room schedule endpoint is not present in attached source; only weekly timetable /seanceEmploi and exam results /noteExamens are verified)"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("server_contract_audit_screen"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SubScreenTopBar(
            title = "PROGRES Server Contract & Audit",
            onBack = onBack
        )

        GlassCard(glowColor = GradeAmber, modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Unverified in Attached Source (Throws NotConfiguredError)",
                    style = MaterialTheme.typography.titleMedium,
                    color = GradeAmber
                )
                unverifiedItems.forEach { item ->
                    Text(
                        text = "• $item",
                        style = TabularGradeTextStyle.copy(fontSize = 12.sp),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        GlassCard(glowColor = AuroraCyan, modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Verified Endpoints (github.com/AliAkrem/progres)",
                    style = MaterialTheme.typography.titleMedium,
                    color = AuroraCyan
                )
                verifiedEndpoints.forEach { ep ->
                    Text(
                        text = ep,
                        style = TabularGradeTextStyle.copy(fontSize = 12.sp),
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
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = AuroraCyan
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
