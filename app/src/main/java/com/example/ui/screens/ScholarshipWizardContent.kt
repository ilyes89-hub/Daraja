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
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonOff
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import com.example.scholarship.BacType
import com.example.scholarship.MaritalStatus
import com.example.scholarship.ParentProfession
import com.example.scholarship.ParentsStatus
import com.example.scholarship.ScholarshipWizardState
import com.example.scholarship.UniversityStatus
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalDarajaPalette

@Composable
fun ScholarshipWizardContent(
    state: ScholarshipWizardState,
    onUpdateState: (ScholarshipWizardState) -> Unit,
    onFinishWizard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalDarajaPalette.current
    val step = state.currentStep.coerceIn(1, 4)
    val targetProgress = step / 4f
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 320),
        label = "scholarship_wizard_progress"
    )
    val percentText = "${step * 25}%"

    val stepTitle = when (step) {
        1 -> "وضعيتك الجامعية ونوع البكالوريا"
        2 -> "الوضع الشخصي"
        3 -> "وضعية الوالدين"
        else -> "مهنة الوالدين"
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Progress Bar Card (25% -> 50% -> 75% -> 100%)
        GlassCard(cornerRadius = 22.dp, contentPadding = 16.dp, modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "الخطوة $step من 4 — $stepTitle",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.ink,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = percentText,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.green,
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(palette.greenSoft)
                            .padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }

                LinearProgressIndicator(
                    progress = { animatedProgress },
                    color = palette.green,
                    trackColor = palette.surface2,
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(99.dp))
                )
            }
        }

        AnimatedContent(
            targetState = step,
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
            label = "scholarship_wizard_step_anim"
        ) { currentStep ->
            when (currentStep) {
                1 -> WizardStep1University(state = state, onUpdateState = onUpdateState)
                2 -> WizardStep2Personal(state = state, onUpdateState = onUpdateState)
                3 -> WizardStep3ParentsStatus(state = state, onUpdateState = onUpdateState)
                else -> WizardStep4ParentsProfession(state = state, onUpdateState = onUpdateState)
            }
        }

        // Bottom Navigation Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (step > 1) {
                OutlinedButton(
                    onClick = { onUpdateState(state.copy(currentStep = step - 1)) },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, palette.border),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = palette.surface,
                        contentColor = palette.ink
                    ),
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("scholarship_wizard_prev")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("السابق", fontWeight = FontWeight.Bold)
                }
            }

            Button(
                onClick = {
                    if (step < 4) {
                        onUpdateState(state.copy(currentStep = step + 1))
                    } else {
                        onFinishWizard()
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.green,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .testTag(if (step < 4) "scholarship_wizard_next" else "scholarship_wizard_finish")
            ) {
                if (step < 4) {
                    Text("التالي", fontWeight = FontWeight.ExtraBold)
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("عرض ملفاتي المطلوبة", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun WizardStep1University(
    state: ScholarshipWizardState,
    onUpdateState: (ScholarshipWizardState) -> Unit
) {
    val palette = LocalDarajaPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "ما هي وضعيتك الجامعية الحالية؟",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = palette.ink
        )
        UniversityStatus.entries.forEach { option ->
            val icon = when (option) {
                UniversityStatus.NEW_BAC -> Icons.Rounded.School
                UniversityStatus.RETURNING -> Icons.Rounded.Badge
                UniversityStatus.TRANSFER -> Icons.Rounded.SwapHoriz
                UniversityStatus.RECOURS -> Icons.Rounded.Gavel
            }
            SelectableOptionCard(
                icon = icon,
                title = option.labelAr,
                subtitle = option.subtitleAr,
                selected = state.universityStatus == option,
                onClick = { onUpdateState(state.copy(universityStatus = option)) },
                testTag = "scholarship_status_${option.code}"
            )
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "نوع البكالوريا",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = palette.ink
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BacType.entries.forEach { bac ->
                CompactChoiceChip(
                    label = bac.labelAr,
                    selected = state.bacType == bac,
                    onClick = { onUpdateState(state.copy(bacType = bac)) },
                    modifier = Modifier.weight(1f),
                    testTag = "scholarship_bac_${bac.code}"
                )
            }
        }
    }
}

@Composable
private fun WizardStep2Personal(
    state: ScholarshipWizardState,
    onUpdateState: (ScholarshipWizardState) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        GlassCard(cornerRadius = 22.dp, contentPadding = 16.dp, modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "الحالة الاجتماعية",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = LocalDarajaPalette.current.ink
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MaritalStatus.entries.forEach { status ->
                        CompactChoiceChip(
                            label = status.labelAr,
                            selected = state.maritalStatus == status,
                            onClick = { onUpdateState(state.copy(maritalStatus = status)) },
                            modifier = Modifier.weight(1f),
                            testTag = "scholarship_marital_${status.code}"
                        )
                    }
                }
            }
        }

        YesNoQuestionCard(
            question = "هل عمرك فوق 28 سنة؟",
            value = state.over28Years,
            onChange = { onUpdateState(state.copy(over28Years = it)) },
            testTagPrefix = "scholarship_over28"
        )
        YesNoQuestionCard(
            question = "هل لديك عمل مأجور أو منحة البطالة (ANEM)؟",
            value = state.hasSalaryOrAnem,
            onChange = { onUpdateState(state.copy(hasSalaryOrAnem = it)) },
            testTagPrefix = "scholarship_anem"
        )
        YesNoQuestionCard(
            question = "هل أنت أو أحد والديك مولود بالخارج؟",
            value = state.bornAbroadOrParent,
            onChange = { onUpdateState(state.copy(bornAbroadOrParent = it)) },
            testTagPrefix = "scholarship_abroad"
        )
    }
}

