package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Agriculture
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Elderly
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonOff
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.scholarship.BacMode
import com.example.scholarship.BadgeTone
import com.example.scholarship.Custodian
import com.example.scholarship.JobType
import com.example.scholarship.ParentsStatus
import com.example.scholarship.ScholarshipAlert
import com.example.scholarship.ScholarshipDocumentEngine
import com.example.scholarship.ScholarshipWizardState
import com.example.scholarship.StudentType
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalDarajaPalette
import com.example.ui.theme.LocalIsDarkTheme

@Composable
internal fun badgeColors(tone: BadgeTone): Pair<Color, Color> {
    val isDark = LocalIsDarkTheme.current
    return if (isDark) {
        Color(tone.darkFgHex) to Color(tone.darkBgHex)
    } else {
        Color(tone.lightFgHex) to Color(tone.lightBgHex)
    }
}

@Composable
internal fun TintedIconBadge(
    icon: ImageVector,
    tone: BadgeTone,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    cornerRadius: Dp = 12.dp
) {
    val (fg, bg) = badgeColors(tone)
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(size * 0.54f)
        )
    }
}

@Composable
internal fun StatusPill(
    label: String,
    tone: BadgeTone,
    modifier: Modifier = Modifier
) {
    val (fg, bg) = badgeColors(tone)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = bg
    ) {
        Text(
            text = label,
            color = fg,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
internal fun ScholarshipAlertsBanner(
    alerts: List<ScholarshipAlert>,
    modifier: Modifier = Modifier
) {
    if (alerts.isEmpty()) return
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        alerts.forEach { alert ->
            val tone = if (alert.isDanger) BadgeTone.ALERT_RED else BadgeTone.INCOME_AMBER
            val (fg, bg) = badgeColors(tone)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = bg,
                border = BorderStroke(1.dp, fg.copy(alpha = 0.28f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (alert.isDanger) Icons.Rounded.ErrorOutline else Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(20.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = alert.titleAr,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = fg
                        )
                        Text(
                            text = alert.bodyAr,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = fg.copy(alpha = 0.92f)
                        )
                    }
                }
            }
        }
    }
}

internal fun jobIconFor(job: JobType): ImageVector = when (job) {
    JobType.SALARIED -> Icons.Rounded.Work
    JobType.MERCHANT -> Icons.Rounded.Storefront
    JobType.RETIRED -> Icons.Rounded.Elderly
    JobType.UNEMPLOYED -> Icons.Rounded.Home
    JobType.MESRS -> Icons.Rounded.AccountBalance
    JobType.FARMER -> Icons.Rounded.Agriculture
    JobType.ABROAD -> Icons.Rounded.FlightTakeoff
    JobType.STUDENT -> Icons.Rounded.School
}

