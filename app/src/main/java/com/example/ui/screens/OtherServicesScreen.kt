package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.i18n.AppLanguage
import com.example.R
import com.example.ui.components.Daraja3DPngIcon
import com.example.ui.components.darajaSectionReveal
import com.example.ui.components.darajaTactileScale
import com.example.ui.components.rememberDarajaTactileController
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDarajaPalette
import com.example.ui.theme.LocalDarajaStrings
import com.example.viewmodel.DarajaSubScreen

/**
 * Other Services ("خدمات أخرى") screen holding the 4 secondary university service cards
 * moved off the Home screen for a cleaner, calmer dashboard layout.
 */
@Composable
fun OtherServicesScreen(
    onOpenSubScreen: (DarajaSubScreen) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val palette = LocalDarajaPalette.current
    val strings = LocalDarajaStrings.current
    val lang = LocalAppLanguage.current

    val screenTitle = when (lang) {
        AppLanguage.ARABIC -> "خدمات أخرى"
        AppLanguage.FRENCH -> "Autres services"
        AppLanguage.ENGLISH -> "Other Services"
    }

    val screenSubtitle = when (lang) {
        AppLanguage.ARABIC -> "الغيابات، المنحة، كشف النقاط، وشهادة التسجيل"
        AppLanguage.FRENCH -> "Absences, bourse, relevés et certificat"
        AppLanguage.ENGLISH -> "Absences, scholarship, transcripts & certificate"
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Clean RTL-aware Top Bar with back button and title
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("other_services_back_button")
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

            Daraja3DPngIcon(
                resId = R.drawable.ic_3d_other_services,
                size = 44.dp
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = screenTitle,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = screenSubtitle,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Medium
                    ),
                    color = palette.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Academic essentials moved off bottom navigation (always 1 tap away from both Home & Other Services)
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            OtherServiceItemCard(
                iconResId = R.drawable.ic_3d_library,
                borderColor = palette.border,
                title = when (lang) {
                    AppLanguage.ARABIC -> "النتائج والنقاط"
                    AppLanguage.FRENCH -> "Résultats & Notes"
                    AppLanguage.ENGLISH -> "Results & Grades"
                },
                subtitle = when (lang) {
                    AppLanguage.ARABIC -> "عرض المعدل والنتائج الرسمية والطعون"
                    AppLanguage.FRENCH -> "Consulter vos notes officielles et recours"
                    AppLanguage.ENGLISH -> "View official grades, GPA & appeals"
                },
                testTag = "other_services_grades",
                staggerIndex = 0,
                onClick = { onOpenSubScreen(DarajaSubScreen.GRADES) }
            )

            OtherServiceItemCard(
                iconResId = R.drawable.ic_3d_exams_grades,
                borderColor = palette.border,
                title = when (lang) {
                    AppLanguage.ARABIC -> "الامتحانات"
                    AppLanguage.FRENCH -> "Examens"
                    AppLanguage.ENGLISH -> "Exams"
                },
                subtitle = when (lang) {
                    AppLanguage.ARABIC -> "رزنامة ومواعيد وقاعات الامتحانات"
                    AppLanguage.FRENCH -> "Calendrier, horaires et salles d'examen"
                    AppLanguage.ENGLISH -> "Exam schedule, times & halls"
                },
                testTag = "other_services_exams",
                staggerIndex = 1,
                onClick = { onOpenSubScreen(DarajaSubScreen.EXAMS) }
            )

            OtherServiceItemCard(
                iconResId = R.drawable.ic_3d_timetable,
                borderColor = palette.border,
                title = when (lang) {
                    AppLanguage.ARABIC -> "البرنامج الأسبوعي"
                    AppLanguage.FRENCH -> "Emploi du temps"
                    AppLanguage.ENGLISH -> "Weekly Timetable"
                },
                subtitle = when (lang) {
                    AppLanguage.ARABIC -> "الحصص الأسبوعية والتذكيرات ومشاركة الجدول"
                    AppLanguage.FRENCH -> "Cours hebdomadaires, rappels & partage"
                    AppLanguage.ENGLISH -> "Weekly classes, reminders & sharing"
                },
                testTag = "other_services_timetable",
                staggerIndex = 2,
                onClick = { onOpenSubScreen(DarajaSubScreen.TIMETABLE) }
            )

            // 1. Absences & Exclusions
            OtherServiceItemCard(
                iconResId = R.drawable.ic_3d_absences,
                borderColor = palette.border,
                title = when (lang) {
                    AppLanguage.ARABIC -> "الغيابات والإقصاءات"
                    AppLanguage.FRENCH -> "Absences & Exclusions"
                    AppLanguage.ENGLISH -> "Absences & Exclusions"
                },
                subtitle = when (lang) {
                    AppLanguage.ARABIC -> "متابعة الغيابات المبرّرة وغير المبرّرة وحالة الإقصاء"
                    AppLanguage.FRENCH -> "Suivi officiel des absences & exclusions"
                    AppLanguage.ENGLISH -> "Track justified, unjustified & exclusions live"
                },
                testTag = "home_quick_absences",
                staggerIndex = 0,
                onClick = { onOpenSubScreen(DarajaSubScreen.ABSENCES) }
            )

            // 2. Scholarship Assistant (E-MINHA)
            OtherServiceItemCard(
                iconResId = R.drawable.ic_3d_scholarship,
                borderColor = palette.green.copy(alpha = 0.28f),
                backgroundColor = palette.greenSoft,
                title = when (lang) {
                    AppLanguage.ARABIC -> "مساعد المنحة"
                    AppLanguage.FRENCH -> "Assistant Bourse (Eminha)"
                    AppLanguage.ENGLISH -> "Scholarship Assistant"
                },
                subtitle = when (lang) {
                    AppLanguage.ARABIC -> "تحديد الملفات المطلوبة وتحويل الصور إلى PDF لمنحتي"
                    AppLanguage.FRENCH -> "Liste personnalisée & conversion PDF Eminha"
                    AppLanguage.ENGLISH -> "Checklist & photo-to-PDF for Eminha"
                },
                testTag = "home_quick_scholarship",
                staggerIndex = 1,
                onClick = { onOpenSubScreen(DarajaSubScreen.SCHOLARSHIP) }
            )

            // 3. My Registrations & PDF Transcript
            OtherServiceItemCard(
                iconResId = R.drawable.ic_3d_pdf_export,
                borderColor = palette.border,
                title = when (lang) {
                    AppLanguage.ARABIC -> "تسجيلاتي وكشف النقاط PDF"
                    AppLanguage.FRENCH -> "Mes inscriptions & Relevé PDF"
                    AppLanguage.ENGLISH -> "My Registrations & PDF Transcript"
                },
                subtitle = when (lang) {
                    AppLanguage.ARABIC -> "عرض كل السنوات الجامعية وتصدير PDF رسمي"
                    AppLanguage.FRENCH -> "Historique des années & export PDF"
                    AppLanguage.ENGLISH -> "Browse all years & export A4 PDF"
                },
                testTag = "home_quick_registrations",
                staggerIndex = 2,
                onClick = { onOpenSubScreen(DarajaSubScreen.REGISTRATIONS) }
            )

            // 4. School / Enrollment Certificate PDF
            OtherServiceItemCard(
                iconResId = R.drawable.ic_3d_certificate,
                borderColor = palette.border,
                title = when (lang) {
                    AppLanguage.ARABIC -> "شهادة التسجيل / شهادة مدرسية PDF"
                    AppLanguage.FRENCH -> "Certificat de scolarité PDF"
                    AppLanguage.ENGLISH -> "Enrollment Certificate PDF"
                },
                subtitle = when (lang) {
                    AppLanguage.ARABIC -> "معاينة وتنزيل شهادة التسجيل بصيغة A4"
                    AppLanguage.FRENCH -> "Aperçu & téléchargement PDF A4"
                    AppLanguage.ENGLISH -> "Preview & download A4 certificate PDF"
                },
                testTag = "home_quick_enrollment_certificate",
                staggerIndex = 3,
                onClick = { onOpenSubScreen(DarajaSubScreen.ENROLLMENT_CERTIFICATE) }
            )

            // 5. Interactive GPA / Average Calculator
            OtherServiceItemCard(
                iconResId = R.drawable.ic_3d_academic_progress,
                borderColor = palette.border,
                title = when (lang) {
                    AppLanguage.ARABIC -> "حاسبة المعدل"
                    AppLanguage.FRENCH -> "Simulateur de moyenne"
                    AppLanguage.ENGLISH -> "GPA Calculator"
                },
                subtitle = when (lang) {
                    AppLanguage.ARABIC -> "محاكاة دقيقة مرتبطة بنقاط ومعاملات PROGRES الحقيقية"
                    AppLanguage.FRENCH -> "Simulation liée à vos modules et coefficients PROGRES"
                    AppLanguage.ENGLISH -> "Interactive simulator bound to real PROGRES modules"
                },
                testTag = "home_quick_gpa_calculator",
                staggerIndex = 4,
                onClick = { onOpenSubScreen(DarajaSubScreen.ESTIMATED_AVERAGE) }
            )

            // 6. Offline Encrypted Student Document Wallet
            OtherServiceItemCard(
                iconResId = R.drawable.ic_3d_security,
                borderColor = palette.green.copy(alpha = 0.28f),
                backgroundColor = palette.greenSoft,
                title = when (lang) {
                    AppLanguage.ARABIC -> "خزنة وثائق الطالب"
                    AppLanguage.FRENCH -> "Coffre documents"
                    AppLanguage.ENGLISH -> "Document Wallet"
                },
                subtitle = when (lang) {
                    AppLanguage.ARABIC -> "تخزين محلي مشفر (AES-256) لبطاقتك وشهاداتك بدون إنترنت"
                    AppLanguage.FRENCH -> "Coffre local chiffré AES-256, 100% hors-ligne"
                    AppLanguage.ENGLISH -> "Offline AES-256 encrypted vault for your student docs"
                },
                testTag = "home_quick_document_wallet",
                staggerIndex = 5,
                onClick = { onOpenSubScreen(DarajaSubScreen.DOCUMENT_WALLET) }
            )
        }
    }
}

