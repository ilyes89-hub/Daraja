package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.i18n.BidiText
import com.example.scholarship.BadgeTone
import com.example.scholarship.GeneratedScholarshipPdf
import com.example.scholarship.ScholarshipContentData
import com.example.scholarship.ScholarshipDocumentEngine
import com.example.scholarship.ScholarshipStore
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalDarajaPalette

@Composable
fun ScholarshipDoneContent(
    pdfs: List<GeneratedScholarshipPdf>,
    onOpenInAppPortal: () -> Unit,
    onOpenEminha: () -> Unit,
    onOpenGuide: () -> Unit,
    onPreviewPdf: (GeneratedScholarshipPdf) -> Unit,
    onSharePdf: (GeneratedScholarshipPdf) -> Unit,
    onShareAll: () -> Unit
) {
    val palette = LocalDarajaPalette.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Highlight Ready Card
        GlassCard(cornerRadius = 24.dp, contentPadding = 18.dp, modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TintedIconBadge(
                        icon = Icons.Rounded.CheckCircle,
                        tone = BadgeTone.STUDENT_EMERALD,
                        size = 46.dp,
                        cornerRadius = 14.dp
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "ارفع ملفاتك الآن على موقع منحتي",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.ink
                        )
                        Text(
                            text = "تم حفظ ${pdfs.size} ملفات PDF منفصلة (بدون ZIP). افتح تبويب Mes documents وارفع كل ملف في خانته المطابقة.",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = palette.muted
                        )
                    }
                }

                // Folder Chip
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.surface2
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Folder,
                            contentDescription = null,
                            tint = palette.green,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = BidiText.ltr(ScholarshipDocumentEngine.EXPORT_FOLDER_DISPLAY),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.ink
                        )
                    }
                }

                // Dual-Option Submission Flow
                // Option 1 (Primary): In-App Wrapped Portal
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenInAppPortal)
                        .testTag("scholarship_open_in_app_portal"),
                    shape = RoundedCornerShape(16.dp),
                    color = palette.green
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(Color.White.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhoneAndroid,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "مواصلة الرفع داخل التطبيق",
                                color = Color.White,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                            )
                            Text(
                                text = "بوابة منحتي المغلّفة • مع دليل الخانات ونسخ رقم التسجيل",
                                color = Color.White.copy(alpha = 0.88f),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium)
                            )
                        }
                    }
                }

                // Option 2 (Secondary): Direct Official Browser
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenEminha)
                        .testTag("scholarship_open_eminha"),
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, palette.border.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TintedIconBadge(
                            icon = Icons.Rounded.Language,
                            tone = BadgeTone.SOCIAL_BLUE,
                            size = 38.dp,
                            cornerRadius = 11.dp
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "التوجه مباشرة لموقع المنحة الرسمي",
                                color = palette.ink,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold)
                            )
                            Text(
                                text = "${BidiText.ltr("progres.mesrs.dz/eminha")} في المتصفح الخارجي",
                                color = palette.muted,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium)
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = palette.muted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                OutlinedButton(
                    onClick = onOpenGuide,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("scholarship_open_guide_done"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, palette.border.copy(alpha = 0.55f))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                        contentDescription = null,
                        tint = palette.green,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "شرح بالصور لكيفية استعمال موقع منحتي (9 خطوات)",
                        color = palette.ink,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Generated PDFs List
        pdfs.forEach { pdf ->
            val sizeLabel = ScholarshipStore.formatFileSize(pdf.fileSizeBytes)
            GlassCard(cornerRadius = 20.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TintedIconBadge(
                            icon = Icons.Rounded.PictureAsPdf,
                            tone = BadgeTone.STUDENT_EMERALD,
                            size = 38.dp,
                            cornerRadius = 11.dp
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = BidiText.ltr(pdf.pdfFileName),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = palette.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "خانة: ${BidiText.ltr(pdf.slotLabelFr)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = palette.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${pdf.pageCount} صفحة • $sizeLabel",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (pdf.exceededTarget) {
                                    badgeColors(BadgeTone.INCOME_AMBER).first
                                } else {
                                    palette.green
                                }
                            )
                        }
                        IconButton(
                            onClick = { onPreviewPdf(pdf) },
                            modifier = Modifier.testTag("scholarship_preview_${pdf.bundleId}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Visibility,
                                contentDescription = "معاينة PDF",
                                tint = palette.ink
                            )
                        }
                        OutlinedButton(
                            onClick = { onSharePdf(pdf) },
                            modifier = Modifier
                                .height(42.dp)
                                .testTag("scholarship_share_${pdf.bundleId}"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, palette.green.copy(alpha = 0.45f))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = null,
                                tint = palette.green,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("مشاركة", color = palette.green, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (pdf.exceededTarget) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = badgeColors(BadgeTone.INCOME_AMBER).second
                        ) {
                            Text(
                                text = "تنبيه: تجاوز هذا الملف الحجم المستهدف قليلاً، قلل الصور وأعد التوليد إن لزم.",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = badgeColors(BadgeTone.INCOME_AMBER).first,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        if (pdfs.isNotEmpty()) {
            Button(
                onClick = onShareAll,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("scholarship_share_all"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.green,
                    contentColor = Color.White
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "مشاركة كل ملفات PDF معاً",
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
fun ScholarshipFaqContent() {
    val palette = LocalDarajaPalette.current
    var expandedIndex by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ScholarshipContentData.FAQ_ITEMS.forEachIndexed { index, faq ->
            val expanded = expandedIndex == index
            GlassCard(
                cornerRadius = 18.dp,
                contentPadding = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { expandedIndex = if (expanded) -1 else index }
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = faq.questionAr,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.ink,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = palette.green
                        )
                    }
                    AnimatedVisibility(visible = expanded) {
                        Text(
                            text = faq.answerAr,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = palette.muted
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ScholarshipGuideContent(
    onOpenEminha: () -> Unit
) {
    val palette = LocalDarajaPalette.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ScholarshipContentData.GUIDE_9_STEPS.forEach { step ->
            GlassCard(
                cornerRadius = 18.dp,
                contentPadding = 14.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(palette.green),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = step.number,
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = step.titleAr,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.ink
                        )
                        Text(
                            text = step.bodyAr,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = palette.muted
                        )
                    }
                }
            }
        }

        Button(
            onClick = onOpenEminha,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("scholarship_guide_open_eminha"),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.green,
                contentColor = Color.White
            )
        ) {
            Text(
                text = "التوجه لموقع منحتي (progres.mesrs.dz/eminha)",
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