@Composable
fun ScholarshipWizardContent(
    state: ScholarshipWizardState,
    autoDetectedOver28: Boolean?,
    onUpdateState: (ScholarshipWizardState) -> Unit,
    onFinishWizard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalDarajaPalette.current
    val totalSteps = state.totalSteps
    val step = state.currentStep.coerceIn(1, totalSteps)
    val animatedProgress by animateFloatAsState(
        targetValue = step.toFloat() / totalSteps.toFloat(),
        animationSpec = tween(durationMillis = 320),
        label = "scholarship_wizard_progress"
    )
    val percent = ((step * 100) / totalSteps).coerceIn(0, 100)
    val stepTitle = when (step) {
        1 -> "وضعيتك الجامعية ونوع البكالوريا"
        2 -> "الوضعية الشخصية"
        3 -> if (state.married) "مهنة الزوج / الزوجة" else "وضعية الوالدين"
        else -> "مهنة الوالدين"
    }
    val isLastStep = step >= totalSteps

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Dynamic Progress Card (3 steps if married/both_deceased, else 4 steps)
        GlassCard(cornerRadius = 22.dp, contentPadding = 16.dp, modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "الخطوة $step من $totalSteps — $stepTitle",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.ink,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.greenSoft
                    ) {
                        Text(
                            text = "$percent%",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.green,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = palette.green,
                    trackColor = palette.greenSoft,
                    strokeCap = StrokeCap.Round
                )
            }
        }

        AnimatedContent(
            targetState = step,
            transitionSpec = {
                fadeIn(tween(220)) togetherWith fadeOut(tween(160))
            },
            label = "scholarship_wizard_step"
        ) { current ->
            when (current) {
                1 -> StepOneUniversity(state = state, onUpdateState = onUpdateState)
                2 -> StepTwoPersonal(
                    state = state,
                    autoDetectedOver28 = autoDetectedOver28,
                    onUpdateState = onUpdateState
                )
                3 -> StepThreeFamily(state = state, onUpdateState = onUpdateState)
                else -> StepFourJobs(state = state, onUpdateState = onUpdateState)
            }
        }

        // Navigation Buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (step > 1) {
                OutlinedButton(
                    onClick = { onUpdateState(state.copy(currentStep = step - 1)) },
                    modifier = Modifier
                        .weight(0.42f)
                        .height(52.dp)
                        .testTag("scholarship_prev_step"),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, palette.border.copy(alpha = 0.55f))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = palette.ink,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "السابق",
                        color = palette.ink,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Button(
                onClick = {
                    if (!isLastStep) {
                        onUpdateState(state.copy(currentStep = step + 1))
                    } else {
                        onFinishWizard()
                    }
                },
                modifier = Modifier
                    .weight(if (step > 1) 0.58f else 1f)
                    .height(52.dp)
                    .testTag("scholarship_next_step"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.green,
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = if (isLastStep) "عرض ملفاتي المطلوبة" else "التالي",
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = if (isLastStep) Icons.Rounded.CheckCircle else Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun StepOneUniversity(
    state: ScholarshipWizardState,
    onUpdateState: (ScholarshipWizardState) -> Unit
) {
    val palette = LocalDarajaPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "اختر وضعيتك الجامعية الحالية:",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = palette.ink
        )
        StudentType.entries.forEach { type ->
            val (icon, tone) = when (type) {
                StudentType.NEW -> Icons.Rounded.School to BadgeTone.STUDENT_EMERALD
                StudentType.RETURNING -> Icons.Rounded.Refresh to BadgeTone.SOCIAL_BLUE
                StudentType.TRANSFER -> Icons.Rounded.SwapHoriz to BadgeTone.LEGAL_PURPLE
                StudentType.APPEAL -> Icons.Rounded.Gavel to BadgeTone.ALERT_RED
            }
            SelectableOptionCard(
                title = type.labelAr,
                subtitle = type.subtitleAr,
                icon = icon,
                tone = tone,
                selected = state.studentType == type,
                testTag = "scholarship_student_type_${type.code}",
                onClick = { onUpdateState(state.copy(studentType = type)) }
            )
        }

        if (state.studentType == StudentType.NEW) {
            GlassCard(cornerRadius = 20.dp, contentPadding = 14.dp, modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "نوع البكالوريا:",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.ink
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BacMode.entries.forEach { mode ->
                            CompactToggleChip(
                                label = mode.labelAr,
                                selected = state.bacMode == mode,
                                testTag = "scholarship_bac_mode_${mode.code}",
                                onClick = { onUpdateState(state.copy(bacMode = mode)) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (state.bacMode == BacMode.FREE) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "هل لديك تسجيل جامعي سابق؟",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = palette.ink
                        )
                        Text(
                            text = "إذا كان نعم، تُضاف شهادة توقيف المنحة السابقة تلقائياً.",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = palette.muted
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CompactToggleChip(
                                label = "لا",
                                selected = !state.priorUniReg,
                                testTag = "scholarship_prior_uni_no",
                                onClick = { onUpdateState(state.copy(priorUniReg = false)) },
                                modifier = Modifier.weight(1f)
                            )
                            CompactToggleChip(
                                label = "نعم",
                                selected = state.priorUniReg,
                                testTag = "scholarship_prior_uni_yes",
                                onClick = { onUpdateState(state.copy(priorUniReg = true)) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepTwoPersonal(
    state: ScholarshipWizardState,
    autoDetectedOver28: Boolean?,
    onUpdateState: (ScholarshipWizardState) -> Unit
) {
    val liveAlerts = ScholarshipDocumentEngine.buildAlerts(state)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (liveAlerts.isNotEmpty()) {
            ScholarshipAlertsBanner(alerts = liveAlerts)
        }

        BooleanQuestionCard(
            title = "الحالة العائلية للطالب",
            subtitle = "تحدد ما إذا كان الملف يعتمد على الوالدين أم الزوج(ة)",
            icon = Icons.Rounded.Favorite,
            tone = BadgeTone.LEGAL_PURPLE,
            falseLabel = "أعزب / عزباء",
            trueLabel = "متزوج / متزوجة",
            value = state.married,
            testTagPrefix = "scholarship_married",
            onChange = { onUpdateState(state.copy(married = it)) }
        )

        BooleanQuestionCard(
            title = "هل تجاوز عمرك 28 سنة؟",
            subtitle = if (autoDetectedOver28 != null && !state.over28UserTouched) {
                "تم التحديد تلقائياً من تاريخ ميلادك في PROGRES"
            } else {
                "عند تجاوز 28 سنة تُضاف شهادة عدم العمل وعدم الانتساب للطالب"
            },
            icon = Icons.Rounded.Badge,
            tone = BadgeTone.INCOME_AMBER,
            falseLabel = "لا (28 أو أقل)",
            trueLabel = "نعم (+28 سنة)",
            value = state.over28,
            testTagPrefix = "scholarship_over28",
            onChange = { onUpdateState(state.copy(over28 = it, over28UserTouched = true)) }
        )

        BooleanQuestionCard(
            title = "هل تعمل حالياً أو تستفيد من منحة البطالة (ANEM)؟",
            subtitle = "يشمل أي نشاط مأجور أو حر مسجل في CNAS / CASNOS",
            icon = Icons.Rounded.Work,
            tone = BadgeTone.ALERT_RED,
            falseLabel = "لا",
            trueLabel = "نعم",
            value = state.hasIncomeOrAnem,
            testTagPrefix = "scholarship_anem",
            onChange = { onUpdateState(state.copy(hasIncomeOrAnem = it)) }
        )

        BooleanQuestionCard(
            title = "هل وُلدت بالخارج (أو أحد والديك)؟",
            subtitle = "تُضاف شهادة الجنسية / شهادة الميلاد S12 تلقائياً",
            icon = Icons.Rounded.Public,
            tone = BadgeTone.TAX_TEAL,
            falseLabel = "لا، بالجزائر",
            trueLabel = "نعم، بالخارج",
            value = state.bornAbroad,
            testTagPrefix = "scholarship_abroad",
            onChange = { onUpdateState(state.copy(bornAbroad = it)) }
        )
    }
}

@Composable
private fun StepThreeFamily(
    state: ScholarshipWizardState,
    onUpdateState: (ScholarshipWizardState) -> Unit
) {
    val palette = LocalDarajaPalette.current

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (state.married) {
            Text(
                text = "بما أنك متزوج(ة)، اختر مهنة الزوج / الزوجة:",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = palette.ink
            )
            Text(
                text = "تُرفق شهادة الزواج مع وثائق دخل أو دراسة الزوج(ة) بدل الوالدين.",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = palette.muted
            )
            JobType.spouseJobs.forEach { job ->
                SelectableOptionCard(
                    title = job.labelAr,
                    subtitle = job.subtitleAr,
                    icon = jobIconFor(job),
                    tone = job.tone,
                    selected = state.spouseJob == job,
                    testTag = "scholarship_spouse_job_${job.code}",
                    onClick = { onUpdateState(state.copy(spouseJob = job)) }
                )
            }
        } else {
            Text(
                text = "حدد الوضعية العائلية للوالدين:",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = palette.ink
            )
            ParentsStatus.entries.forEach { status ->
                val (icon, tone, subtitle) = when (status) {
                    ParentsStatus.BOTH_ALIVE -> Triple(
                        Icons.Rounded.Groups,
                        BadgeTone.STUDENT_EMERALD,
                        "تُطلب وثائق دخل الأب والأم معاً"
                    )
                    ParentsStatus.DIVORCED -> Triple(
                        Icons.Rounded.Gavel,
                        BadgeTone.LEGAL_PURPLE,
                        "حكم الطلاق + وثائق دخل الولي الحاضن فقط"
                    )
                    ParentsStatus.FATHER_DECEASED -> Triple(
                        Icons.Rounded.Person,
                        BadgeTone.LEGAL_PURPLE,
                        "شهادة وفاة الأب + وثائق دخل الأم"
                    )
                    ParentsStatus.MOTHER_DECEASED -> Triple(
                        Icons.Rounded.Person,
                        BadgeTone.LEGAL_PURPLE,
                        "شهادة وفاة الأم + وثائق دخل الأب"
                    )
                    ParentsStatus.BOTH_DECEASED -> Triple(
                        Icons.Rounded.PersonOff,
                        BadgeTone.LEGAL_PURPLE,
                        "شهادتا الوفاة فقط — معفى من سقف الدخل"
                    )
                }
                SelectableOptionCard(
                    title = status.labelAr,
                    subtitle = subtitle,
                    icon = icon,
                    tone = tone,
                    selected = state.parentsStatus == status,
                    testTag = "scholarship_parents_${status.code}",
                    onClick = { onUpdateState(state.copy(parentsStatus = status)) }
                )
            }

            if (state.parentsStatus == ParentsStatus.DIVORCED) {
                GlassCard(cornerRadius = 20.dp, contentPadding = 14.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "الولي الحاضن في حكم الطلاق:",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.ink
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Custodian.entries.forEach { custodian ->
                                CompactToggleChip(
                                    label = custodian.labelAr,
                                    selected = state.custodian == custodian,
                                    testTag = "scholarship_custodian_${custodian.code}",
                                    onClick = { onUpdateState(state.copy(custodian = custodian)) },
                                    modifier = Modifier.weight(1f)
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
private fun StepFourJobs(
    state: ScholarshipWizardState,
    onUpdateState: (ScholarshipWizardState) -> Unit
) {
    val palette = LocalDarajaPalette.current

    if (state.married) {
        GlassCard(cornerRadius = 22.dp, contentPadding = 18.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TintedIconBadge(
                    icon = Icons.Rounded.CheckCircle,
                    tone = BadgeTone.STUDENT_EMERALD,
                    size = 44.dp
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "ملفك جاهز للتكوين",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.ink
                    )
                    Text(
                        text = "تم اختيار مهنة الزوج(ة): ${state.spouseJob.labelAr}. لا حاجة لتحديد مهنة الوالدين.",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = palette.muted
                    )
                }
            }
        }
        return
    }

    if (state.parentsStatus == ParentsStatus.BOTH_DECEASED) {
        GlassCard(cornerRadius = 22.dp, contentPadding = 18.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TintedIconBadge(
                    icon = Icons.Rounded.CheckCircle,
                    tone = BadgeTone.LEGAL_PURPLE,
                    size = 44.dp
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "ملفك جاهز للتكوين",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.ink
                    )
                    Text(
                        text = "رحم الله والديك. يُعفى الأيتام من الأبوين من شرط سقف الدخل ويُكتفى بشهادتي الوفاة.",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = palette.muted
                    )
                }
            }
        }
        return
    }

    val showFather = state.parentsStatus.isFatherAlive &&
        (state.parentsStatus != ParentsStatus.DIVORCED || state.custodian == Custodian.FATHER)
    val showMother = state.parentsStatus.isMotherAlive &&
        (state.parentsStatus != ParentsStatus.DIVORCED || state.custodian == Custodian.MOTHER)

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (state.parentsStatus == ParentsStatus.BOTH_ALIVE &&
            (state.fatherJob == JobType.MESRS || state.motherJob == JobType.MESRS)
        ) {
            val (fg, bg) = badgeColors(BadgeTone.LEGAL_PURPLE)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = bg,
                border = BorderStroke(1.dp, fg.copy(alpha = 0.25f))
            ) {
                Text(
                    text = "ملاحظة MESRS / ONOU: عند عمل أحد الوالدين في قطاع التعليم العالي، يكتفي موقع منحتي بشهادة عمل واحدة مشتركة ويعفيك من بقية وثائق دخل الوالدين.",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = fg,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        if (showFather) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "مهنة الأب:",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = palette.ink
                )
                JobType.parentJobs.forEach { job ->
                    SelectableOptionCard(
                        title = job.labelAr,
                        subtitle = job.subtitleAr,
                        icon = jobIconFor(job),
                        tone = job.tone,
                        selected = state.fatherJob == job,
                        testTag = "scholarship_father_job_${job.code}",
                        onClick = { onUpdateState(state.copy(fatherJob = job)) }
                    )
                }
            }
        }

        if (showMother) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "مهنة الأم:",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = palette.ink
                )
                JobType.parentJobs.forEach { job ->
                    SelectableOptionCard(
                        title = job.labelAr,
                        subtitle = job.subtitleAr,
                        icon = jobIconFor(job),
                        tone = job.tone,
                        selected = state.motherJob == job,
                        testTag = "scholarship_mother_job_${job.code}",
                        onClick = { onUpdateState(state.copy(motherJob = job)) }
                    )
                }
            }
        }
    }
}

@Composable
private fun BooleanQuestionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tone: BadgeTone,
    falseLabel: String,
    trueLabel: String,
    value: Boolean,
    testTagPrefix: String,
    onChange: (Boolean) -> Unit
) {
    val palette = LocalDarajaPalette.current
    GlassCard(cornerRadius = 20.dp, contentPadding = 14.dp, modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TintedIconBadge(icon = icon, tone = tone)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.ink
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = palette.muted
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CompactToggleChip(
                    label = falseLabel,
                    selected = !value,
                    testTag = "${testTagPrefix}_false",
                    onClick = { onChange(false) },
                    modifier = Modifier.weight(1f)
                )
                CompactToggleChip(
                    label = trueLabel,
                    selected = value,
                    testTag = "${testTagPrefix}_true",
                    onClick = { onChange(true) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SelectableOptionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tone: BadgeTone,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val palette = LocalDarajaPalette.current
    val shape = RoundedCornerShape(18.dp)
    val bgColor = if (selected) {
        if (palette.isDark) palette.greenSoft.copy(alpha = 0.90f) else palette.greenSoft.copy(alpha = 0.85f)
    } else {
        palette.surface
    }
    val borderColor = if (selected) palette.green else palette.border.copy(alpha = 0.35f)
    val borderWidth = if (selected) 1.5.dp else 1.dp
    val titleColor = if (selected && palette.isDark) Color(0xFFECFDF5) else palette.ink
    val subtitleColor = when {
        selected && palette.isDark -> Color(0xFFD1FAE5)
        selected -> palette.ink.copy(alpha = 0.82f)
        else -> palette.muted
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(shape)
            .background(bgColor)
            .border(borderWidth, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TintedIconBadge(icon = icon, tone = tone)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold
                ),
                color = titleColor
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = subtitleColor
            )
        }
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(if (selected) palette.green else Color.Transparent)
                .border(
                    width = 1.5.dp,
                    color = if (selected) palette.green else palette.border.copy(alpha = 0.6f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun CompactToggleChip(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalDarajaPalette.current
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(if (selected) palette.green else palette.surface2)
            .border(
                width = 1.dp,
                color = if (selected) palette.green else palette.border.copy(alpha = 0.4f),
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
            ),
            color = if (selected) Color.White else palette.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
