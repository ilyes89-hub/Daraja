package com.example.ai

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.LayoutDirection

internal sealed class AiMarkdownBlock {
    data class Heading(val level: Int, val rawText: String) : AiMarkdownBlock()
    data class Blockquote(val rawText: String) : AiMarkdownBlock()
    data object Divider : AiMarkdownBlock()
    data class Table(val headers: List<String>, val rows: List<List<String>>) : AiMarkdownBlock()
    data class Bullet(val rawText: String) : AiMarkdownBlock()
    data class Numbered(val marker: String, val rawText: String) : AiMarkdownBlock()
    data class Paragraph(val rawText: String) : AiMarkdownBlock()
    data object Blank : AiMarkdownBlock()
}

internal const val AI_CITATION_TAG = "daraja_ai_citation"

private val BULLET_REGEX = Regex("""^\s*[-*•]\s+(.*)$""")
private val NUMBERED_REGEX = Regex("""^\s*(\d+[.)])\s+(.*)$""")
private val HEADING_REGEX = Regex("""^\s*(#{1,6})\s+(.*)$""")
private val BLOCKQUOTE_REGEX = Regex("""^\s*>\s?(.*)$""")
private val DIVIDER_REGEX = Regex("""^\s*(?:[-*_]\s*){3,}$""")
private val TABLE_SEPARATOR_REGEX = Regex("""^\s*\|?\s*:?-{2,}:?\s*(?:\|\s*:?-{2,}:?\s*)+\|?\s*$""")
private val PURE_PRICE_REGEX = Regex("""^\s*\d{1,6}(?:[.,]\d{1,2})?\s*$""")
private val MATH_OPERATOR_SPLIT_REGEX = Regex("""[\s+\-−×·÷/±=]""")
private val CITATION_REGEX = Regex(
    """\[\s*(?:p\.?|page|ص\.?|صفحة|صفحه)\s*([0-9\u0660-\u0669]{1,3})\s*]""",
    RegexOption.IGNORE_CASE
)

internal fun normalizeCitationDigits(raw: String): String = buildString(raw.length) {
    for (ch in raw) {
        if (ch in '\u0660'..'\u0669') {
            append(('0' + (ch - '\u0660')))
        } else {
            append(ch)
        }
    }
}

internal fun extractCitedPages(text: String): List<Int> {
    if (text.isEmpty()) return emptyList()
    return CITATION_REGEX.findAll(text)
        .mapNotNull { normalizeCitationDigits(it.groupValues[1]).toIntOrNull() }
        .filter { it in 1..999 }
        .distinct()
        .sorted()
        .toList()
}

private val LATEX_SYMBOLS = mapOf(
    "times" to "×",
    "cdot" to "·",
    "div" to "÷",
    "pm" to "±",
    "mp" to "∓",
    "infty" to "∞",
    "leq" to "≤",
    "le" to "≤",
    "geq" to "≥",
    "ge" to "≥",
    "neq" to "≠",
    "ne" to "≠",
    "approx" to "≈",
    "equiv" to "≡",
    "in" to "∈",
    "notin" to "∉",
    "subset" to "⊂",
    "forall" to "∀",
    "exists" to "∃",
    "emptyset" to "∅",
    "to" to "→",
    "rightarrow" to "→",
    "leftarrow" to "←",
    "Rightarrow" to "⇒",
    "Leftarrow" to "⇐",
    "Leftrightarrow" to "⇔",
    "iff" to "⇔",
    "sum" to "∑",
    "prod" to "∏",
    "int" to "∫",
    "partial" to "∂",
    "nabla" to "∇",
    "ldots" to "…",
    "cdots" to "…",
    "dots" to "…",
    // Greek letters
    "alpha" to "α",
    "beta" to "β",
    "gamma" to "γ",
    "delta" to "δ",
    "epsilon" to "ε",
    "varepsilon" to "ε",
    "theta" to "θ",
    "lambda" to "λ",
    "mu" to "μ",
    "pi" to "π",
    "rho" to "ρ",
    "sigma" to "σ",
    "phi" to "φ",
    "varphi" to "φ",
    "omega" to "ω",
    "Delta" to "Δ",
    "Omega" to "Ω",
    "Sigma" to "Σ"
)

