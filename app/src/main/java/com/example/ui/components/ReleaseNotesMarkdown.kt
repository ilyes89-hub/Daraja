package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.i18n.BidiText
import com.example.ui.theme.LocalDarajaPalette

data class ReleaseNoteSection(
    val heading: String,
    val bullets: List<String>,
    val paragraphs: List<String>
)

private data class BadgeStyle(
    val icon: ImageVector,
    val topColor: Color,
    val bottomColor: Color
)

private val FALLBACK_BADGE_STYLES = listOf(
    BadgeStyle(Icons.Rounded.AutoAwesome, Color(0xFF34C77B), Color(0xFF157A4B)),
    BadgeStyle(Icons.Rounded.SystemUpdate, Color(0xFF3FA9F5), Color(0xFF1865B5)),
    BadgeStyle(Icons.Rounded.Speed, Color(0xFFFFA94D), Color(0xFFD96B16)),
    BadgeStyle(Icons.Rounded.VerifiedUser, Color(0xFF2DD4BF), Color(0xFF0F766E)),
    BadgeStyle(Icons.Rounded.Palette, Color(0xFFA77BFF), Color(0xFF6B3FD1)),
    BadgeStyle(Icons.Rounded.NotificationsActive, Color(0xFFFB7185), Color(0xFFBE2F4A))
)

/**
 * Parses GitHub release Markdown (`###` / `##` headings, `-`/`*`/`•` bullets, `**bold**` text)
 * into structured Compose sections.
 */
fun parseReleaseNotesMarkdown(markdown: String): List<ReleaseNoteSection> {
    if (markdown.isBlank()) return emptyList()
    val sections = mutableListOf<ReleaseNoteSection>()
    var currentHeading = "أبرز المزايا والتحسينات"
    val currentBullets = mutableListOf<String>()
    val currentParagraphs = mutableListOf<String>()

    fun flush() {
        if (currentBullets.isNotEmpty() || currentParagraphs.isNotEmpty()) {
            sections.add(
                ReleaseNoteSection(
                    heading = currentHeading,
                    bullets = currentBullets.toList(),
                    paragraphs = currentParagraphs.toList()
                )
            )
            currentBullets.clear()
            currentParagraphs.clear()
        }
    }

    markdown.lineSequence().forEach { rawLine ->
        val line = rawLine.trim()
        when {
            line.isEmpty() || line.startsWith("---") || line.startsWith("===") -> Unit
            line.startsWith("### ") || line.startsWith("## ") || line.startsWith("# ") -> {
                flush()
                currentHeading = line.trimStart('#').trim()
            }
            line.startsWith("- ") || line.startsWith("* ") || line.startsWith("• ") -> {
                val item = line.drop(2).trim()
                if (item.isNotEmpty()) currentBullets.add(item)
            }
            else -> {
                currentParagraphs.add(line)
            }
        }
    }
    flush()
    return sections
}

/**
 * Builds an [AnnotatedString] rendering inline `**bold**` spans while keeping text RTL/LTR safe.
 */
fun parseInlineBoldMarkdown(raw: String, boldColor: Color): AnnotatedString {
    val clean = BidiText.auto(raw)
    val regex = Regex("\\*\\*(.+?)\\*\\*")
    return buildAnnotatedString {
        var cursor = 0
        for (match in regex.findAll(clean)) {
            if (match.range.first > cursor) {
                append(clean.substring(cursor, match.range.first))
            }
            withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold, color = boldColor)) {
                append(match.groupValues[1])
            }
            cursor = match.range.last + 1
        }
        if (cursor < clean.length) {
            append(clean.substring(cursor))
        }
    }
}

