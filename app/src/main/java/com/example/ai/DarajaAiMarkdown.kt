package com.example.ai

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection

internal sealed class AiMarkdownBlock {
    data class Heading(val rawText: String) : AiMarkdownBlock()
    data class Bullet(val rawText: String) : AiMarkdownBlock()
    data class Numbered(val marker: String, val rawText: String) : AiMarkdownBlock()
    data class Paragraph(val rawText: String) : AiMarkdownBlock()
    data object Blank : AiMarkdownBlock()
}

private val BULLET_REGEX = Regex("""^\s*[-*•]\s+(.*)$""")
private val NUMBERED_REGEX = Regex("""^\s*(\d+[.)])\s+(.*)$""")
private val HEADING_REGEX = Regex("""^\s*#{1,6}\s+(.*)$""")

private fun Char.isArabicScript(): Boolean =
    this in '\u0600'..'\u06FF' ||
        this in '\u0750'..'\u077F' ||
        this in '\u08A0'..'\u08FF' ||
        this in '\uFB50'..'\uFDFF' ||
        this in '\uFE70'..'\uFEFF'

private fun Char.isLatinLetter(): Boolean =
    this in 'A'..'Z' || this in 'a'..'z' || this in '\u00C0'..'\u024F'

/**
 * Determines whether a message or paragraph should render RTL.
 * - Pure Latin (FR/EN) text always returns false (LTR), even inside an Arabic app locale.
 * - Pure Arabic/Darja text always returns true (RTL).
 * - Mixed Arabic + French/English scientific terms returns true when [fallbackLanguage] is AR/DZ_DARJA
 *   (or when Arabic appears first / dominates).
 */
internal fun isRtlText(
    text: String,
    fallbackLanguage: DarajaAiLanguage
): Boolean {
    var arabicCount = 0
    var latinCount = 0
    var firstStrongIsArabic: Boolean? = null

    for (ch in text) {
        when {
            ch.isArabicScript() -> {
                arabicCount++
                if (firstStrongIsArabic == null) firstStrongIsArabic = true
            }
            ch.isLatinLetter() -> {
                latinCount++
                if (firstStrongIsArabic == null) firstStrongIsArabic = false
            }
        }
    }

    return when {
        arabicCount == 0 && latinCount > 0 -> false
        latinCount == 0 && arabicCount > 0 -> true
        arabicCount > 0 && latinCount > 0 -> {
            if (fallbackLanguage == DarajaAiLanguage.AR || fallbackLanguage == DarajaAiLanguage.DZ_DARJA) {
                true
            } else {
                firstStrongIsArabic == true || arabicCount > latinCount
            }
        }
        else -> fallbackLanguage == DarajaAiLanguage.AR || fallbackLanguage == DarajaAiLanguage.DZ_DARJA
    }
}

internal fun layoutDirectionFor(isRtl: Boolean): LayoutDirection =
    if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

internal fun textDirectionFor(isRtl: Boolean): TextDirection =
    if (isRtl) TextDirection.ContentOrRtl else TextDirection.Ltr

/**
 * Splits assistant response text into lightweight Markdown blocks while preserving line breaks.
 * Crash-safe for partial SSE streaming chunks.
 */
internal fun parseAiMarkdownBlocks(rawText: String): List<AiMarkdownBlock> {
    if (rawText.isEmpty()) return emptyList()
    val lines = rawText.replace("\r\n", "\n").split('\n')
    val blocks = mutableListOf<AiMarkdownBlock>()
    for (line in lines) {
        if (line.isBlank()) {
            if (blocks.isNotEmpty() && blocks.last() !is AiMarkdownBlock.Blank) {
                blocks.add(AiMarkdownBlock.Blank)
            }
            continue
        }
        val heading = HEADING_REGEX.matchEntire(line)
        if (heading != null) {
            blocks.add(AiMarkdownBlock.Heading(heading.groupValues[1]))
            continue
        }
        val numbered = NUMBERED_REGEX.matchEntire(line)
        if (numbered != null) {
            blocks.add(AiMarkdownBlock.Numbered(numbered.groupValues[1], numbered.groupValues[2]))
            continue
        }
        val bullet = BULLET_REGEX.matchEntire(line)
        if (bullet != null) {
            blocks.add(AiMarkdownBlock.Bullet(bullet.groupValues[1]))
            continue
        }
        blocks.add(AiMarkdownBlock.Paragraph(line))
    }
    return blocks
}

