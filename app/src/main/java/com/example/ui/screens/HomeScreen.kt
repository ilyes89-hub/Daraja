package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.api.Enrollment
import com.example.i18n.AppLanguage
import com.example.i18n.BidiText
import com.example.R
import com.example.ui.components.Daraja3DPngIcon
import com.example.ui.components.DarajaGlassCard
import com.example.ui.components.DarajaSpatialEasing
import com.example.ui.components.DarajaTab
import com.example.ui.components.darajaTactile
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDarajaPalette
import com.example.ui.theme.LocalDarajaStrings
import com.example.viewmodel.DarajaSubScreen
import com.example.viewmodel.DarajaUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Pearl-Mint / Obsidian-Emerald Home Dashboard matching the HTML prototype:
 * - Short welcome greeting + student short name + tactile frosted refresh button
 * - Live GPA summary glass banner bound strictly to PROGRES `uiState.annualSummary`
 * - Clean 2x3 grid with exact 54x54.dp (18.dp radius) soft-3D neumorphic icon tiles
 * - Single "خدمات أخرى" glass card below the 2x3 grid
 */
@Composable
fun HomeScreen(
    uiState: DarajaUiState,
    @Suppress("UNUSED_PARAMETER") onSelectEnrollment: (Enrollment) -> Unit,
    onRefresh: () -> Unit,
    onOpenSubScreen: (DarajaSubScreen) -> Unit = {},
    onNavigateTab: (DarajaTab) -> Unit,
    entranceReady: Boolean = true,
    entranceAlreadyPlayed: Boolean = false,
    onEntrancePlayed: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalDarajaStrings.current
    val palette = LocalDarajaPalette.current
    val lang = LocalAppLanguage.current
    val isArabic = lang == AppLanguage.ARABIC

    val basic = uiState.basicInfo
    val detailed = uiState.detailedInfo
    val annual = uiState.annualSummary

    val greetingTitle = when (lang) {
        AppLanguage.ARABIC -> "مرحباً بك في درجة"
        AppLanguage.FRENCH -> "Bienvenue sur Daraja"
        AppLanguage.ENGLISH -> "Welcome to Daraja"
    }

    val shortStudentName = remember(basic, detailed, isArabic) {
        when {
            basic != null -> if (isArabic) basic.prenomArabe else basic.prenomLatin
            detailed != null -> if (isArabic) detailed.individuPrenomArabe else detailed.individuPrenomLatin
            else -> ""
        }.trim()
    }

    val liveGpaText = annual?.moyenne?.rawText?.takeIf { it.isNotBlank() } ?: "—"
    val liveCreditsText = annual?.creditAcquis?.rawText?.takeIf { it.isNotBlank() } ?: "—"
    val liveDecisionText = if (isArabic) {
        annual?.typeDecisionLibelleAr?.takeIf { it.isNotBlank() }
            ?: annual?.typeDecisionLibelleFr?.takeIf { it.isNotBlank() }
    } else {
        annual?.typeDecisionLibelleFr?.takeIf { it.isNotBlank() }
            ?: annual?.typeDecisionLibelleAr?.takeIf { it.isNotBlank() }
    }

    val gpaTitle = when (lang) {
        AppLanguage.ARABIC -> "المعدل السنوي • الرصيد $liveCreditsText"
        AppLanguage.FRENCH -> "Moyenne annuelle • Crédits $liveCreditsText"
        AppLanguage.ENGLISH -> "Annual GPA • Credits $liveCreditsText"
    }
    val gpaSubtitle = liveDecisionText ?: when (lang) {
        AppLanguage.ARABIC -> "اضغط لعرض كشوف النقاط التفصيلية"
        AppLanguage.FRENCH -> "Appuyez pour voir vos relevés"
        AppLanguage.ENGLISH -> "Tap to view full transcripts"
    }
    val detailsLabel = when (lang) {
        AppLanguage.ARABIC -> "التفاصيل"
        AppLanguage.FRENCH -> "Détails"
        AppLanguage.ENGLISH -> "Details"
    }

    val serviceGradesTitle = when (lang) {
        AppLanguage.ARABIC -> "الدراسة والنتائج"
        AppLanguage.FRENCH -> "Études & Notes"
        AppLanguage.ENGLISH -> "Grades & Results"
    }
    val serviceExamsTitle = when (lang) {
        AppLanguage.ARABIC -> "الامتحانات"
        AppLanguage.FRENCH -> "Examens"
        AppLanguage.ENGLISH -> "Exams"
    }
    val serviceTimetableTitle = when (lang) {
        AppLanguage.ARABIC -> "جدول التوقيت"
        AppLanguage.FRENCH -> "Emploi du temps"
        AppLanguage.ENGLISH -> "Timetable"
    }
    val serviceCardTitle = when (lang) {
        AppLanguage.ARABIC -> "بطاقة الطالب"
        AppLanguage.FRENCH -> "Carte étudiant"
        AppLanguage.ENGLISH -> "Student Card"
    }
    val serviceTransportTitle = when (lang) {
        AppLanguage.ARABIC -> "النقل الجامعي"
        AppLanguage.FRENCH -> "Transport"
        AppLanguage.ENGLISH -> "Transport"
    }
    val serviceMealsTitle = when (lang) {
        AppLanguage.ARABIC -> "الإطعام والحجز"
        AppLanguage.FRENCH -> "Restauration"
        AppLanguage.ENGLISH -> "Meals & Catering"
    }

    val serviceGradesSub = when (lang) {
        AppLanguage.ARABIC -> "كشوف النقاط والمعدل"
        AppLanguage.FRENCH -> "Relevés & moyennes"
        AppLanguage.ENGLISH -> "Transcripts & GPA"
    }
    val serviceExamsSub = when (lang) {
        AppLanguage.ARABIC -> "المواعيد والقاعات"
        AppLanguage.FRENCH -> "Dates & salles"
        AppLanguage.ENGLISH -> "Dates & rooms"
    }
    val serviceTimetableSub = when (lang) {
        AppLanguage.ARABIC -> "الحصص الأسبوعية"
        AppLanguage.FRENCH -> "Séances de la semaine"
        AppLanguage.ENGLISH -> "Weekly classes"
    }
    val serviceCardSub = when (lang) {
        AppLanguage.ARABIC -> "البطاقة الرقمية و QR"
        AppLanguage.FRENCH -> "Carte digitale & QR"
        AppLanguage.ENGLISH -> "Digital ID & QR"
    }
    val serviceTransportSub = when (lang) {
        AppLanguage.ARABIC -> "خطوط الحافلات والخريطة"
        AppLanguage.FRENCH -> "Lignes de bus & carte"
        AppLanguage.ENGLISH -> "Bus lines & map"
    }
    val serviceMealsSub = when (lang) {
        AppLanguage.ARABIC -> "حجز الوجبات والتلقائي"
        AppLanguage.FRENCH -> "Réservation ONOU"
        AppLanguage.ENGLISH -> "ONOU booking"
    }

    val reducedMotion = com.example.ui.components.rememberReducedMotion()
    val shouldAnimateEntrance = !entranceAlreadyPlayed && !reducedMotion

    // Mark entrance as played once triggered so tab switches render instantly without replaying
    LaunchedEffect(entranceReady) {
        if (entranceReady && !entranceAlreadyPlayed) {
            // Delay slightly past last stagger trigger so mid-frame recompositions stay smooth
            delay(500L)
            onEntrancePlayed()
        }
    }

    val headerEntrance = remember { Animatable(if (shouldAnimateEntrance) 0f else 1f) }
    val bannerEntrance = remember { Animatable(if (shouldAnimateEntrance) 0f else 1f) }
    LaunchedEffect(entranceReady, shouldAnimateEntrance) {
        if (!shouldAnimateEntrance) {
            headerEntrance.snapTo(1f)
            bannerEntrance.snapTo(1f)
            return@LaunchedEffect
        }
        if (entranceReady) {
            val glideSpec = tween<Float>(
                durationMillis = 460,
                easing = DarajaSpatialEasing
            )
            launch {
                headerEntrance.animateTo(1f, glideSpec)
            }
            launch {
                delay(36L)
                bannerEntrance.animateTo(1f, glideSpec)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Minimal Greeting Header (stagger index 0)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
                .graphicsLayer {
                    val v = headerEntrance.value
                    alpha = v.coerceIn(0f, 1f)
                    val sScale = 0.97f + 0.03f * v
                    scaleX = sScale
                    scaleY = sScale
                    translationY = (1f - v) * 16.dp.toPx()
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Daraja3DPngIcon(
                    resId = R.drawable.ic_3d_home,
                    size = 42.dp
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                Text(
                    text = greetingTitle,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 25.sp,
                        lineHeight = 32.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = palette.ink
                )
                if (shortStudentName.isNotBlank()) {
                    Text(
                        text = BidiText.auto(shortStudentName),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = palette.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                }
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(46.dp)
                    .shadow(
                        elevation = if (palette.isDark) 8.dp else 5.dp,
                        shape = RoundedCornerShape(16.dp),
                        ambientColor = palette.greenGlow.copy(alpha = 0.16f)
                    )
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.glassCardStrong)
                    .border(BorderStroke(1.dp, palette.border), RoundedCornerShape(16.dp))
                    .darajaTactile(onClick = onRefresh)
                    .testTag("refresh_progres_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = strings.refreshData,
                    tint = palette.green,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // Live GPA Summary Glass Banner (strictly bound to official PROGRES annualSummary)
        DarajaGlassCard(
            cornerRadius = 24.dp,
            contentPadding = 14.dp,
            elevation = 8.dp,
            onClick = { onNavigateTab(DarajaTab.GRADES) },
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    val v = bannerEntrance.value
                    alpha = v.coerceIn(0f, 1f)
                    val sScale = 0.97f + 0.03f * v
                    scaleX = sScale
                    scaleY = sScale
                    translationY = (1f - v) * 16.dp.toPx()
                }
                .testTag("home_gpa_summary_banner")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Daraja3DPngIcon(
                    resId = R.drawable.ic_3d_academic_progress,
                    size = 40.dp
                )

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(width = 66.dp, height = 50.dp)
                        .shadow(
                            elevation = 6.dp,
                            shape = RoundedCornerShape(16.dp),
                            ambientColor = palette.greenGlow.copy(alpha = 0.35f)
                        )
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(palette.greenLight, palette.greenDark)
                            )
                        )
                        .border(
                            1.dp,
                            Color.White.copy(alpha = 0.40f),
                            RoundedCornerShape(16.dp)
                        )
                ) {
                    Text(
                        text = BidiText.ltr(liveGpaText),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp
                        ),
                        color = Color.White,
                        maxLines = 1
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = gpaTitle,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp
                        ),
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = BidiText.auto(gpaSubtitle),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Medium
                        ),
                        color = palette.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.greenSoft)
                        .border(1.dp, palette.green.copy(alpha = 0.24f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = detailsLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = palette.green,
                        maxLines = 1
                    )
                }
            }
        }

        // Clean 2-column grid of the 6 essential university service shortcuts
        // with exact 54x54.dp (18.dp radius) soft-3D neumorphic icon tiles
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                DarajaServiceCard(
                    iconResId = R.drawable.ic_3d_library,
                    title = serviceGradesTitle,
                    subtitle = serviceGradesSub,
                    staggerIndex = 2,
                    entranceReady = entranceReady,
                    animateEntrance = shouldAnimateEntrance,
                    testTag = "home_service_grades",
                    onClick = { onNavigateTab(DarajaTab.GRADES) },
                    modifier = Modifier.weight(1f)
                )
                DarajaServiceCard(
                    iconResId = R.drawable.ic_3d_exams_grades,
                    title = serviceExamsTitle,
                    subtitle = serviceExamsSub,
                    staggerIndex = 3,
                    entranceReady = entranceReady,
                    animateEntrance = shouldAnimateEntrance,
                    testTag = "home_service_exams",
                    onClick = { onNavigateTab(DarajaTab.EXAMS) },
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                DarajaServiceCard(
                    iconResId = R.drawable.ic_3d_timetable,
                    title = serviceTimetableTitle,
                    subtitle = serviceTimetableSub,
                    staggerIndex = 4,
                    entranceReady = entranceReady,
                    animateEntrance = shouldAnimateEntrance,
                    testTag = "home_service_timetable",
                    onClick = { onNavigateTab(DarajaTab.TIMETABLE) },
                    modifier = Modifier.weight(1f)
                )
                DarajaServiceCard(
                    iconResId = R.drawable.ic_3d_student_card,
                    title = serviceCardTitle,
                    subtitle = serviceCardSub,
                    staggerIndex = 5,
                    entranceReady = entranceReady,
                    animateEntrance = shouldAnimateEntrance,
                    testTag = "home_quick_student_card",
                    onClick = { onOpenSubScreen(DarajaSubScreen.STUDENT_CARD) },
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                DarajaServiceCard(
                    iconResId = R.drawable.ic_3d_transport,
                    title = serviceTransportTitle,
                    subtitle = serviceTransportSub,
                    staggerIndex = 6,
                    entranceReady = entranceReady,
                    animateEntrance = shouldAnimateEntrance,
                    testTag = "home_quick_transport",
                    onClick = { onOpenSubScreen(DarajaSubScreen.TRANSPORT) },
                    modifier = Modifier.weight(1f)
                )
                DarajaServiceCard(
                    iconResId = R.drawable.ic_3d_dining,
                    title = serviceMealsTitle,
                    subtitle = serviceMealsSub,
                    staggerIndex = 7,
                    entranceReady = entranceReady,
                    animateEntrance = shouldAnimateEntrance,
                    testTag = "home_quick_meals",
                    onClick = { onOpenSubScreen(DarajaSubScreen.MEALS) },
                    modifier = Modifier.weight(1f)
                )
            }

            // Daraja AI Personal Study Assistant entry card
            DarajaAiEntryCard(
                title = when (lang) {
                    AppLanguage.ARABIC -> "مساعد درجة الذكي"
                    AppLanguage.FRENCH -> "Daraja AI"
                    AppLanguage.ENGLISH -> "Daraja AI Assistant"
                },
                subtitle = when (lang) {
                    AppLanguage.ARABIC -> "اسأل عن دروسك وامتحاناتك وجدولك بالعربية أو الدارجة أو FR/EN"
                    AppLanguage.FRENCH -> "Assistant d'étude intelligent • AR, Darija, FR, EN"
                    AppLanguage.ENGLISH -> "Personal study assistant • AR, Darija, FR, EN"
                },
                staggerIndex = 8,
                entranceReady = entranceReady,
                animateEntrance = shouldAnimateEntrance,
                onClick = { onOpenSubScreen(DarajaSubScreen.AI_ASSISTANT) }
            )

            // Single "Other Services" entry card replacing the 4 stacked cards
            OtherServicesEntryCard(
                title = when (lang) {
                    AppLanguage.ARABIC -> "خدمات أخرى"
                    AppLanguage.FRENCH -> "Autres services"
                    AppLanguage.ENGLISH -> "Other Services"
                },
                subtitle = when (lang) {
                    AppLanguage.ARABIC -> "الغيابات، مساعد المنحة، تسجيلاتي، وشهادة التسجيل"
                    AppLanguage.FRENCH -> "Absences, bourse, inscriptions & certificat"
                    AppLanguage.ENGLISH -> "Absences, scholarship, registrations & certificate"
                },
                staggerIndex = 9,
                entranceReady = entranceReady,
                animateEntrance = shouldAnimateEntrance,
                onClick = { onOpenSubScreen(DarajaSubScreen.OTHER_SERVICES) }
            )
        }
    }
}

