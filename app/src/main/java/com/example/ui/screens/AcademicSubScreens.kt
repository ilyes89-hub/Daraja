package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.api.EstimatedAverageCalculator
import com.example.api.VerbatimNumber
import com.example.i18n.AppLanguage
import com.example.i18n.BidiText
import com.example.ui.components.AuroraStateIllustration
import com.example.ui.components.DarajaLoadingSkeleton
import com.example.ui.components.GlassCard
import com.example.ui.components.OfficialSourceHeader
import com.example.ui.components.VerbatimCircularAverageRing
import com.example.ui.components.VerbatimGradeBadge
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDarajaPalette
import com.example.ui.theme.LocalDarajaStrings
import com.example.ui.theme.TabularGradeTextStyle
import com.example.viewmodel.DarajaUiState
import java.util.Locale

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