/**
 * Crash-safe, zero-dependency inline Markdown formatter supporting:
 * - `**bold**`
 * - `*italic*` (without breaking bold markers or math expressions like `2 * 3`)
 * - `` `inline code` `` (monospace + subtle tinted background)
 *
 * Partial/unclosed markers during live SSE streaming render safely as plain text.
 */
internal fun formatAiInlineMarkdown(
    raw: String,
    codeBg: Color,
    codeFg: Color,
    trailingCursor: String? = null
): AnnotatedString = buildAnnotatedString {
    appendInlineMarkdownRange(raw, 0, raw.length, codeBg, codeFg)
    if (!trailingCursor.isNullOrEmpty()) {
        append(trailingCursor)
    }
}

private fun AnnotatedString.Builder.appendInlineMarkdownRange(
    text: String,
    start: Int,
    end: Int,
    codeBg: Color,
    codeFg: Color
) {
    var i = start
    while (i < end) {
        val ch = text[i]

        // 1. Inline code: `...`
        if (ch == '`') {
            val closeIdx = text.indexOf('`', startIndex = i + 1)
            if (closeIdx in (i + 2) until end) {
                val spanStart = length
                append(text.substring(i + 1, closeIdx))
                addStyle(
                    style = SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        background = codeBg,
                        color = codeFg
                    ),
                    start = spanStart,
                    end = length
                )
                i = closeIdx + 1
                continue
            }
            append(ch)
            i++
            continue
        }

        // 2. Bold: **...**
        if (ch == '*' && i + 1 < end && text[i + 1] == '*') {
            val closeIdx = findClosingDoubleStar(text, i + 2, end)
            if (closeIdx > i + 2) {
                val spanStart = length
                appendInlineMarkdownRange(text, i + 2, closeIdx, codeBg, codeFg)
                addStyle(
                    style = SpanStyle(fontWeight = FontWeight.Bold),
                    start = spanStart,
                    end = length
                )
                i = closeIdx + 2
                continue
            }
            // Unclosed/partial trailing ** during SSE streaming -> emit literally, never crash
            append("**")
            i += 2
            continue
        }

        // 3. Italic: *...* (must not be adjacent to whitespace inside, part of **, or intraword math like 2*3)
        val prevIsAlnum = i > start && text[i - 1].isLetterOrDigit()
        if (ch == '*' && !prevIsAlnum && i + 1 < end && !text[i + 1].isWhitespace() && text[i + 1] != '*') {
            val closeIdx = findClosingSingleStar(text, i + 1, end)
            if (closeIdx > i + 1) {
                val spanStart = length
                appendInlineMarkdownRange(text, i + 1, closeIdx, codeBg, codeFg)
                addStyle(
                    style = SpanStyle(fontStyle = FontStyle.Italic),
                    start = spanStart,
                    end = length
                )
                i = closeIdx + 1
                continue
            }
            append(ch)
            i++
            continue
        }

        append(ch)
        i++
    }
}

private fun findClosingDoubleStar(text: String, from: Int, end: Int): Int {
    var idx = from
    while (idx + 1 < end) {
        if (text[idx] == '`') {
            val nextTick = text.indexOf('`', startIndex = idx + 1)
            if (nextTick in (idx + 1) until end) {
                idx = nextTick + 1
                continue
            }
        }
        if (text[idx] == '*' && text[idx + 1] == '*') {
            return idx
        }
        idx++
    }
    return -1
}

private fun findClosingSingleStar(text: String, from: Int, end: Int): Int {
    var idx = from
    while (idx < end) {
        if (text[idx] == '`') {
            val nextTick = text.indexOf('`', startIndex = idx + 1)
            if (nextTick in (idx + 1) until end) {
                idx = nextTick + 1
                continue
            }
        }
        if (text[idx] == '*') {
            val prev = text[idx - 1]
            val nextIsStar = idx + 1 < end && text[idx + 1] == '*'
            val prevIsStar = idx - 1 >= from && text[idx - 1] == '*'
            val nextIsAlnum = idx + 1 < end && text[idx + 1].isLetterOrDigit()
            if (nextIsStar) {
                // Skip over nested **...** safely
                val innerClose = findClosingDoubleStar(text, idx + 2, end)
                if (innerClose > idx + 2) {
                    idx = innerClose + 2
                    continue
                }
                return -1
            }
            if (!prevIsStar && !prev.isWhitespace() && !nextIsAlnum) {
                return idx
            }
        }
        idx++
    }
    return -1
}