@Composable
private fun DarajaAiEntryCard(
    title: String,
    subtitle: String,
    staggerIndex: Int = 8,
    entranceReady: Boolean = true,
    animateEntrance: Boolean = false,
    onClick: () -> Unit
) {
    val palette = LocalDarajaPalette.current
    val bloom = remember { Animatable(if (animateEntrance) 0f else 1f) }
    LaunchedEffect(entranceReady, animateEntrance) {
        if (!animateEntrance) {
            bloom.snapTo(1f)
            return@LaunchedEffect
        }
        if (entranceReady) {
            delay(staggerIndex * 36L)
            bloom.animateTo(
                1f,
                tween(
                    durationMillis = 460,
                    easing = DarajaSpatialEasing
                )
            )
        }
    }

    DarajaGlassCard(
        cornerRadius = 24.dp,
        contentPadding = 16.dp,
        borderColorOverride = palette.green.copy(alpha = 0.34f),
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                val v = bloom.value
                alpha = v.coerceIn(0f, 1f)
                val sScale = 0.94f + 0.06f * v
                scaleX = sScale
                scaleY = sScale
                translationY = (1f - v) * 16.dp.toPx()
            }
            .testTag("home_quick_daraja_ai")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(palette.greenLight, palette.greenDark)
                        )
                    )
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }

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
                tint = palette.green,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun OtherServicesEntryCard(
    title: String,
    subtitle: String,
    staggerIndex: Int = 8,
    entranceReady: Boolean = true,
    animateEntrance: Boolean = false,
    onClick: () -> Unit
) {
    val palette = LocalDarajaPalette.current
    val bloom = remember { Animatable(if (animateEntrance) 0f else 1f) }
    LaunchedEffect(entranceReady, animateEntrance) {
        if (!animateEntrance) {
            bloom.snapTo(1f)
            return@LaunchedEffect
        }
        if (entranceReady) {
            delay(staggerIndex * 36L)
            bloom.animateTo(
                1f,
                tween(
                    durationMillis = 460,
                    easing = DarajaSpatialEasing
                )
            )
        }
    }

    DarajaGlassCard(
        cornerRadius = 24.dp,
        contentPadding = 16.dp,
        borderColorOverride = palette.green.copy(alpha = 0.24f),
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                val v = bloom.value
                alpha = v.coerceIn(0f, 1f)
                val sScale = 0.94f + 0.06f * v
                scaleX = sScale
                scaleY = sScale
                translationY = (1f - v) * 16.dp.toPx()
            }
            .testTag("home_quick_other_services")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Daraja3DPngIcon(
                resId = R.drawable.ic_3d_other_services,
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
}

@Composable
private fun DarajaServiceCard(
    @androidx.annotation.DrawableRes iconResId: Int,
    title: String,
    subtitle: String,
    staggerIndex: Int,
    entranceReady: Boolean = true,
    animateEntrance: Boolean = false,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalDarajaPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val bloom = remember { Animatable(if (animateEntrance) 0f else 1f) }
    LaunchedEffect(entranceReady, animateEntrance) {
        if (!animateEntrance) {
            bloom.snapTo(1f)
            return@LaunchedEffect
        }
        if (entranceReady) {
            delay(staggerIndex * 36L)
            bloom.animateTo(
                1f,
                tween(
                    durationMillis = 460,
                    easing = DarajaSpatialEasing
                )
            )
        }
    }

    val accentBarAlpha by animateFloatAsState(
        targetValue = if (isPressed) 1f else 0f,
        animationSpec = tween(durationMillis = 150),
        label = "service_card_bar_alpha"
    )

    DarajaGlassCard(
        cornerRadius = 24.dp,
        contentPadding = 0.dp,
        onClick = onClick,
        modifier = modifier
            .graphicsLayer {
                val v = bloom.value
                alpha = v.coerceIn(0f, 1f)
                val sScale = 0.94f + 0.06f * v
                scaleX = sScale
                scaleY = sScale
                translationY = (1f - v) * 16.dp.toPx()
            }
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .alpha(accentBarAlpha)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(palette.greenLight, palette.green)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Daraja3DPngIcon(
                resId = iconResId,
                size = 54.dp
            )

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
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
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

