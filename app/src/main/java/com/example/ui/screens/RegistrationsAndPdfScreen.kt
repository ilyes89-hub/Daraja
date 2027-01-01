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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.api.Enrollment
import com.example.R
import com.example.i18n.AppLanguage
import com.example.i18n.BidiText
import com.example.pdf.ExportedPdfResult
import com.example.pdf.TranscriptPdfExporter
import com.example.ui.components.GlassCard
import com.example.ui.components.Daraja3DPngIcon
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDarajaPalette
import com.example.ui.theme.LocalDarajaStrings
import com.example.ui.theme.TabularGradeTextStyle
import com.example.viewmodel.DarajaUiState
import com.example.viewmodel.HistoricalYearSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * My Registrations (`تسجيلاتي`) screen:
 * - Lists every official academic registration year from PROGRES/WebEtu (`/infos/bac/{uuid}/dias`)
 * - Tapping any year opens its full detail view with semesters, modules, coefficients, credits,
 *   TD/TP, Exam, module average, semester/annual averages, and official debts/retakes.
 * - Includes built-in Android `PdfDocument` A4 RTL transcript export (`تصدير كشف النقاط PDF`)
 *   with instant Open / Share via FileProvider.
 */
@Composable
fun RegistrationsScreen(
    uiState: DarajaUiState,
    onLoadHistoricalPreview: suspend (Enrollment) -> HistoricalYearSnapshot = { HistoricalYearSnapshot(it) },
    onRefresh: () -> Unit,
    onOpenCertificate: () -> Unit = {},
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalDarajaPalette.current
    val strings = LocalDarajaStrings.current
    val lang = LocalAppLanguage.current
    val isArabic = lang == AppLanguage.ARABIC
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var viewingEnrollment by remember { mutableStateOf<Enrollment?>(null) }
    var historicalSnapshot by remember { mutableStateOf<HistoricalYearSnapshot?>(null) }
    var isLoadingHistorical by remember { mutableStateOf(false) }
    var isExportingPdf by remember { mutableStateOf(false) }
    var exportedPdf by remember { mutableStateOf<ExportedPdfResult?>(null) }
    var exportError by remember { mutableStateOf<String?>(null) }

    val currentEnrollmentId = uiState.selectedEnrollment?.id
    LaunchedEffect(viewingEnrollment?.id, currentEnrollmentId) {
        val target = viewingEnrollment
        if (target == null || target.id == currentEnrollmentId) {
            historicalSnapshot = null
            isLoadingHistorical = false
        } else {
            isLoadingHistorical = true
            historicalSnapshot = null
            val loaded = onLoadHistoricalPreview(target)
            if (viewingEnrollment?.id == target.id) {
                historicalSnapshot = loaded
                isLoadingHistorical = false
            }
        }
    }

    BackHandler {
        if (viewingEnrollment != null) {
            viewingEnrollment = null
            exportedPdf = null
            exportError = null
        } else {
            onBack()
        }
    }

    val enrollments = uiState.enrollments
    val title = when (lang) {
        AppLanguage.ARABIC -> if (viewingEnrollment == null) "تسجيلاتي" else "تفاصيل السنة الجامعية"
        AppLanguage.FRENCH -> if (viewingEnrollment == null) "Mes inscriptions" else "Détails de l'année"
        AppLanguage.ENGLISH -> if (viewingEnrollment == null) "My Registrations" else "Year Details"
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IconButton(
                onClick = {
                    if (viewingEnrollment != null) {
                        viewingEnrollment = null
                        exportedPdf = null
                        exportError = null
                    } else {
                        onBack()
                    }
                },
                modifier = Modifier.testTag("registrations_back_button")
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
                        contentDescription = strings.backButtonLabel,
                        tint = palette.ink,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = palette.ink
                )
                Text(
                    text = viewingEnrollment?.anneeAcademiqueCode ?: when (lang) {
                        AppLanguage.ARABIC -> "جميع سنوات التسجيل الرسمية وكشوف النقاط PDF"
                        AppLanguage.FRENCH -> "Toutes vos inscriptions officielles & export PDF"
                        AppLanguage.ENGLISH -> "All official enrollment years & PDF transcript"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onRefresh) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = strings.refreshData,
                    tint = palette.green
                )
            }
        }

        val activeDetail = viewingEnrollment
        if (activeDetail == null) {
            // Quick entry card for School / Enrollment Certificate PDF
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(palette.surface.copy(alpha = 1f))
                    .border(BorderStroke(1.2.dp, palette.green.copy(alpha = 0.3f)), RoundedCornerShape(20.dp))
                    .clickable(onClick = onOpenCertificate)
                    .padding(horizontal = 14.dp, vertical = 14.dp)
                    .testTag("registrations_open_certificate_card"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Daraja3DPngIcon(
                    resId = R.drawable.ic_3d_pdf_export,
                    size = 44.dp
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "شهادة التسجيل / شهادة مدرسية PDF"
                            AppLanguage.FRENCH -> "Certificat de scolarité PDF"
                            AppLanguage.ENGLISH -> "Enrollment Certificate PDF"
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.ink
                    )
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "اختر السنة الجامعية وحمّل شهادتك بصيغة A4"
                            AppLanguage.FRENCH -> "Choisir l'année & exporter en A4"
                            AppLanguage.ENGLISH -> "Pick year & export A4 certificate"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.muted
                    )
                }
            }

            // Year List
            if (enrollments.isEmpty()) {
                GlassCard(cornerRadius = 22.dp, contentPadding = 20.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.HistoryEdu,
                            contentDescription = null,
                            tint = palette.muted,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "لا توجد تسجيلات جامعية محملة حالياً"
                                AppLanguage.FRENCH -> "Aucune inscription chargée"
                                AppLanguage.ENGLISH -> "No enrollment years loaded yet"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.muted
                        )
                    }
                }
            } else {
                enrollments.forEachIndexed { idx, enrollment ->
                    val isCurrent = uiState.currentAcademicYear?.let {
                        enrollment.anneeAcademiqueId == it.id || enrollment.anneeAcademiqueCode == it.code
                    } ?: (idx == 0)
                    val level = if (isArabic) {
                        enrollment.niveauLibelleLongAr ?: enrollment.niveauLibelleLongLt ?: "—"
                    } else {
                        enrollment.niveauLibelleLongLt ?: enrollment.niveauLibelleLongAr ?: "—"
                    }
                    val spec = if (isArabic) {
                        enrollment.ofLlSpecialiteArabe?.takeIf { it.isNotBlank() }
                            ?: enrollment.ofLlFiliereArabe?.takeIf { it.isNotBlank() }
                            ?: enrollment.ofLlDomaineArabe?.takeIf { it.isNotBlank() }
                            ?: enrollment.ofLlSpecialite ?: enrollment.ofLlFiliere ?: "—"
                    } else {
                        enrollment.ofLlSpecialite?.takeIf { it.isNotBlank() }
                            ?: enrollment.ofLlFiliere?.takeIf { it.isNotBlank() }
                            ?: enrollment.ofLlDomaine ?: "—"
                    }
                    val univ = if (isArabic) {
                        enrollment.llEtablissementArabe ?: enrollment.llEtablissementLatin ?: "—"
                    } else {
                        enrollment.llEtablissementLatin ?: enrollment.llEtablissementArabe ?: "—"
                    }
                    val statusLabel = if (isCurrent) {
                        if (isArabic) "السنة الحالية" else if (lang == AppLanguage.FRENCH) "En cours" else "Active"
                    } else {
                        if (isArabic) "مسجلة" else if (lang == AppLanguage.FRENCH) "Inscrite" else "Completed"
                    }
                    val statusFg = if (isCurrent) palette.validatedFg else palette.muted
                    val statusBg = if (isCurrent) palette.validatedBg else palette.surface2

                    GlassCard(
                        cornerRadius = 22.dp,
                        contentPadding = 16.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewingEnrollment = enrollment
                                exportedPdf = null
                                exportError = null
                            }
                            .testTag("registration_year_card_${enrollment.anneeAcademiqueCode}")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = BidiText.ltr(enrollment.anneeAcademiqueCode),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = palette.green
                                )
                                Surface(
                                    color = statusBg,
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = statusLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = statusFg,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Text(
                                text = BidiText.auto(level),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.ink
                            )
                            Text(
                                text = BidiText.auto(spec),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.muted,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = BidiText.auto(univ),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        } else {
            // Year Detail View + Official PDF Transcript Export (isolated for historical years)
            val isHistoricalYear = activeDetail.id != uiState.selectedEnrollment?.id
            val snap = if (isHistoricalYear) historicalSnapshot?.takeIf { it.enrollment.id == activeDetail.id } else null
            val displayedLoading = if (isHistoricalYear) isLoadingHistorical else uiState.isLoading
            val displayedDetailed = if (isHistoricalYear) snap?.detailedInfo else uiState.detailedInfo
            val displayedTranscripts = if (isHistoricalYear) snap?.transcripts.orEmpty() else uiState.transcripts
            val displayedAnnual = if (isHistoricalYear) snap?.annualSummary else uiState.annualSummary
            val displayedExams = if (isHistoricalYear) snap?.examResults.orEmpty() else uiState.examResults
            val displayedCcs = if (isHistoricalYear) snap?.continuousAssessments.orEmpty() else uiState.continuousAssessments

            if (isHistoricalYear) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.amberBg,
                    border = BorderStroke(1.dp, palette.amberFg.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.HistoryEdu,
                            contentDescription = null,
                            tint = palette.amberFg,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "عرض أرشيف: ${BidiText.ltr(activeDetail.anneeAcademiqueCode)} — لا يؤثر على تسجيلك الحالي"
                                AppLanguage.FRENCH -> "Archive : ${BidiText.ltr(activeDetail.anneeAcademiqueCode)} — n'affecte pas votre inscription actuelle"
                                AppLanguage.ENGLISH -> "Viewing archive: ${BidiText.ltr(activeDetail.anneeAcademiqueCode)} — does not affect your current enrollment"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.amberFg
                        )
                    }
                }
            }

            val basic = uiState.basicInfo
            val detailed = displayedDetailed
            val studentNameAr = listOfNotNull(basic?.prenomArabe, basic?.nomArabe).joinToString(" ").trim()
                .ifBlank { listOfNotNull(detailed?.individuPrenomArabe, detailed?.individuNomArabe).joinToString(" ").trim() }
            val studentNameFr = listOfNotNull(basic?.prenomLatin, basic?.nomLatin).joinToString(" ").trim()
                .ifBlank { listOfNotNull(detailed?.individuPrenomLatin, detailed?.individuNomLatin).joinToString(" ").trim() }
            val regNum = activeDetail.numeroInscription ?: detailed?.numeroInscription.orEmpty()
            val debtsForYear = uiState.academicDebts.firstOrNull {
                it.idAnneeAcademique == activeDetail.anneeAcademiqueId ||
                    it.annee == activeDetail.anneeAcademiqueCode
            }

            // Export PDF Primary CTA
            Button(
                onClick = {
                    if (isExportingPdf) return@Button
                    isExportingPdf = true
                    exportError = null
                    scope.launch {
                        val result = withContext(Dispatchers.IO) {
                            runCatching {
                                TranscriptPdfExporter.export(
                                    context = context,
                                    enrollment = activeDetail,
                                    studentNameAr = studentNameAr,
                                    studentNameFr = studentNameFr,
                                    registrationNumber = regNum,
                                    transcripts = displayedTranscripts,
                                    annualSummary = displayedAnnual,
                                    examResults = displayedExams,
                                    continuousAssessments = displayedCcs,
                                    debtsForYear = debtsForYear,
                                    institutionLogoBase64 = uiState.institutionLogoBase64
                                )
                            }
                        }
                        isExportingPdf = false
                        result.onSuccess { exportedPdf = it }
                            .onFailure { exportError = it.localizedMessage ?: "PDF export failed" }
                    }
                },
                enabled = !isExportingPdf && !displayedLoading,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.green,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("export_transcript_pdf_button")
            ) {
                if (isExportingPdf) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                } else {
                    Icon(
                        imageVector = Icons.Rounded.PictureAsPdf,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "تصدير كشف النقاط PDF"
                        AppLanguage.FRENCH -> "Exporter le relevé PDF"
                        AppLanguage.ENGLISH -> "Export Transcript PDF"
                    },
                    fontWeight = FontWeight.Bold
                )
            }

            if (exportedPdf != null) {
                val pdf = exportedPdf!!
                GlassCard(cornerRadius = 18.dp, contentPadding = 14.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = if (isArabic) "تم حفظ كشف النقاط بنجاح" else "PDF exported successfully",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.validatedFg
                        )
                        Text(
                            text = BidiText.ltr(pdf.displayPath),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.muted
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { TranscriptPdfExporter.openPdfIntent(context, pdf.shareUri) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = palette.green, contentColor = Color.White),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isArabic) "فتح" else "Open", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { TranscriptPdfExporter.sharePdfIntent(context, pdf.shareUri, pdf.fileName) },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, palette.green.copy(alpha = 0.4f)),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, tint = palette.green, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isArabic) "مشاركة" else "Share", color = palette.green, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            if (exportError != null) {
                Surface(
                    color = palette.dangerSoft,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = exportError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.danger,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Annual Summary Card
            val annual = displayedAnnual
            if (annual != null) {
                GlassCard(cornerRadius = 20.dp, contentPadding = 16.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (isArabic) "المعدل السنوي" else "Annual Average",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.muted
                            )
                            Text(
                                text = annual.moyenne?.rawText ?: "—",
                                style = TabularGradeTextStyle.copy(fontWeight = FontWeight.ExtraBold),
                                color = palette.green
                            )
                            val decision = annual.typeDecisionLibelleAr?.takeIf { it.isNotBlank() }
                                ?: annual.typeDecisionLibelleFr?.takeIf { it.isNotBlank() }
                            if (!decision.isNullOrBlank()) {
                                Text(
                                    text = BidiText.auto(decision),
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.ink
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = if (isArabic) "الرصيد المكتسب" else "Credits",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.muted
                            )
                            Text(
                                text = annual.creditAcquis?.rawText ?: "—",
                                style = TabularGradeTextStyle.copy(fontWeight = FontWeight.Bold),
                                color = palette.ink
                            )
                        }
                    }
                }
            }

            // Semesters & Modules
            if (displayedLoading) {
                Box(modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = palette.green)
                }
            } else if (displayedTranscripts.isEmpty()) {
                GlassCard(cornerRadius = 18.dp, contentPadding = 16.dp, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (isArabic) "لا توجد كشوف نقاط منشورة رسمياً لهذه السنة بعد." else "No official transcripts published for this year yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.muted
                    )
                }
            } else {
                displayedTranscripts.forEach { sem ->
                    GlassCard(cornerRadius = 22.dp, contentPadding = 14.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isArabic) sem.periodeLibelleAr else sem.periodeLibelleFr,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.green,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${sem.moyenneSemestre?.rawText ?: sem.moyenne?.rawText ?: "—"} / 20",
                                    style = TabularGradeTextStyle.copy(fontWeight = FontWeight.Bold),
                                    color = palette.ink
                                )
                            }

                            sem.bilanUes.forEach { ue ->
                                HorizontalDivider(thickness = 1.dp, color = palette.border)
                                Text(
                                    text = "${if (isArabic) ue.ueLibelleAr else ue.ueLibelleFr}  (${ue.moyenne?.rawText ?: "—"} • ${ue.creditAcquis?.rawText ?: "—"}/${ue.credit?.rawText ?: "—"})",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.muted
                                )
                                ue.bilanMcs.forEach { mc ->
                                    val exam = displayedExams.firstOrNull {
                                        it.mcLibelleAr.equals(mc.mcLibelleAr, true) || it.mcLibelleFr.equals(mc.mcLibelleFr, true)
                                    }
                                    val cc = displayedCcs.firstOrNull {
                                        it.rattachementMcMcLibelleAr.equals(mc.mcLibelleAr, true) || it.rattachementMcMcLibelleFr.equals(mc.mcLibelleFr, true)
                                    }
                                    val avgNum = mc.moyenneGenerale?.numericValue
                                    val isPassed = avgNum != null && avgNum >= 10.0
                                    val statusBg = if (avgNum == null) palette.unknownBg else if (isPassed) palette.validatedBg else palette.pendingBg
                                    val statusFg = if (avgNum == null) palette.unknownFg else if (isPassed) palette.validatedFg else palette.pendingFg

                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (isArabic) mc.mcLibelleAr else mc.mcLibelleFr,
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = palette.ink,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "معامل ${mc.coefficient?.rawText ?: "—"} • رصيد ${mc.creditObtenu?.rawText ?: "—"} • TD ${cc?.note?.rawText ?: "—"} • امتحان ${exam?.noteExamen?.rawText ?: "—"}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.muted
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Surface(color = statusBg, shape = RoundedCornerShape(10.dp)) {
                                            Text(
                                                text = mc.moyenneGenerale?.rawText ?: "—",
                                                style = TabularGradeTextStyle.copy(fontWeight = FontWeight.Bold),
                                                color = statusFg,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Debts / Retakes section for this year
            val debts = debtsForYear?.dette.orEmpty()
            if (debts.isNotEmpty()) {
                GlassCard(cornerRadius = 20.dp, contentPadding = 14.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = palette.danger, modifier = Modifier.size(20.dp))
                            Text(
                                text = if (isArabic) "الديون والاستدراكات (${debts.size})" else "Debts / Retakes (${debts.size})",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.danger
                            )
                        }
                        debts.forEach { d ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (isArabic) d.mcAr.ifBlank { d.mcFr } else d.mcFr.ifBlank { d.mcAr },
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.ink,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${d.m?.rawText ?: "—"} / ${d.md?.rawText ?: "—"}",
                                    style = TabularGradeTextStyle.copy(fontWeight = FontWeight.Bold),
                                    color = palette.danger
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