@Composable
private fun OtherServiceItemCard(
    @androidx.annotation.DrawableRes iconResId: Int,
    borderColor: Color,
    title: String,
    subtitle: String,
    testTag: String,
    staggerIndex: Int,
    onClick: () -> Unit,
    backgroundColor: Color? = null
) {
    val palette = LocalDarajaPalette.current
    val tactile = rememberDarajaTactileController()
    val interactionSource = remember { MutableInteractionSource() }

    val shape = RoundedCornerShape(24.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .darajaSectionReveal(index = staggerIndex)
            .darajaTactileScale(interactionSource, pressedScale = 0.945f, pressedOffsetY = 2.dp)
            .shadow(
                elevation = if (palette.isDark) 10.dp else 6.dp,
                shape = shape,
                ambientColor = palette.greenGlow.copy(alpha = 0.14f),
                spotColor = Color.Black.copy(alpha = if (palette.isDark) 0.34f else 0.08f)
            )
            .clip(shape)
            .background(backgroundColor ?: palette.surface)
            .border(BorderStroke(1.2.dp, borderColor), shape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = palette.green.copy(alpha = 0.14f)),
                onClick = {
                    tactile.tap()
                    onClick()
                }
            )
            .padding(horizontal = 16.dp, vertical = 16.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Daraja3DPngIcon(
            resId = iconResId,
            size = 54.dp
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.5.sp
                ),
                color = palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Medium
                ),
                color = palette.muted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = palette.muted,
            modifier = Modifier.size(22.dp)
        )
    }
}
