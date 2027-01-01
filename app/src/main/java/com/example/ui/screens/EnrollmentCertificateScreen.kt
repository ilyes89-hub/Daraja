package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Share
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.api.Enrollment
import com.example.api.StudentDetailedInfo
import com.example.R
import com.example.i18n.AppLanguage
import com.example.i18n.BidiText
import com.example.network.StudentMediaCache
import com.example.pdf.EnrollmentCertificatePdfExporter
import com.example.pdf.ExportedPdfResult
import com.example.pdf.TranscriptPdfExporter
import com.example.ui.components.Daraja3DIconBadge
import com.example.ui.components.Daraja3DPngIcon
import com.example.ui.components.DarajaClayStyle
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDarajaPalette
import com.example.ui.theme.LocalDarajaStrings
import com.example.viewmodel.DarajaUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * School / Enrollment Certificate PDF Screen (`شهادة التسجيل / شهادة مدرسية`).
 * Allows picking any official academic year from the student's live PROGRES enrollment records,
 * previews all live fields clearly, and exports a crisp A4 PDF via built-in Android `PdfDocument`.
 */
@Composable
fun EnrollmentCertificateScreen(
    uiState: DarajaUiState,
    onLoadHistoricalDetailedInfo: suspend (Enrollment) -> StudentDetailedInfo? = { null },
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val palette = LocalDarajaPalette.current
    val strings = LocalDarajaStrings.current
    val lang = LocalAppLanguage.current
    val isArabic = lang == AppLanguage.ARABIC
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val enrollments = uiState.enrollments
    val currentEnrollmentId = uiState.selectedEnrollment?.id
    var selectedYearId by remember(enrollments.size, currentEnrollmentId) {
        mutableStateOf(currentEnrollmentId ?: enrollments.firstOrNull()?.id)
    }
    val activeEnrollment = remember(enrollments, selectedYearId, uiState.selectedEnrollment) {
        enrollments.firstOrNull { it.id == selectedYearId }
            ?: uiState.selectedEnrollment
            ?: enrollments.firstOrNull()
    }
    var historicalDetailedInfo by remember { mutableStateOf<Pair<Int, StudentDetailedInfo?>?>(null) }

    LaunchedEffect(activeEnrollment?.id, currentEnrollmentId) {
        val target = activeEnrollment
        if (target == null || target.id == currentEnrollmentId) {
            historicalDetailedInfo = null
        } else {
            val loaded = onLoadHistoricalDetailedInfo(target)
            if (activeEnrollment?.id == target.id) {
                historicalDetailedInfo = target.id to loaded
            }
        }
    }

    var isExporting by remember { mutableStateOf(false) }
    var exportedPdf by remember { mutableStateOf<ExportedPdfResult?>(null) }
    var exportError by remember { mutableStateOf<String?>(null) }

    val logoBitmap = remember(uiState.institutionLogoBase64) {
        StudentMediaCache.decodeBitmap(uiState.institutionLogoBase64)?.asImageBitmap()
    }
    val photoBitmap = remember(uiState.profileImageBase64) {
        StudentMediaCache.decodeBitmap(uiState.profileImageBase64)?.asImageBitmap()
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
                onClick = onBack,
                modifier = Modifier.testTag("certificate_back_button")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.surface.copy(alpha = 1f))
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
            Daraja3DPngIcon(
                resId = R.drawable.ic_3d_certificate,
                size = 46.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "شهادة التسجيل PDF"
                        AppLanguage.FRENCH -> "Certificat de scolarité PDF"
                        AppLanguage.ENGLISH -> "Enrollment Certificate PDF"
                    },
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "شهادة مدرسية مبنية على بيانات PROGRES الحية"
                        AppLanguage.FRENCH -> "Généré à partir de vos données PROGRES"
                        AppLanguage.ENGLISH -> "Built from live PROGRES enrollment data"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (activeEnrollment == null) {
            GlassCard(cornerRadius = 22.dp, contentPadding = 22.dp, modifier = Modifier.fillMaxWidth()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Daraja3DIconBadge(
                        icon = Icons.Rounded.School,
                        style = DarajaClayStyle.SILVER_CLAY
                    )
                    Text(
                        text = if (isArabic) "لا توجد سنوات تسجيل محمّلة حالياً" else "No enrollment records loaded yet",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.ink
                    )
                    Text(
                        text = if (isArabic) "قم بتحديث بيانات الحساب من الصفحة الرئيسية ثم أعد المحاولة." else "Refresh your account from Home and try again.",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.muted
                    )
                }
            }
        } else {
            // Live Academic Year Selector
            GlassCard(cornerRadius = 22.dp, contentPadding = 14.dp, modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Daraja3DIconBadge(
                            icon = Icons.Rounded.CalendarMonth,
                            style = DarajaClayStyle.MINT_TEAL_CLAY,
                            size = 34.dp,
                            cornerRadius = 11.dp,
                            iconSize = 18.dp,
                            elevation = 4.dp
                        )
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "اختر السنة الجامعية"
                                AppLanguage.FRENCH -> "Choisir l'année académique"
                                AppLanguage.ENGLISH -> "Select Academic Year"
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.ink
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        enrollments.forEach { enr ->
                            val selected = enr.id == activeEnrollment.id
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) palette.green else palette.surface2,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) palette.green else palette.border
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .clickable {
                                        selectedYearId = enr.id
                                        exportedPdf = null
                                        exportError = null
                                    }
                                    .testTag("certificate_year_${enr.anneeAcademiqueCode}")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                ) {
                                    Text(
                                        text = BidiText.ltr(enr.anneeAcademiqueCode),
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.ExtraBold
                                        ),
                                        color = if (selected) Color.White else palette.ink
                                    )
                                }
                            }
                        }
                    }
                }
            }

            val isHistoricalYear = activeEnrollment.id != currentEnrollmentId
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
                                AppLanguage.ARABIC -> "عرض أرشيف: ${BidiText.ltr(activeEnrollment.anneeAcademiqueCode)} — لا يؤثر على تسجيلك الحالي"
                                AppLanguage.FRENCH -> "Archive : ${BidiText.ltr(activeEnrollment.anneeAcademiqueCode)} — n'affecte pas votre inscription actuelle"
                                AppLanguage.ENGLISH -> "Viewing archive: ${BidiText.ltr(activeEnrollment.anneeAcademiqueCode)} — does not affect your current enrollment"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.amberFg
                        )
                    }
                }
            }

            // Crisp Preview Card
            val basic = uiState.basicInfo
            val detailed = if (isHistoricalYear) {
                historicalDetailedInfo?.takeIf { it.first == activeEnrollment.id }?.second
            } else {
                uiState.detailedInfo
            }
            val fullNameAr = listOfNotNull(
                basic?.prenomArabe?.takeIf { it.isNotBlank() } ?: detailed?.individuPrenomArabe?.takeIf { it.isNotBlank() },
                basic?.nomArabe?.takeIf { it.isNotBlank() } ?: detailed?.individuNomArabe?.takeIf { it.isNotBlank() }
            ).joinToString(" ").trim()
            val fullNameFr = listOfNotNull(
                basic?.prenomLatin?.takeIf { it.isNotBlank() } ?: detailed?.individuPrenomLatin?.takeIf { it.isNotBlank() },
                basic?.nomLatin?.takeIf { it.isNotBlank() } ?: detailed?.individuNomLatin?.takeIf { it.isNotBlank() }
            ).joinToString(" ").trim()
            val regNum = activeEnrollment.numeroInscription?.takeIf { it.isNotBlank() }
                ?: detailed?.numeroInscription?.takeIf { it.isNotBlank() }
                ?: "—"
            val univ = activeEnrollment.llEtablissementArabe?.takeIf { it.isNotBlank() }
                ?: activeEnrollment.llEtablissementLatin?.takeIf { it.isNotBlank() }
                ?: "—"
            val level = activeEnrollment.niveauLibelleLongAr?.takeIf { it.isNotBlank() }
                ?: activeEnrollment.niveauLibelleLongLt?.takeIf { it.isNotBlank() }
                ?: "—"
            val cycle = activeEnrollment.refLibelleCycleAr?.takeIf { it.isNotBlank() }
                ?: activeEnrollment.refLibelleCycle?.takeIf { it.isNotBlank() }
            val domain = activeEnrollment.ofLlDomaineArabe?.takeIf { it.isNotBlank() }
                ?: activeEnrollment.ofLlDomaine?.takeIf { it.isNotBlank() }
            val filiere = activeEnrollment.ofLlFiliereArabe?.takeIf { it.isNotBlank() }
                ?: activeEnrollment.ofLlFiliere?.takeIf { it.isNotBlank() }
            val speciality = activeEnrollment.ofLlSpecialiteArabe?.takeIf { it.isNotBlank() }
                ?: activeEnrollment.ofLlSpecialite?.takeIf { it.isNotBlank() }
            val birthDate = basic?.dateNaissance?.takeIf { it.isNotBlank() }?.take(10)
            val birthPlace = basic?.lieuNaissanceArabe?.takeIf { it.isNotBlank() }
                ?: basic?.lieuNaissance?.takeIf { it.isNotBlank() }

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = palette.surface.copy(alpha = 1f),
                border = BorderStroke(1.2.dp, palette.green.copy(alpha = 0.25f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("certificate_preview_card")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Header banner preview
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(palette.green)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (photoBitmap != null) {
                            Image(
                                bitmap = photoBitmap,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(1.5.dp, Color.White.copy(alpha = 0.8f), RoundedCornerShape(14.dp))
                            )
                        } else {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.2f))
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Badge,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "شهادة التسجيل / شهادة مدرسية",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = BidiText.auto(univ),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.9f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (logoBitmap != null) {
                            Image(
                                bitmap = logoBitmap,
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White)
                                    .padding(4.dp)
                            )
                        }
                    }

                    // Body rows
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (fullNameAr.isNotBlank()) CertificatePreviewRow("الاسم الكامل", fullNameAr)
                        if (fullNameFr.isNotBlank()) CertificatePreviewRow("Nom & Prénom", BidiText.ltr(fullNameFr))
                        CertificatePreviewRow("رقم التسجيل", BidiText.ltr(regNum))
                        CertificatePreviewRow("السنة الجامعية", BidiText.ltr(activeEnrollment.anneeAcademiqueCode))
                        if (!birthDate.isNullOrBlank()) CertificatePreviewRow("تاريخ الميلاد", BidiText.ltr(birthDate))
                        if (!birthPlace.isNullOrBlank()) CertificatePreviewRow("مكان الميلاد", BidiText.auto(birthPlace))
                        HorizontalDivider(color = palette.border, thickness = 1.dp)
                        if (!cycle.isNullOrBlank()) CertificatePreviewRow("الطور", BidiText.auto(cycle))
                        CertificatePreviewRow("المستوى", BidiText.auto(level))
                        if (!domain.isNullOrBlank()) CertificatePreviewRow("الميدان", BidiText.auto(domain))
                        if (!filiere.isNullOrBlank()) CertificatePreviewRow("الشعبة", BidiText.auto(filiere))
                        if (!speciality.isNullOrBlank()) CertificatePreviewRow("التخصص", BidiText.auto(speciality))

                        Spacer(modifier = Modifier.height(2.dp))
                        Surface(
                            color = palette.surface2,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "تُنشأ الوثيقة مباشرة من بيانات حسابك الحية على PROGRES بصيغة A4 بدون أي حقول مصطنعة.",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.muted,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }

            // Action Buttons: Download PDF & Open/Share
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        if (isExporting) return@Button
                        isExporting = true
                        exportError = null
                        scope.launch {
                            val result = withContext(Dispatchers.IO) {
                                runCatching {
                                    EnrollmentCertificatePdfExporter.export(
                                        context = context,
                                        enrollment = activeEnrollment,
                                        basicInfo = uiState.basicInfo,
                                        detailedInfo = detailed,
                                        studentPhotoBase64 = uiState.profileImageBase64,
                                        institutionLogoBase64 = uiState.institutionLogoBase64
                                    )
                                }
                            }
                            isExporting = false
                            result.onSuccess { exportedPdf = it }
                                .onFailure { exportError = it.localizedMessage ?: "تعذر إنشاء ملف PDF" }
                        }
                    },
                    enabled = !isExporting,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.green,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("certificate_download_pdf_button")
                ) {
                    if (isExporting) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = if (isArabic) "تنزيل PDF" else "Download PDF",
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                OutlinedButton(
                    onClick = {
                        val existing = exportedPdf
                        if (existing != null) {
                            TranscriptPdfExporter.sharePdfIntent(context, existing.shareUri, existing.fileName)
                        } else if (!isExporting) {
                            isExporting = true
                            exportError = null
                            scope.launch {
                                val result = withContext(Dispatchers.IO) {
                                    runCatching {
                                        EnrollmentCertificatePdfExporter.export(
                                            context = context,
                                            enrollment = activeEnrollment,
                                            basicInfo = uiState.basicInfo,
                                            detailedInfo = detailed,
                                            studentPhotoBase64 = uiState.profileImageBase64,
                                            institutionLogoBase64 = uiState.institutionLogoBase64
                                        )
                                    }
                                }
                                isExporting = false
                                result.onSuccess {
                                    exportedPdf = it
                                    TranscriptPdfExporter.sharePdfIntent(context, it.shareUri, it.fileName)
                                }.onFailure {
                                    exportError = it.localizedMessage ?: "تعذر مشاركة ملف PDF"
                                }
                            }
                        }
                    },
                    enabled = !isExporting,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.2.dp, palette.green.copy(alpha = 0.45f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = palette.surface.copy(alpha = 1f),
                        contentColor = palette.green
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("certificate_share_pdf_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        tint = palette.green,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isArabic) "مشاركة / فتح" else "Share / Open",
                        color = palette.green,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (exportedPdf != null) {
                val pdf = exportedPdf!!
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = palette.validatedBg,
                    border = BorderStroke(1.dp, palette.validatedFg.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("certificate_export_success_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = palette.validatedFg,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isArabic) "تم حفظ شهادة التسجيل بنجاح" else "Certificate PDF saved",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.validatedFg
                                )
                                Text(
                                    text = BidiText.ltr(pdf.displayPath),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.muted
                                )
                            }
                        }
                        Button(
                            onClick = { TranscriptPdfExporter.openPdfIntent(context, pdf.shareUri) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.green,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isArabic) "فتح الملف الآن" else "Open PDF", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (exportError != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.dangerSoft,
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
        }
    }
}

@Composable
private fun CertificatePreviewRow(
    label: String,
    value: String
) {
    val palette = LocalDarajaPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = palette.muted,
            modifier = Modifier.weight(0.42f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
            color = palette.ink,
            modifier = Modifier.weight(0.58f)
        )
    }
}