private fun pickBadgeStyleForSection(heading: String, index: Int): BadgeStyle {
    val h = heading.lowercase()
    return when {
        h.contains("إشعار") || h.contains("تنبيه") || h.contains("notif") ->
            BadgeStyle(Icons.Rounded.NotificationsActive, Color(0xFFFB7185), Color(0xFFBE2F4A))
        h.contains("منح") || h.contains("minha") || h.contains("scholarship") ->
            BadgeStyle(Icons.Rounded.School, Color(0xFF34C77B), Color(0xFF157A4B))
        h.contains("إطعام") || h.contains("وجب") || h.contains("meal") || h.contains("onou") ->
            BadgeStyle(Icons.Rounded.Restaurant, Color(0xFFFFA94D), Color(0xFFD96B16))
        h.contains("نقل") || h.contains("حافل") || h.contains("bus") ->
            BadgeStyle(Icons.Rounded.DirectionsBus, Color(0xFF3FA9F5), Color(0xFF1865B5))
        h.contains("pdf") || h.contains("كشف") || h.contains("نتائج") || h.contains("نقاط") ->
            BadgeStyle(Icons.Rounded.Description, Color(0xFF38BDF8), Color(0xFF0369A1))
        h.contains("جدول") || h.contains("توقيت") || h.contains("حصص") ->
            BadgeStyle(Icons.Rounded.CalendarMonth, Color(0xFFA77BFF), Color(0xFF6B3FD1))
        h.contains("أمان") || h.contains("بصم") || h.contains("تشفير") || h.contains("security") ->
            BadgeStyle(Icons.Rounded.Fingerprint, Color(0xFF2DD4BF), Color(0xFF0F766E))
        h.contains("إصلاح") || h.contains("fix") || h.contains("bug") || h.contains("استقرار") ->
            BadgeStyle(Icons.Rounded.BugReport, Color(0xFFF59E0B), Color(0xFFB45309))
        h.contains("تحميل") || h.contains("تحديث") || h.contains("update") || h.contains("apk") ->
            BadgeStyle(Icons.Rounded.Download, Color(0xFF34D399), Color(0xFF047857))
        h.contains("تصميم") || h.contains("واجهة") || h.contains("لون") || h.contains("design") ->
            BadgeStyle(Icons.Rounded.Palette, Color(0xFFF472B6), Color(0xFFBE185D))
        h.contains("أداء") || h.contains("سرع") || h.contains("performance") ->
            BadgeStyle(Icons.Rounded.Speed, Color(0xFFFFA94D), Color(0xFFD96B16))
        else -> FALLBACK_BADGE_STYLES[index % FALLBACK_BADGE_STYLES.size]
    }
}

@Composable
fun ReleaseNoteSectionCard(
    section: ReleaseNoteSection,
    index: Int,
    modifier: Modifier = Modifier
) {
    val palette = LocalDarajaPalette.current
    val badge = pickBadgeStyleForSection(section.heading, index)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = palette.surface2,
        border = BorderStroke(1.dp, palette.border.copy(alpha = 0.34f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Daraja3DIconBadge(
                    icon = badge.icon,
                    style = when (kotlin.math.abs(section.heading.hashCode()) % 3) {
                        0 -> DarajaClayStyle.EMERALD_CLAY
                        1 -> DarajaClayStyle.SILVER_CLAY
                        else -> DarajaClayStyle.MINT_TEAL_CLAY
                    },
                    size = 42.dp,
                    cornerRadius = 13.dp,
                    iconSize = 21.dp,
                    elevation = 6.dp
                )
                Text(
                    text = parseInlineBoldMarkdown(section.heading, palette.ink),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = palette.ink,
                    modifier = Modifier.weight(1f)
                )
            }

            section.paragraphs.forEach { para ->
                Text(
                    text = parseInlineBoldMarkdown(para, palette.ink),
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = palette.muted
                )
            }

            if (section.bullets.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    section.bullets.forEach { bullet ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = badge.topColor,
                                modifier = Modifier
                                    .padding(top = 3.dp)
                                    .size(13.dp)
                            )
                            Text(
                                text = parseInlineBoldMarkdown(bullet, palette.ink),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = palette.ink,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}
