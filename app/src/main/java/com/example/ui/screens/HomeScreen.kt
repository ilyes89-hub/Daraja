package com.example.ui.screens

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AssignmentLate
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.api.Enrollment
import com.example.i18n.AppLanguage
import com.example.ui.components.AuroraStateIllustration
import com.example.ui.components.DarajaTab
import com.example.ui.components.GlassCard
import com.example.ui.components.OfficialSourceHeader
import com.example.ui.components.PostLoginSyncPipelineCard
import com.example.ui.components.VerbatimGradeBadge
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.AuroraMagenta
import com.example.ui.theme.AuroraViolet
import com.example.ui.theme.GradeAmber
import com.example.ui.theme.GradeEmerald
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDarajaStrings
import com.example.ui.theme.TabularGradeTextStyle
import com.example.viewmodel.DarajaSubScreen
import com.example.viewmodel.DarajaUiState

@Composable
fun HomeScreen(
    uiState: DarajaUiState,
    onSelectEnrollment: (Enrollment) -> Unit,
    onRefresh: () -> Unit,
    onOpenSubScreen: (DarajaSubScreen) -> Unit,
    onNavigateTab: (DarajaTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalDarajaStrings.current
    val isArabic = LocalAppLanguage.current == AppLanguage.ARABIC

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Mandatory Official Source & Sync Header
        OfficialSourceHeader(
            lastSyncedIso = uiState.lastSyncedIso,
            isStaleOffline = uiState.isStaleOffline,
            onRefresh = onRefresh
        )

        // 1b. Post-Login Loading & Diagnostic Pipeline Status Card (never leaves the user with a blank screen)
        if (uiState.isLoading || uiState.syncStepDiagnostics.isNotEmpty() || uiState.stepFailureMessages.isNotEmpty()) {
            PostLoginSyncPipelineCard(
                isLoading = uiState.isLoading,
                currentLoadingStep = uiState.currentLoadingStep,
                diagnostics = uiState.syncStepDiagnostics,
                onRetry = onRefresh
            )
        }

        // 2. Academic Year Selector (/infos/bac/$uuid/dias)
        if (uiState.enrollments.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = strings.academicYearLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    uiState.enrollments.forEach { enrollment ->
                        val isSelected = uiState.selectedEnrollment?.id == enrollment.id
                        val levelText = if (isArabic) {
                            enrollment.niveauLibelleLongAr ?: enrollment.niveauLibelleLongLt ?: ""
                        } else {
                            enrollment.niveauLibelleLongLt ?: enrollment.niveauLibelleLongAr ?: ""
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (isSelected) AuroraViolet.copy(alpha = 0.28f)
                                    else Color.White.copy(alpha = 0.06f)
                                )
                                .border(
                                    1.dp,
                                    if (isSelected) AuroraCyan else Color.White.copy(alpha = 0.12f),
                                    RoundedCornerShape(16.dp)
                                )
                                .clickable { onSelectEnrollment(enrollment) }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                .testTag("enrollment_chip_${enrollment.anneeAcademiqueCode}")
                        ) {
                            Column {
                                Text(
                                    text = enrollment.anneeAcademiqueCode,
                                    style = TabularGradeTextStyle,
                                    color = if (isSelected) AuroraCyan else MaterialTheme.colorScheme.onSurface
                                )
                                if (levelText.isNotBlank()) {
                                    Text(
                                        text = levelText,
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

        // 3. Student Identity Card
        GlassCard(
            glowColor = AuroraViolet,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("student_identity_card")
        ) {
            val basic = uiState.basicInfo
            val detailed = uiState.detailedInfo
            val selectedEnroll = uiState.selectedEnrollment

            val decodedAvatar = remember(uiState.profileImageBase64) {
                decodeBase64BitmapOrNull(uiState.profileImageBase64)
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(AuroraViolet.copy(alpha = 0.22f))
                            .border(1.5.dp, AuroraCyan, CircleShape)
                    ) {
                        if (decodedAvatar != null) {
                            Image(
                                bitmap = decodedAvatar.asImageBitmap(),
                                contentDescription = strings.studentIdentityCard,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(64.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = strings.studentIdentityCard,
                                tint = AuroraCyan,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.studentIdentityCard,
                            style = MaterialTheme.typography.labelSmall,
                            color = AuroraCyan
                        )
                        val fullNameAr = if (basic != null) {
                            "${basic.prenomArabe} ${basic.nomArabe}"
                        } else if (detailed != null) {
                            "${detailed.individuPrenomArabe} ${detailed.individuNomArabe}"
                        } else {
                            strings.missingDash
                        }
                        val fullNameLat = if (basic != null) {
                            "${basic.prenomLatin} ${basic.nomLatin}"
                        } else if (detailed != null) {
                            "${detailed.individuPrenomLatin} ${detailed.individuNomLatin}"
                        } else {
                            strings.missingDash
                        }
                        Text(
                            text = if (isArabic) fullNameAr else fullNameLat,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isArabic) fullNameLat else fullNameAr,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Verbatim Student Identity Fields
                val regNum = detailed?.numeroInscription
                    ?: selectedEnroll?.numeroInscription
                    ?: strings.missingDash
                val nssVal = basic?.nss ?: strings.missingDash
                val birthInfo = if (basic != null) {
                    val place = if (isArabic) basic.lieuNaissanceArabe else basic.lieuNaissance
                    "${basic.dateNaissance} • $place"
                } else {
                    strings.missingDash
                }
                val cycleLevel = if (detailed != null) {
                    val cyc = if (isArabic) detailed.refLibelleCycleAr else detailed.refLibelleCycle
                    val lvl = if (isArabic) detailed.niveauLibelleLongAr else detailed.niveauLibelleLongLt
                    "$cyc — $lvl"
                } else if (selectedEnroll != null) {
                    val cyc = if (isArabic) selectedEnroll.refLibelleCycleAr else selectedEnroll.refLibelleCycle
                    val lvl = if (isArabic) selectedEnroll.niveauLibelleLongAr else selectedEnroll.niveauLibelleLongLt
                    "${cyc ?: strings.missingDash} — ${lvl ?: strings.missingDash}"
                } else {
                    strings.missingDash
                }

                IdentityFieldRow(label = strings.registrationNumShort, value = regNum)
                IdentityFieldRow(label = strings.nssLabel, value = nssVal)
                IdentityFieldRow(label = strings.dateAndPlaceOfBirth, value = birthInfo)
                IdentityFieldRow(label = strings.cycleAndLevel, value = cycleLevel)

                if (detailed?.transportPaye != null) {
                    val paid = detailed.transportPaye
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                (if (paid) GradeEmerald else GradeAmber).copy(alpha = 0.14f)
                            )
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DirectionsBus,
                            contentDescription = null,
                            tint = if (paid) GradeEmerald else GradeAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (paid) strings.transportPaid else strings.transportUnpaid,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (paid) GradeEmerald else GradeAmber,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // 4. Current Semester Groups & Sections (/infos/dia/$cardId/groups)
        if (uiState.groups.isNotEmpty()) {
            GlassCard(glowColor = AuroraCyan) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Groups,
                            contentDescription = null,
                            tint = AuroraCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.currentGroupsAndSections,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    uiState.groups.forEach { grp ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.04f))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = grp.periodeLibelleLongLt,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${strings.sectionLabel}: ${grp.nomSection} • ${strings.groupLabel}: ${grp.nomGroupePedagogique}",
                                style = MaterialTheme.typography.labelLarge,
                                color = AuroraCyan
                            )
                        }
                    }
                }
            }
        }

        // 5. Quick Academic Services (Estimate, Debts, Discharge)
        Text(
            text = strings.quickTools,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickToolButton(
                title = strings.estimatedAverageTool,
                icon = Icons.Default.Calculate,
                accent = AuroraViolet,
                onClick = { onOpenSubScreen(DarajaSubScreen.ESTIMATED_AVERAGE) },
                testTag = "quick_tool_estimate",
                modifier = Modifier.weight(1f)
            )
            QuickToolButton(
                title = strings.academicDebtsTool,
                icon = Icons.Default.AssignmentLate,
                accent = AuroraMagenta,
                onClick = { onOpenSubScreen(DarajaSubScreen.ACADEMIC_DEBTS) },
                testTag = "quick_tool_debts",
                modifier = Modifier.weight(1f)
            )
            QuickToolButton(
                title = strings.academicDischargeTool,
                icon = Icons.Default.Verified,
                accent = AuroraCyan,
                onClick = { onOpenSubScreen(DarajaSubScreen.ACADEMIC_DISCHARGE) },
                testTag = "quick_tool_discharge",
                modifier = Modifier.weight(1f)
            )
        }

        // 6. Latest Published Grades Preview
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.latestPublishedGrades,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = strings.viewAllGrades,
                style = MaterialTheme.typography.labelLarge,
                color = AuroraCyan,
                modifier = Modifier
                    .clickable { onNavigateTab(DarajaTab.GRADES) }
                    .padding(4.dp)
            )
        }

        if (uiState.examResults.isEmpty() && uiState.continuousAssessments.isEmpty()) {
            AuroraStateIllustration(
                title = strings.noGradesPublishedYet,
                subtitle = "${strings.notPublishedYet} • ${strings.officialSource}",
                accentColor = AuroraCyan
            )
        } else {
            uiState.examResults.take(5).forEach { exam ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isArabic) exam.mcLibelleAr else exam.mcLibelleFr,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val coeffStr = exam.rattachementMcCoefficient?.rawText ?: strings.missingDash
                            Text(
                                text = "${exam.planningSessionIntitule} • ${strings.coefficientShort}: $coeffStr",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        VerbatimGradeBadge(number = exam.noteExamen)
                    }
                }
            }
        }
    }
}

@Composable
private fun IdentityFieldRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = TabularGradeTextStyle,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun QuickToolButton(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    GlassCard(
        glowColor = accent,
        onClick = onClick,
        modifier = modifier.testTag(testTag)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(26.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2
            )
        }
    }
}

private fun decodeBase64BitmapOrNull(base64Str: String?): android.graphics.Bitmap? {
    if (base64Str.isNullOrBlank()) return null
    return try {
        val clean = base64Str.substringAfter("base64,", base64Str)
        val bytes = Base64.decode(clean, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    } catch (_: Exception) {
        null
    }
}