private val LATEX_FUNCTIONS = setOf(
    "lim", "sin", "cos", "tan", "cot", "sec", "csc",
    "arcsin", "arccos", "arctan", "sinh", "cosh", "tanh",
    "ln", "log", "exp", "det", "max", "min", "sup", "inf"
)

private val LATEX_WRAPPER_COMMANDS = setOf("text", "mathrm", "textbf", "mathbf", "mathit")
private val LATEX_IGNORED_COMMANDS = setOf("left", "right", "big", "Big", "bigg", "Bigg")

private val SUPERSCRIPT_MAP = mapOf(
    '0' to '⁰', '1' to '¹', '2' to '²', '3' to '³', '4' to '⁴',
    '5' to '⁵', '6' to '⁶', '7' to '⁷', '8' to '⁸', '9' to '⁹',
    '+' to '⁺', '-' to '⁻', '−' to '⁻', '=' to '⁼',
    '(' to '⁽', ')' to '⁾', 'n' to 'ⁿ', 'i' to 'ⁱ', 'x' to 'ˣ'
)

private val SUBSCRIPT_MAP = mapOf(
    '0' to '₀', '1' to '₁', '2' to '₂', '3' to '₃', '4' to '₄',
    '5' to '₅', '6' to '₆', '7' to '₇', '8' to '₈', '9' to '₉',
    '+' to '₊', '-' to '₋', '−' to '₋', '=' to '₌',
    '(' to '₍', ')' to '₎', 'n' to 'ₙ', 'i' to 'ᵢ', 'k' to 'ₖ',
    'x' to 'ₓ', 'a' to 'ₐ', 'e' to 'ₑ', 'o' to 'ₒ'
)

private fun Char.isArabicScript(): Boolean =
    this in '\u0600'..'\u06FF' ||
        this in '\u0750'..'\u077F' ||
        this in '\u08A0'..'\u08FF' ||
        this in '\uFB50'..'\uFDFF' ||
        this in '\uFE70'..'\uFEFF'

private fun Char.isLatinLetter(): Boolean =
    this in 'A'..'Z' ||
        this in 'a'..'z' ||
        this in '\u00C0'..'\u00D6' ||
        this in '\u00D8'..'\u00F6' ||
        this in '\u00F8'..'\u00FF'

/**
 * Deterministic per-block direction detection:
 * - Any Arabic-script character -> true (`Rtl` + `ContentOrRtl`), keeping mixed lines right-aligned.
 * - Else any Latin letter -> false (`Ltr` + `Ltr`), preventing pure FR/EN bullets from flipping right.
 * - Neither Arabic nor Latin (pure numbers/symbols/emojis) -> falls back to [fallbackLanguage].
 */
