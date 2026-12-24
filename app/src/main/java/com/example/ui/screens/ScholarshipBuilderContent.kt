package com.example.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.i18n.BidiText
import com.example.scholarship.BadgeTone
import com.example.scholarship.CapturedPage
import com.example.scholarship.DocItemSpec
import com.example.scholarship.DocPdfBundle
import com.example.scholarship.PdfSizePreset
import com.example.scholarship.ScholarshipAlert
import com.example.scholarship.ScholarshipWizardState
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalDarajaPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun ScholarshipBuilderContent(
    wizardState: ScholarshipWizardState,
    alerts: List<ScholarshipAlert>,
    requiredGroups: List<DocPdfBundle>,
    optionalGroups: List<DocPdfBundle>,
    pagesByItem: Map<String, List<CapturedPage>>,
    expandedHelpItemId: String?,
    thumbnailRevision: Int,
    isBatchConverting: Boolean,
    onToggleHelp: (String) -> Unit,
    onOpenOfficialUrl: (String) -> Unit,
    onRequestAttach: (DocItemSpec) -> Unit,
    onRotatePage: (String, Int) -> Unit,
    onDeletePage: (String, Int) -> Unit,
    onSelectPreset: (PdfSizePreset) -> Unit,
    onToggleEnhance: () -> Unit,
    onRequestClearAll: () -> Unit,
    onExportAll: () -> Unit
) {
    val palette = LocalDarajaPalette.current

    val requiredItems = remember(requiredGroups) {
        requiredGroups.flatMap { g -> g.items.filter { it.required } }
    }
    val requiredTotal = requiredItems.size
    val requiredDone = requiredItems.count { pagesByItem[it.id].orEmpty().isNotEmpty() }
    val progressRatio = if (requiredTotal == 0) 1f else requiredDone.toFloat() / requiredTotal.toFloat()
    val animatedProgress by animateFloatAsState(
        targetValue = progressRatio,
        animationSpec = tween(durationMillis = 280),
        label = "scholarship_builder_progress"
    )
    val progressPct = (progressRatio * 100f).toInt().coerceIn(0, 100)

    val optionalHasAnyPhoto = optionalGroups.any { g ->
        g.items.any { pagesByItem[it.id].orEmpty().isNotEmpty() }
    }
    var optionalExpanded by remember { mutableStateOf(optionalHasAnyPhoto) }
    LaunchedEffect(optionalHasAnyPhoto) {
        if (optionalHasAnyPhoto) optionalExpanded = true
    }

    val totalPages = remember(pagesByItem) { pagesByItem.values.sumOf { it.size } }
    val allRequiredReady = requiredDone >= requiredTotal
    val exportPdfCount = remember(requiredGroups, optionalGroups, pagesByItem) {
        requiredGroups.count { b -> b.items.any { pagesByItem[it.id].orEmpty().isNotEmpty() } } +
            optionalGroups.count { b -> b.items.any { pagesByItem[it.id].orEmpty().isNotEmpty() } }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Compact Progress Bar Card
        GlassCard(cornerRadius = 20.dp, contentPadding = 14.dp, modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "اكتملت $requiredDone من $requiredTotal وثائق أساسية • اضغط ؟ لمصدر كل وثيقة",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.ink,
                        modifier = Modifier.weight(1f),
                        maxLines = 2
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "$progressPct%",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.green
                    )
                }
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = palette.green,
                    trackColor = palette.greenSoft,
                    strokeCap = StrokeCap.Round
                )
            }
        }

        // Contextual Alerts (only when triggered)
        if (alerts.isNotEmpty()) {
            ScholarshipAlertsBanner(alerts = alerts)
        }

        // Section 1: Numbered REQUIRED PDF Cards (1, 2, 3...)
        requiredGroups.forEachIndexed { index, bundle ->
            if (bundle.items.size == 1) {
                SinglePdfCard(
                    number = index + 1,
                    bundle = bundle,
                    item = bundle.items.first(),
                    pages = pagesByItem[bundle.items.first().id].orEmpty(),
                    enhancePreview = wizardState.enhanceScan,
                    isHelpExpanded = expandedHelpItemId == bundle.items.first().id,
                    thumbnailRevision = thumbnailRevision,
                    onToggleHelp = { onToggleHelp(bundle.items.first().id) },
                    onOpenOfficialUrl = onOpenOfficialUrl,
                    onRequestAttach = { onRequestAttach(bundle.items.first()) },
                    onRotatePage = { idx -> onRotatePage(bundle.items.first().id, idx) },
                    onDeletePage = { idx -> onDeletePage(bundle.items.first().id, idx) }
                )
            } else {
                BundledPdfCard(
                    number = index + 1,
                    bundle = bundle,
                    pagesByItem = pagesByItem,
                    enhancePreview = wizardState.enhanceScan,
                    expandedHelpItemId = expandedHelpItemId,
                    thumbnailRevision = thumbnailRevision,
                    onToggleHelp = onToggleHelp,
                    onOpenOfficialUrl = onOpenOfficialUrl,
                    onRequestAttach = onRequestAttach,
                    onRotatePage = onRotatePage,
                    onDeletePage = onDeletePage
                )
            }
        }

        // Section 2: Collapsed Optional Drawer
        if (optionalGroups.isNotEmpty()) {
            GlassCard(cornerRadius = 20.dp, contentPadding = 0.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 54.dp)
                            .clickable { optionalExpanded = !optionalExpanded }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                            .testTag("scholarship_optional_drawer_toggle"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TintedIconBadge(
                            icon = Icons.Rounded.FolderOpen,
                            tone = BadgeTone.SOCIAL_BLUE,
                            size = 34.dp,
                            cornerRadius = 10.dp
                        )
                        Text(
                            text = "وثائق اختيارية (${optionalGroups.size})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.ink,
                            modifier = Modifier.weight(1f)
                        )
                        if (optionalHasAnyPhoto) {
                            StatusPill("مرفق", BadgeTone.STUDENT_EMERALD)
                        }
                        Icon(
                            imageVector = if (optionalExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (optionalExpanded) "إخفاء الوثائق الاختيارية" else "عرض الوثائق الاختيارية",
                            tint = palette.muted
                        )
                    }

                    AnimatedVisibility(visible = optionalExpanded) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp)
                                .padding(bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            optionalGroups.forEach { optBundle ->
                                OptionalPdfSubCard(
                                    bundle = optBundle,
                                    item = optBundle.items.first(),
                                    pages = pagesByItem[optBundle.items.first().id].orEmpty(),
                                    enhancePreview = wizardState.enhanceScan,
                                    isHelpExpanded = expandedHelpItemId == optBundle.items.first().id,
                                    thumbnailRevision = thumbnailRevision,
                                    onToggleHelp = { onToggleHelp(optBundle.items.first().id) },
                                    onOpenOfficialUrl = onOpenOfficialUrl,
                                    onRequestAttach = { onRequestAttach(optBundle.items.first()) },
                                    onRotatePage = { idx -> onRotatePage(optBundle.items.first().id, idx) },
                                    onDeletePage = { idx -> onDeletePage(optBundle.items.first().id, idx) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom Toolbar: <= 1 MB / <= 2 MB + Enhance Toggle + Clear
        GlassCard(cornerRadius = 20.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Compact Size Toggle Pills
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.surface2)
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        PresetMiniPill(
                            label = "≤ 1 MB",
                            selected = wizardState.pdfPreset == PdfSizePreset.ONE_MB,
                            testTag = "scholarship_preset_1mb",
                            onClick = { onSelectPreset(PdfSizePreset.ONE_MB) }
                        )
                        PresetMiniPill(
                            label = "≤ 2 MB",
                            selected = wizardState.pdfPreset == PdfSizePreset.TWO_MB,
                            testTag = "scholarship_preset_2mb",
                            onClick = { onSelectPreset(PdfSizePreset.TWO_MB) }
                        )
                    }

                    // Enhance Clarity Toggle
                    val enhanceBg = if (wizardState.enhanceScan) palette.greenSoft else palette.surface2
                    val enhanceBorder = if (wizardState.enhanceScan) palette.green else palette.border.copy(alpha = 0.4f)
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(enhanceBg)
                            .border(1.dp, enhanceBorder, RoundedCornerShape(12.dp))
                            .clickable(onClick = onToggleEnhance)
                            .padding(horizontal = 10.dp)
                            .testTag("scholarship_enhance_toggle"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoFixHigh,
                            contentDescription = null,
                            tint = if (wizardState.enhanceScan) palette.green else palette.muted,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "تحسين الوضوح",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (wizardState.enhanceScan) palette.green else palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (totalPages > 0) {
                        IconButton(
                            onClick = onRequestClearAll,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(badgeColors(BadgeTone.ALERT_RED).second)
                                .testTag("scholarship_clear_all")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "مسح الكل",
                                tint = badgeColors(BadgeTone.ALERT_RED).first
                            )
                        }
                    }
                }

                // Full-width Primary Export Button
                Button(
                    onClick = onExportAll,
                    enabled = allRequiredReady && !isBatchConverting && exportPdfCount > 0,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("scholarship_export_all"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.green,
                        contentColor = Color.White,
                        disabledContainerColor = palette.surface2,
                        disabledContentColor = palette.muted
                    )
                ) {
                    if (isBatchConverting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("جاري إنشاء ملفات PDF...", fontWeight = FontWeight.ExtraBold)
                    } else if (!allRequiredReady) {
                        Text(
                            text = "أكمل الوثائق الأساسية ($requiredDone/$requiredTotal)",
                            fontWeight = FontWeight.ExtraBold
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.PictureAsPdf,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "إنشاء وحفظ $exportPdfCount ملفات PDF",
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PresetMiniPill(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val palette = LocalDarajaPalette.current
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 42.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) palette.green else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = BidiText.ltr(label),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = if (selected) Color.White else palette.muted,
            maxLines = 1
        )
    }
}

@Composable
private fun NumberBadge(
    number: Int,
    done: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = LocalDarajaPalette.current
    val (doneFg, doneBg) = badgeColors(BadgeTone.STUDENT_EMERALD)
    Box(
        modifier = modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(if (done) doneBg else palette.greenSoft),
        contentAlignment = Alignment.Center
    ) {
        if (done) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "مكتمل",
                tint = doneFg,
                modifier = Modifier.size(16.dp)
            )
        } else {
            Text(
                text = "$number",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = palette.green
            )
        }
    }
}

@Composable
private fun AttachPill(
    count: Int,
    testTag: String,
    onClick: () -> Unit
) {
    val palette = LocalDarajaPalette.current
    val done = count > 0
    val (doneFg, doneBg) = badgeColors(BadgeTone.STUDENT_EMERALD)
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 38.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(if (done) doneBg else palette.green)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        if (done) {
            Text(
                text = "$count ✓",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = doneFg
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = "إرفاق",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = Color.White
            )
        }
    }
}