@Composable
private fun WizardStep3ParentsStatus(
    state: ScholarshipWizardState,
    onUpdateState: (ScholarshipWizardState) -> Unit
) {
    val palette = LocalDarajaPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "اختر وضعية الوالدين",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = palette.ink
        )
        ParentsStatus.entries.forEach { option ->
            val icon = when (option) {
                ParentsStatus.BOTH_ALIVE_MARRIED -> Icons.Rounded.Groups
                ParentsStatus.DIVORCED -> Icons.Rounded.Gavel
                ParentsStatus.FATHER_DECEASED,
                ParentsStatus.MOTHER_DECEASED,
                ParentsStatus.BOTH_DECEASED -> Icons.Rounded.PersonOff
            }
            SelectableOptionCard(
                icon = icon,
                title = option.labelAr,
                subtitle = null,
                selected = state.parentsStatus == option,
                onClick = { onUpdateState(state.copy(parentsStatus = option)) },
                testTag = "scholarship_parents_${option.code}"
            )
        }
    }
}

@Composable
private fun WizardStep4ParentsProfession(
    state: ScholarshipWizardState,
    onUpdateState: (ScholarshipWizardState) -> Unit
) {
    val palette = LocalDarajaPalette.current
    val showFather = state.parentsStatus.isFatherAlive
    val showMother = state.parentsStatus.isMotherAlive

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (!showFather && !showMother) {
            GlassCard(cornerRadius = 22.dp, contentPadding = 18.dp, modifier = Modifier.fillMaxWidth()) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(palette.greenSoft)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = palette.green,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Text(
                        text = "رحم الله والديك",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.ink
                    )
                    Text(
                        text = "لا يتطلب إدخال مهنة الوالدين؛ سنطلب شهادتي الوفاة فقط ضمن ملفاتك المطلوبة.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted
                    )
                }
            }
            return
        }

        if (showFather) {
            Text(
                text = "مهنة الأب",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = palette.ink
            )
            ParentProfession.entries.forEach { prof ->
                SelectableOptionCard(
                    icon = professionIcon(prof),
                    title = prof.labelAr,
                    subtitle = prof.subtitleAr,
                    selected = state.fatherProfession == prof,
                    onClick = { onUpdateState(state.copy(fatherProfession = prof)) },
                    testTag = "scholarship_father_prof_${prof.code}"
                )
            }
        }

        if (showMother) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "مهنة الأم",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = palette.ink
            )
            ParentProfession.entries.forEach { prof ->
                SelectableOptionCard(
                    icon = professionIcon(prof),
                    title = prof.labelAr,
                    subtitle = prof.subtitleAr,
                    selected = state.motherProfession == prof,
                    onClick = { onUpdateState(state.copy(motherProfession = prof)) },
                    testTag = "scholarship_mother_prof_${prof.code}"
                )
            }
        }
    }
}

private fun professionIcon(prof: ParentProfession): ImageVector = when (prof) {
    ParentProfession.SALARIED -> Icons.Rounded.Work
    ParentProfession.MERCHANT_CRAFT -> Icons.Rounded.Storefront
    ParentProfession.RETIRED -> Icons.Rounded.Elderly
    ParentProfession.UNEMPLOYED -> Icons.Rounded.Home
    ParentProfession.HIGHER_ED_STAFF -> Icons.Rounded.AccountBalance
    ParentProfession.FARMER -> Icons.Rounded.Agriculture
    ParentProfession.ABROAD_RESIDENT -> Icons.Rounded.FlightTakeoff
}

@Composable
private fun YesNoQuestionCard(
    question: String,
    value: Boolean,
    onChange: (Boolean) -> Unit,
    testTagPrefix: String
) {
    val palette = LocalDarajaPalette.current
    GlassCard(cornerRadius = 22.dp, contentPadding = 16.dp, modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = question,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.ink
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CompactChoiceChip(
                    label = "لا",
                    selected = !value,
                    onClick = { onChange(false) },
                    modifier = Modifier.weight(1f),
                    testTag = "${testTagPrefix}_no"
                )
                CompactChoiceChip(
                    label = "نعم",
                    selected = value,
                    onClick = { onChange(true) },
                    modifier = Modifier.weight(1f),
                    testTag = "${testTagPrefix}_yes"
                )
            }
        }
    }
}

@Composable
private fun CompactChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalDarajaPalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .height(50.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(if (selected) palette.green else palette.surface2)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) palette.green else palette.border,
                shape = RoundedCornerShape(15.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp)
            .testTag(testTag)
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
            ),
            color = if (selected) Color.White else palette.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SelectableOptionCard(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val palette = LocalDarajaPalette.current
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) palette.greenSoft else palette.surface)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) palette.green else palette.border,
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(if (selected) palette.green else palette.surface2)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) Color.White else palette.green,
                modifier = Modifier.size(21.dp)
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold
                ),
                color = palette.ink
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = palette.muted
                )
            }
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(if (selected) palette.green else Color.Transparent)
                .border(
                    width = 1.5.dp,
                    color = if (selected) palette.green else palette.border,
                    shape = CircleShape
                )
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}