internal fun isRtlText(
    text: String,
    fallbackLanguage: DarajaAiLanguage
): Boolean {
    var hasLatin = false
    for (ch in text) {
        if (ch.isArabicScript()) return true
        if (ch.isLatinLetter()) hasLatin = true
    }
    if (hasLatin) return false
    return fallbackLanguage == DarajaAiLanguage.AR || fallbackLanguage == DarajaAiLanguage.DZ_DARJA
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
    var i = 0
    while (i < lines.size) {
        val line = lines[i]
        if (line.isBlank()) {
            if (blocks.isNotEmpty() && blocks.last() !is AiMarkdownBlock.Blank) {
                blocks.add(AiMarkdownBlock.Blank)
            }
            i++
            continue
        }

        // Markdown pipe table: consecutive lines containing '|' with a separator row or >= 2 pipe rows
        if (looksLikePipeTableRow(line)) {
            val tableLines = mutableListOf<String>()
            var j = i
            while (j < lines.size && (looksLikePipeTableRow(lines[j]) || TABLE_SEPARATOR_REGEX.matches(lines[j]))) {
                tableLines.add(lines[j])
                j++
            }
            val hasSeparator = tableLines.any { TABLE_SEPARATOR_REGEX.matches(it) }
            if (hasSeparator || tableLines.size >= 2) {
                val parsed = parseMarkdownTable(tableLines)
                if (parsed != null) {
                    blocks.add(parsed)
                    i = j
                    continue
                }
            }
        }

        // Horizontal divider: ---, ***, ___
        if (DIVIDER_REGEX.matches(line)) {
            if (blocks.lastOrNull() != AiMarkdownBlock.Divider) {
                blocks.add(AiMarkdownBlock.Divider)
            }
            i++
            continue
        }

        // Blockquote: merge consecutive '>' lines into one tinted callout block
        val quoteMatch = BLOCKQUOTE_REGEX.matchEntire(line)
        if (quoteMatch != null) {
            val quoteParts = mutableListOf<String>()
            var j = i
            while (j < lines.size) {
                val qm = BLOCKQUOTE_REGEX.matchEntire(lines[j]) ?: break
                val cleaned = qm.groupValues[1]
                    .trim()
                    .removePrefix("<")
                    .removeSuffix(">")
                    .trim()
                if (cleaned.isNotEmpty()) quoteParts.add(cleaned)
                j++
            }
            if (quoteParts.isNotEmpty()) {
                blocks.add(AiMarkdownBlock.Blockquote(quoteParts.joinToString("\n")))
            }
            i = j
            continue
        }

        val heading = HEADING_REGEX.matchEntire(line)
        if (heading != null) {
            blocks.add(AiMarkdownBlock.Heading(heading.groupValues[1].length, heading.groupValues[2]))
            i++
            continue
        }
        val numbered = NUMBERED_REGEX.matchEntire(line)
        if (numbered != null) {
            blocks.add(AiMarkdownBlock.Numbered(numbered.groupValues[1], numbered.groupValues[2]))
            i++
            continue
        }
        val bullet = BULLET_REGEX.matchEntire(line)
        if (bullet != null) {
            blocks.add(AiMarkdownBlock.Bullet(bullet.groupValues[1]))
            i++
            continue
        }
        blocks.add(AiMarkdownBlock.Paragraph(line))
        i++
    }
    return blocks
}

private fun looksLikePipeTableRow(line: String): Boolean {
    val t = line.trim()
    if (t.isEmpty() || !t.contains('|')) return false
    // Avoid mistaking single prose lines or inline math like |x| for a table
    val pipeCount = t.count { it == '|' }
    return (t.startsWith('|') && pipeCount >= 2) || pipeCount >= 2
}

private fun parseMarkdownTable(tableLines: List<String>): AiMarkdownBlock.Table? {
    val nonSep = tableLines.filterNot { TABLE_SEPARATOR_REGEX.matches(it) }
    if (nonSep.isEmpty()) return null
    val parsedRows = nonSep.map { raw ->
        raw.trim()
            .removePrefix("|")
            .removeSuffix("|")
            .split('|')
            .map { it.trim() }
    }.filter { row -> row.any { it.isNotEmpty() } }
    if (parsedRows.isEmpty()) return null
    val headers = parsedRows.first()
    val dataRows = parsedRows.drop(1)
    return AiMarkdownBlock.Table(headers = headers, rows = dataRows)
}

/**
 * Crash-safe, zero-dependency inline Markdown & LaTeX formatter supporting:
 * - `` `inline code` `` (monospace + subtle tinted background; skips math normalization inside)
 * - `$$...$$`, `\[...\]`, `\(...\)`, and `$...$` (converted to clean Unicode math; ignores prices)
 * - `**bold**`
 * - `*italic*` (without breaking bold markers or intraword math like `2*3`)
 *
 * Partial/unclosed markers during live SSE streaming render safely as plain text.
 */
internal fun formatAiInlineMarkdown(
    raw: String,
    codeBg: Color,
    codeFg: Color,
    trailingCursor: String? = null,
    mathFg: Color = Color.Unspecified,
    citationBg: Color = Color.Unspecified,
    citationFg: Color = Color.Unspecified,
    onCitationClick: ((Int) -> Unit)? = null
): AnnotatedString = buildAnnotatedString {
    appendInlineMarkdownRange(
        text = raw,
        start = 0,
        end = raw.length,
        codeBg = codeBg,
        codeFg = codeFg,
        mathFg = mathFg,
        citationBg = citationBg,
        citationFg = citationFg,
        onCitationClick = onCitationClick
    )
    if (!trailingCursor.isNullOrEmpty()) {
        append(trailingCursor)
    }
}