@Composable
private fun SinglePdfCard(
    number: Int,
    bundle: DocPdfBundle,
    item: DocItemSpec,
    pages: List<CapturedPage>,
    enhancePreview: Boolean,
    isHelpExpanded: Boolean,
    thumbnailRevision: Int,
    onToggleHelp: () -> Unit,
    onOpenOfficialUrl: (String) -> Unit,
    onRequestAttach: () -> Unit,
    onRotatePage: (Int) -> Unit,
    onDeletePage: (Int) -> Unit
) {
    val palette = LocalDarajaPalette.current
    val done = pages.isNotEmpty()

    GlassCard(cornerRadius = 20.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NumberBadge(number = number, done = done)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = item.titleAr,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = BidiText.ltr(bundle.pdfFileName),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = palette.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onToggleHelp,
                    modifier = Modifier.testTag("scholarship_help_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.HelpOutline,
                        contentDescription = "مصدر الوثيقة",
                        tint = if (isHelpExpanded) badgeColors(BadgeTone.SOCIAL_BLUE).first else palette.muted,
                        modifier = Modifier.size(20.dp)
                    )
                }
                AttachPill(
                    count = pages.size,
                    testTag = "scholarship_attach_${item.id}",
                    onClick = onRequestAttach
                )
            }

            InlineSourceDrawer(
                visible = isHelpExpanded,
                item = item,
                onOpenOfficialUrl = onOpenOfficialUrl
            )

            if (pages.isNotEmpty()) {
                BuilderThumbnailStrip(
                    pages = pages,
                    enhancePreview = enhancePreview,
                    revision = thumbnailRevision,
                    onRotatePage = onRotatePage,
                    onDeletePage = onDeletePage
                )
            }
        }
    }
}

