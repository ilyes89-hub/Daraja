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
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Restaurant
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.api.Enrollment
import com.example.i18n.AppLanguage
import com.example.i18n.BidiText
import com.example.ui.components.AuroraStateIllustration
import com.example.ui.components.DarajaLoadingSkeleton
import com.example.ui.components.DarajaScreenHeader
import com.example.ui.components.DarajaTab
import com.example.ui.components.GlassCard
import com.example.ui.components.VerbatimCircularAverageRing
import com.example.ui.components.VerbatimGradeBadge
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.AuroraViolet
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDarajaStrings
import com.example.ui.theme.TabularGradeTextStyle
import com.example.viewmodel.DarajaSubScreen
import com.example.viewmodel.DarajaUiState

/**
 * Clean Home Screen:
 * Strictly contains:
 * 1. Screen Header (with discreet "Last synced" & "Stale – offline" badge)
 * 2. Identity Card
 * 3. Current Semester Average
 * 4. Latest Grades
 * 5. Next Exam
 * Nothing else.
 */
@Composable
fun HomeScreen(
    uiState: DarajaUiState,
    onSelectEnrollment: (Enrollment) -> Unit,
    onRefresh: () -> Unit,
    onOpenSubScreen: (DarajaSubScreen) -> Unit = {},
    onNavigateTab: (DarajaTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalDarajaStrings.current
    val isArabic = LocalAppLanguage.current == AppLanguage.ARABIC

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        DarajaScreenHeader(
            title = strings.tabHome,
            lastSyncedIso = uiState.lastSyncedIso,
            isStaleOffline = uiState.isStaleOffline,
            onRefresh = onRefresh
        )

        // Academic Year Selector (when multiple years exist)
        if (uiState.enrollments.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                uiState.enrollments.forEach { enrollment ->
                    val isSelected = uiState.selectedEnrollment?.id == enrollment.id
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (isSelected) AuroraViolet.copy(alpha = 0.24f)
                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
                            )
                            .border(
                                1.dp,
                                if (isSelected) AuroraCyan else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                                RoundedCornerShape(16.dp)
                            )
                            .clickable { onSelectEnrollment(enrollment) }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("enrollment_chip_${enrollment.anneeAcademiqueCode}")
                    ) {
                        Text(
                            text = BidiText.ltr(enrollment.anneeAcademiqueCode),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isSelected) AuroraCyan else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // 1. Identity Card
        GlassCard(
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
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(AuroraViolet.copy(alpha = 0.18f))
                            .border(1.dp, AuroraCyan.copy(alpha = 0.6f), CircleShape)
                    ) {
                        if (decodedAvatar != null) {
                            Image(
                                bitmap = decodedAvatar.asImageBitmap(),
                                contentDescription = strings.studentIdentityCard,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(56.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Person,
                                contentDescription = strings.studentIdentityCard,
                                tint = AuroraCyan,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        val displayName = when {
                            basic != null -> if (isArabic) {
                                "${basic.prenomArabe} ${basic.nomArabe}"
                            } else {
                                "${basic.prenomLatin} ${basic.nomLatin}"
                            }
                            detailed != null -> if (isArabic) {
                                "${detailed.individuPrenomArabe} ${detailed.individuNomArabe}"
                            } else {
                                "${detailed.individuPrenomLatin} ${detailed.individuNomLatin}"
                            }
                            else -> strings.missingDash
                        }
                        Text(
                            text = BidiText.auto(displayName),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        val cycleLevel = when {
                            detailed != null -> {
                                val cyc = if (isArabic) detailed.refLibelleCycleAr else detailed.refLibelleCycle
                                val lvl = if (isArabic) detailed.niveauLibelleLongAr else detailed.niveauLibelleLongLt
                                "${BidiText.auto(cyc)} • ${BidiText.auto(lvl)}"
                            }
                            selectedEnroll != null -> {
                                val cyc = if (isArabic) {
                                    selectedEnroll.refLibelleCycleAr ?: selectedEnroll.refLibelleCycle
                                } else {
                                    selectedEnroll.refLibelleCycle ?: selectedEnroll.refLibelleCycleAr
                                }
                                val lvl = if (isArabic) {
                                    selectedEnroll.niveauLibelleLongAr ?: selectedEnroll.niveauLibelleLongLt
                                } else {
                                    selectedEnroll.niveauLibelleLongLt ?: selectedEnroll.niveauLibelleLongAr
                                }
                                "${BidiText.auto(cyc ?: strings.missingDash)} • ${BidiText.auto(lvl ?: strings.missingDash)}"
                            }
                            else -> strings.missingDash
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = cycleLevel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                val regNum = detailed?.numeroInscription
                    ?: selectedEnroll?.numeroInscription
                    ?: strings.missingDash
                IdentityFieldRow(
                    label = strings.registrationNumShort,
                    value = BidiText.ltr(regNum)
                )

                val yearCode = selectedEnroll?.anneeAcademiqueCode ?: strings.missingDash
                IdentityFieldRow(
                    label = strings.academicYearLabel,
                    value = BidiText.ltr(yearCode)
                )

                val firstGroup = uiState.groups.firstOrNull()
                if (firstGroup != null) {
                    IdentityFieldRow(
                        label = strings.currentGroupsAndSections,
                        value = "${BidiText.auto(firstGroup.nomSection)} • ${BidiText.auto(firstGroup.nomGroupePedagogique)}"
                    )
                }
            }
        }

        // Quick Actions: Digital Card, ONOU Meals, MyBus Transport
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HomeQuickActionCard(
                icon = Icons.Outlined.Badge,
                label = strings.digitalCardTitle,
                accentColor = AuroraCyan,
                testTag = "home_quick_student_card",
                onClick = { onOpenSubScreen(DarajaSubScreen.STUDENT_CARD) },
                modifier = Modifier.weight(1f)
            )
            HomeQuickActionCard(
                icon = Icons.Outlined.Restaurant,
                label = strings.mealsTitle,
                accentColor = AuroraViolet,
                testTag = "home_quick_meals",
                onClick = { onOpenSubScreen(DarajaSubScreen.MEALS) },
                modifier = Modifier.weight(1f)
            )
            HomeQuickActionCard(
                icon = Icons.Outlined.DirectionsBus,
                label = strings.transportTitle,
                accentColor = AuroraCyan,
                testTag = "home_quick_transport",
                onClick = { onOpenSubScreen(DarajaSubScreen.TRANSPORT) },
                modifier = Modifier.weight(1f)
            )
        }

        // 2. Current Semester Average Card
        val currentTranscript = uiState.transcripts.lastOrNull()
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
                        text = strings.semesterAverageLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val semTitle = if (currentTranscript != null) {
                        if (isArabic) currentTranscript.periodeLibelleAr else currentTranscript.periodeLibelleFr
                    } else {
                        strings.notPublishedYet
                    }
                    Text(
                        text = BidiText.auto(semTitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (currentTranscript?.creditAcquis != null) {
                        Text(
                            text = "${strings.creditsAcquiredLabel}: ${BidiText.ltr(currentTranscript.creditAcquis.rawText)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = AuroraCyan
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                VerbatimCircularAverageRing(
                    average = currentTranscript?.moyenneSemestre ?: currentTranscript?.moyenne,
                    label = "",
                    size = 84.dp
                )
            }
        }

        // 3. Latest Grades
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
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onNavigateTab(DarajaTab.GRADES) }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }

        val publishedExams = remember(uiState.examResults) {
            uiState.examResults.filter { it.noteExamen != null }
        }
        val latestList = if (publishedExams.isNotEmpty()) publishedExams.take(4) else uiState.examResults.take(4)

        if (uiState.isLoading && latestList.isEmpty()) {
            DarajaLoadingSkeleton(cardCount = 2)
        } else if (latestList.isEmpty()) {
            AuroraStateIllustration(
                title = strings.noGradesPublishedYet
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                latestList.forEach { exam ->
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
                                val moduleName = if (isArabic) exam.mcLibelleAr else exam.mcLibelleFr
                                Text(
                                    text = BidiText.auto(moduleName),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val coeffStr = exam.rattachementMcCoefficient?.rawText ?: strings.missingDash
                                Text(
                                    text = "${strings.coefficientShort}: ${BidiText.ltr(coeffStr)}",
                                    style = MaterialTheme.typography.labelSmall,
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

        // 4. Next Exam
        Text(
            text = strings.nextExamSectionTitle,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        val nextSession = remember(uiState.weeklySessions) {
            uiState.weeklySessions
                .sortedWith(compareBy({ it.jourId }, { it.plageHoraireHeureDebut }))
                .firstOrNull()
        }

        if (nextSession != null) {
            GlassCard(
                onClick = { onNavigateTab(DarajaTab.EXAMS) },
                modifier = Modifier.fillMaxWidth()
            ) {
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
                        Icon(
                            imageVector = Icons.Outlined.CalendarToday,
                            contentDescription = null,
                            tint = AuroraCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            val subject = if (isArabic) nextSession.matiereAr else nextSession.matiere
                            Text(
                                text = BidiText.auto(subject),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Medium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            val dayName = if (isArabic) nextSession.jourLibelleAr else nextSession.jourLibelleFr
                            val timeSlot = BidiText.ltr("${nextSession.plageHoraireHeureDebut} – ${nextSession.plageHoraireHeureFin}")
                            Text(
                                text = "${BidiText.auto(dayName)} • $timeSlot",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (!nextSession.refLieuDesignation.isNullOrBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = BidiText.auto(nextSession.refLieuDesignation),
                            style = MaterialTheme.typography.labelLarge,
                            color = AuroraCyan
                        )
                    }
                }
            }
        } else {
            AuroraStateIllustration(
                title = strings.noUpcomingExams
            )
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
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = TabularGradeTextStyle,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HomeQuickActionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accentColor: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        glowColor = accentColor,
        onClick = onClick,
        modifier = modifier.testTag(testTag)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor.copy(alpha = 0.16f))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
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