private data class MatchedMathSpan(
    val contentStart: Int,
    val contentEnd: Int,
    val nextIndex: Int
)

private fun tryMatchMathSpan(text: String, i: Int, end: Int): MatchedMathSpan? {
    val ch = text[i]
    val prevIsEscaped = i > 0 && text[i - 1] == '\\'

    // Display math: $$...$$
    if (!prevIsEscaped && ch == '$' && i + 1 < end && text[i + 1] == '$') {
        var close = i + 2
        while (close + 1 < end) {
            if (text[close] == '$' && text[close + 1] == '$' && text[close - 1] != '\\') {
                if (close > i + 2) {
                    return MatchedMathSpan(i + 2, close, close + 2)
                }
                return null
            }
            close++
        }
        return null
    }

    // Inline math: \[...\]
    if (ch == '\\' && i + 1 < end && text[i + 1] == '[') {
        var close = i + 2
        while (close + 1 < end) {
            if (text[close] == '\\' && text[close + 1] == ']') {
                if (close > i + 2) {
                    return MatchedMathSpan(i + 2, close, close + 2)
                }
                return null
            }
            close++
        }
        return null
    }

    // Inline math: \(...\)
    if (ch == '\\' && i + 1 < end && text[i + 1] == '(') {
        var close = i + 2
        while (close + 1 < end) {
            if (text[close] == '\\' && text[close + 1] == ')') {
                if (close > i + 2) {
                    return MatchedMathSpan(i + 2, close, close + 2)
                }
                return null
            }
            close++
        }
        return null
    }

    // Inline math: $...$ (guarded against currency like "$5", "$10", "$5 and $10", "$19.99$")
    if (!prevIsEscaped && ch == '$' && i + 1 < end) {
        val next = text[i + 1]
        if (next.isWhitespace() || next == '$') return null
        var close = i + 1
        while (close < end) {
            if (text[close] == '`' || text[close] == '\n') return null
            if (text[close] == '$' && text[close - 1] != '\\') {
                val prev = text[close - 1]
                val nextAfterCloseIsDigit = close + 1 < end && text[close + 1].isDigit()
                if (prev.isWhitespace() || nextAfterCloseIsDigit) return null
                val inner = text.substring(i + 1, close)
                if (inner.isBlank() || PURE_PRICE_REGEX.matches(inner)) return null
                return MatchedMathSpan(i + 1, close, close + 1)
            }
            close++
        }
    }

    return null
}