@Composable
private fun BundledPdfCard(
    number: Int,
    bundle: DocPdfBundle,
    pagesByItem: Map<String, List<CapturedPage>>,
    enhancePreview: Boolean,
    expandedHelpItemId: String?,
    thumbnailRevision: Int,
    onToggleHelp: (String) -> Unit,
    onOpenOfficialUrl: (String) -> Unit,
    onRequestAttach: (DocItemSpec) -> Unit,
    onRotatePage: (String, Int) -> Unit,
    onDeletePage: (String, Int) -> Unit
) {
    val palette = LocalDarajaPalette.current
    val reqItems = bundle.items.filter { it.required }
    val reqTotal = reqItems.size
    val reqDone = reqItems.count { pagesByItem[it.id].orEmpty().isNotEmpty() }
    val allReqDone = reqDone >= reqTotal

    GlassCard(cornerRadius = 20.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NumberBadge(number = number, done = allReqDone)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = bundle.titleAr,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${BidiText.ltr(bundle.pdfFileName)} • ملف PDF واحد",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = palette.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusPill(
                    label = if (allReqDone) "جاهز ✓" else "$reqDone/$reqTotal",
                    tone = if (allReqDone) BadgeTone.STUDENT_EMERALD else BadgeTone.INCOME_AMBER
                )
            }

            HorizontalDivider(color = palette.border.copy(alpha = 0.25f))

            bundle.items.forEachIndexed { idx, item ->
                val itemPages = pagesByItem[item.id].orEmpty()
                val hasPages = itemPages.isNotEmpty()
                if (idx > 0) {
                    HorizontalDivider(color = palette.border.copy(alpha = 0.16f))
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        hasPages -> badgeColors(BadgeTone.STUDENT_EMERALD).first
                                        item.required -> badgeColors(BadgeTone.ALERT_RED).first.copy(alpha = 0.7f)
                                        else -> palette.muted.copy(alpha = 0.45f)
                                    }
                                )
                        )
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = item.titleAr,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.ink,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (!item.required) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = palette.surface2
                                ) {
                                    Text(
                                        text = "اختياري",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.muted,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = { onToggleHelp(item.id) },
                            modifier = Modifier.testTag("scholarship_help_${item.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.HelpOutline,
                                contentDescription = "مصدر الوثيقة",
                                tint = if (expandedHelpItemId == item.id) badgeColors(BadgeTone.SOCIAL_BLUE).first else palette.muted,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        AttachPill(
                            count = itemPages.size,
                            testTag = "scholarship_attach_${item.id}",
                            onClick = { onRequestAttach(item) }
                        )
                    }

                    InlineSourceDrawer(
                        visible = expandedHelpItemId == item.id,
                        item = item,
                        onOpenOfficialUrl = onOpenOfficialUrl
                    )

                    if (hasPages) {
                        BuilderThumbnailStrip(
                            pages = itemPages,
                            enhancePreview = enhancePreview,
                            revision = thumbnailRevision,
                            onRotatePage = { pageIdx -> onRotatePage(item.id, pageIdx) },
                            onDeletePage = { pageIdx -> onDeletePage(item.id, pageIdx) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OptionalPdfSubCard(
    bundle: DocPdfBundle,
    item: DocItemSpec,
    pages: List<CapturedPage>,
    enhancePreview: Boolean,
    isHelpExpanded: Boolean,
    thumbnailRevision: Int,
    onToggleHelp: () -> Unit,
    onOpenOfficialUrl: (String) -> Unit,
    onRequestAttach: () -> Unit,
    onRotatePage: (Int) -> Unit,
    onDeletePage: (Int) -> Unit
) {
    val palette = LocalDarajaPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(palette.surface2.copy(alpha = 0.72f))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.titleAr,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = palette.ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = BidiText.ltr(bundle.pdfFileName),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = palette.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onToggleHelp,
                modifier = Modifier.testTag("scholarship_help_${item.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.HelpOutline,
                    contentDescription = "مصدر الوثيقة",
                    tint = if (isHelpExpanded) badgeColors(BadgeTone.SOCIAL_BLUE).first else palette.muted,
                    modifier = Modifier.size(19.dp)
                )
            }
            AttachPill(
                count = pages.size,
                testTag = "scholarship_attach_${item.id}",
                onClick = onRequestAttach
            )
        }

        InlineSourceDrawer(
            visible = isHelpExpanded,
            item = item,
            onOpenOfficialUrl = onOpenOfficialUrl
        )

        if (pages.isNotEmpty()) {
            BuilderThumbnailStrip(
                pages = pages,
                enhancePreview = enhancePreview,
                revision = thumbnailRevision,
                onRotatePage = onRotatePage,
                onDeletePage = onDeletePage
            )
        }
    }
}

@Composable
private fun InlineSourceDrawer(
    visible: Boolean,
    item: DocItemSpec,
    onOpenOfficialUrl: (String) -> Unit
) {
    val (helpFg, helpBg) = badgeColors(BadgeTone.SOCIAL_BLUE)
    AnimatedVisibility(visible = visible) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = helpBg,
            border = BorderStroke(1.dp, helpFg.copy(alpha = 0.25f))
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "المصدر: ${item.sourceHelp.labelAr}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = helpFg
                )
                Text(
                    text = item.sourceHelp.descriptionAr,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = helpFg.copy(alpha = 0.92f)
                )
                val url = item.sourceHelp.url
                if (!url.isNullOrBlank()) {
                    OutlinedButton(
                        onClick = { onOpenOfficialUrl(url) },
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .testTag("scholarship_link_${item.id}"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, helpFg.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = item.sourceHelp.urlLabelAr ?: "فتح الموقع الرسمي",
                            color = helpFg,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = helpFg,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BuilderThumbnailStrip(
    pages: List<CapturedPage>,
    enhancePreview: Boolean,
    revision: Int,
    onRotatePage: (Int) -> Unit,
    onDeletePage: (Int) -> Unit
) {
    val palette = LocalDarajaPalette.current
    val enhanceFilter = remember(enhancePreview) {
        if (enhancePreview) {
            val contrast = 1.18f
            val brightness = 1.05f
            val scale = contrast * brightness
            val translate = (-0.5f * contrast + 0.5f) * 255f
            ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        scale, 0f, 0f, 0f, translate,
                        0f, scale, 0f, 0f, translate,
                        0f, 0f, scale, 0f, translate,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        } else null
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        pages.forEachIndexed { idx, page ->
            val bitmap by produceState<android.graphics.Bitmap?>(initialValue = null, page.path, revision) {
                value = withContext(Dispatchers.IO) {
                    runCatching {
                        val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                        BitmapFactory.decodeFile(page.path, opts)
                    }.getOrNull()
                }
            }

            Column(
                modifier = Modifier
                    .width(96.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.surface2)
                    .border(1.dp, palette.border.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(78.dp)
                        .background(palette.bgTint)
                ) {
                    val bmp = bitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "صفحة ${idx + 1}",
                            contentScale = ContentScale.Crop,
                            colorFilter = enhanceFilter,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(4.dp),
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.65f)
                    ) {
                        Text(
                            text = "${idx + 1}",
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    IconButton(
                        onClick = { onRotatePage(idx) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RotateRight,
                            contentDescription = "تدوير 90 درجة",
                            tint = palette.ink,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    IconButton(
                        onClick = { onDeletePage(idx) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "حذف الصفحة",
                            tint = badgeColors(BadgeTone.ALERT_RED).first,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