private fun AnnotatedString.Builder.appendInlineMarkdownRange(
    text: String,
    start: Int,
    end: Int,
    codeBg: Color,
    codeFg: Color,
    mathFg: Color,
    citationBg: Color,
    citationFg: Color,
    onCitationClick: ((Int) -> Unit)?
) {
    var i = start
    while (i < end) {
        val ch = text[i]

        // 1. Inline code: `...` (strictly untouched by citation, math, or markdown rules)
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

        // 2. Page citations: [p. X], [ص. X], [Page X], [صفحة X] (safe on unclosed '[' during streaming)
        if (ch == '[') {
            val match = CITATION_REGEX.matchAt(text, i)
            if (match != null && match.range.last < end) {
                val pageNum = normalizeCitationDigits(match.groupValues[1]).toIntOrNull()
                if (pageNum != null && pageNum in 1..999) {
                    val label = match.value
                    val effectiveStyle = SpanStyle(
                        color = if (citationFg != Color.Unspecified) citationFg else codeFg,
                        background = if (citationBg != Color.Unspecified) citationBg else codeBg,
                        fontWeight = FontWeight.Bold
                    )
                    if (onCitationClick != null) {
                        val link = LinkAnnotation.Clickable(
                            tag = "$AI_CITATION_TAG:$pageNum",
                            styles = TextLinkStyles(style = effectiveStyle),
                            linkInteractionListener = { onCitationClick(pageNum) }
                        )
                        withLink(link) {
                            append(label)
                        }
                    } else {
                        val spanStart = length
                        append(label)
                        addStyle(effectiveStyle, spanStart, length)
                    }
                    i = match.range.last + 1
                    continue
                }
            }
        }

        // 3. LaTeX / math spans: $$...$$, \[...\], \(...\), $...$
        if (ch == '$' || ch == '\\') {
            val match = tryMatchMathSpan(text, i, end)
            if (match != null) {
                val rawMath = text.substring(match.contentStart, match.contentEnd)
                val renderedMath = convertLatexToUnicode(rawMath).trim()
                if (renderedMath.isNotEmpty()) {
                    val spanStart = length
                    append(renderedMath)
                    addStyle(
                        style = SpanStyle(
                            fontFamily = FontFamily.Serif,
                            color = mathFg
                        ),
                        start = spanStart,
                        end = length
                    )
                }
                i = match.nextIndex
                continue
            }
        }

        // 4. Bold: **...**
        if (ch == '*' && i + 1 < end && text[i + 1] == '*') {
            val closeIdx = findClosingDoubleStar(text, i + 2, end)
            if (closeIdx > i + 2) {
                val spanStart = length
                appendInlineMarkdownRange(
                    text, i + 2, closeIdx, codeBg, codeFg, mathFg, citationBg, citationFg, onCitationClick
                )
                addStyle(
                    style = SpanStyle(fontWeight = FontWeight.Bold),
                    start = spanStart,
                    end = length
                )
                i = closeIdx + 2
                continue
            }
            append("**")
            i += 2
            continue
        }

        // 5. Italic: *...* (must not be adjacent to whitespace inside, part of **, or intraword math like 2*3)
        val prevIsAlnum = i > start && text[i - 1].isLetterOrDigit()
        if (ch == '*' && !prevIsAlnum && i + 1 < end && !text[i + 1].isWhitespace() && text[i + 1] != '*') {
            val closeIdx = findClosingSingleStar(text, i + 1, end)
            if (closeIdx > i + 1) {
                val spanStart = length
                appendInlineMarkdownRange(
                    text, i + 1, closeIdx, codeBg, codeFg, mathFg, citationBg, citationFg, onCitationClick
                )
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

/**
 * Converts common inline/display LaTeX expressions into clean, readable Unicode math.
 * Crash-safe on incomplete/malformed expressions during live SSE streaming.
 */
internal fun convertLatexToUnicode(input: String): String {
    val sb = StringBuilder(input.length)
    var i = 0
    val n = input.length

    while (i < n) {
        val ch = input[i]

        if (ch == '\\') {
            if (i + 1 >= n) break
            val next = input[i + 1]
            // Escaped literal punctuation/braces
            if (!next.isLetter()) {
                when (next) {
                    '{', '}', '$', '%', '&', '_' -> sb.append(next)
                    ' ', ',', ';', ':' -> sb.append(' ')
                    '\\' -> sb.append(' ')
                    else -> sb.append(next)
                }
                i += 2
                continue
            }

            var cmdEnd = i + 1
            while (cmdEnd < n && input[cmdEnd].isLetter()) cmdEnd++
            val cmd = input.substring(i + 1, cmdEnd)

            when {
                cmd in LATEX_IGNORED_COMMANDS -> {
                    i = cmdEnd
                    // Drop optional delimiter sizing artifacts cleanly while keeping brackets/parens
                }
                cmd == "frac" || cmd == "dfrac" || cmd == "tfrac" -> {
                    val numGroup = readBraceGroup(input, skipSpaces(input, cmdEnd))
                    val denGroup = numGroup?.let { readBraceGroup(input, skipSpaces(input, it.second)) }
                    if (numGroup != null && denGroup != null) {
                        val numText = convertLatexToUnicode(numGroup.first).trim()
                        val denText = convertLatexToUnicode(denGroup.first).trim()
                        sb.append(wrapFractionPart(numText))
                        sb.append('/')
                        sb.append(wrapFractionPart(denText))
                        i = denGroup.second
                    } else {
                        sb.append(cmd)
                        i = cmdEnd
                    }
                }
                cmd == "sqrt" -> {
                    var cursor = skipSpaces(input, cmdEnd)
                    var rootIndex: String? = null
                    if (cursor < n && input[cursor] == '[') {
                        val closeBracket = input.indexOf(']', cursor + 1)
                        if (closeBracket > cursor + 1) {
                            rootIndex = convertLatexToUnicode(input.substring(cursor + 1, closeBracket)).trim()
                            cursor = skipSpaces(input, closeBracket + 1)
                        }
                    }
                    val radicandGroup = readBraceGroup(input, cursor)
                    if (radicandGroup != null) {
                        val inner = convertLatexToUnicode(radicandGroup.first).trim()
                        if (rootIndex != null) {
                            sb.append(toSuperscriptOrFallback(rootIndex, wrapFallback = false))
                        }
                        sb.append("√(").append(inner).append(')')
                        i = radicandGroup.second
                    } else {
                        sb.append('√')
                        i = cmdEnd
                    }
                }
                cmd in LATEX_WRAPPER_COMMANDS -> {
                    val group = readBraceGroup(input, skipSpaces(input, cmdEnd))
                    if (group != null) {
                        sb.append(convertLatexToUnicode(group.first))
                        i = group.second
                    } else {
                        i = cmdEnd
                    }
                }
                cmd in LATEX_SYMBOLS -> {
                    sb.append(LATEX_SYMBOLS[cmd])
                    i = cmdEnd
                }
                cmd in LATEX_FUNCTIONS -> {
                    sb.append(cmd)
                    i = cmdEnd
                }
                else -> {
                    // Unknown command: strip leading backslash for cleaner readability
                    sb.append(cmd)
                    i = cmdEnd
                }
            }
            continue
        }

        if (ch == '^' || ch == '_') {
            val isSup = ch == '^'
            val cursor = skipSpaces(input, i + 1)
            val braced = readBraceGroup(input, cursor)
            if (braced != null) {
                val inner = convertLatexToUnicode(braced.first).trim()
                sb.append(
                    if (isSup) toSuperscriptOrFallback(inner, wrapFallback = true)
                    else toSubscriptOrFallback(inner)
                )
                i = braced.second
                continue
            }
            if (cursor < n) {
                val single = input[cursor].toString()
                sb.append(
                    if (isSup) toSuperscriptOrFallback(single, wrapFallback = false)
                    else toSubscriptOrFallback(single)
                )
                i = cursor + 1
                continue
            }
            i++
            continue
        }

        if (ch == '{' || ch == '}') {
            // Strip grouping braces inside matched math spans
            i++
            continue
        }

        sb.append(ch)
        i++
    }

    return sb.toString().replace(Regex(""" {2,}"""), " ")
}

private fun skipSpaces(text: String, from: Int): Int {
    var idx = from
    while (idx < text.length && text[idx].isWhitespace()) idx++
    return idx
}

private fun readBraceGroup(text: String, start: Int): Pair<String, Int>? {
    if (start >= text.length || text[start] != '{') return null
    var depth = 0
    var idx = start
    while (idx < text.length) {
        val c = text[idx]
        if (c == '\\' && idx + 1 < text.length) {
            idx += 2
            continue
        }
        if (c == '{') depth++
        else if (c == '}') {
            depth--
            if (depth == 0) {
                return text.substring(start + 1, idx) to (idx + 1)
            }
        }
        idx++
    }
    return null
}

private fun wrapFractionPart(part: String): String {
    if (part.isEmpty()) return ""
    val alreadyWrapped = part.startsWith('(') && part.endsWith(')')
    return if (!alreadyWrapped && MATH_OPERATOR_SPLIT_REGEX.containsMatchIn(part)) {
        "($part)"
    } else {
        part
    }
}

private fun toSuperscriptOrFallback(raw: String, wrapFallback: Boolean): String {
    if (raw.isEmpty()) return ""
    val mapped = raw.map { SUPERSCRIPT_MAP[it] }
    return if (mapped.all { it != null }) {
        mapped.filterNotNull().joinToString("")
    } else if (wrapFallback && raw.length > 1) {
        "^($raw)"
    } else {
        "^$raw"
    }
}

private fun toSubscriptOrFallback(raw: String): String {
    if (raw.isEmpty()) return ""
    val mapped = raw.map { SUBSCRIPT_MAP[it] }
    return if (mapped.all { it != null }) {
        mapped.filterNotNull().joinToString("")
    } else {
        "_$raw"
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
