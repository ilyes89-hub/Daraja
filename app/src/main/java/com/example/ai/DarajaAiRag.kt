package com.example.ai

import kotlin.math.ln

/**
 * Lightweight, zero-dependency on-device retrieval & Smart Summary builder for Daraja AI Phase 2.
 * Selects the highest-relevance page-tagged excerpts within a compact budget (~5800 chars)
 * so Cloudflare Workers AI answers accurately and fast with grounded page citations.
 */
object DarajaAiRag {

    const val MAX_RETRIEVAL_CHARS = 5800
    private const val DEFAULT_CHUNK_TARGET = 650
    private const val DEFAULT_CHUNK_OVERLAP = 90

    private val STOP_WORDS = setOf(
        // English
        "the", "and", "for", "that", "this", "with", "from", "are", "was", "were", "have", "has",
        "had", "not", "but", "what", "when", "where", "which", "who", "whom", "why", "how", "can",
        "could", "would", "should", "about", "into", "over", "after", "before", "between", "under",
        "your", "you", "our", "their", "they", "its", "does", "did", "will", "just", "than", "then",
        "also", "more", "some", "any", "all", "each", "very", "here", "there", "please", "explain",
        // French
        "les", "des", "une", "est", "sont", "dans", "pour", "par", "sur", "avec", "plus", "moins",
        "pas", "que", "qui", "quoi", "dont", "mais", "donc", "car", "chez", "sous", "vers", "sans",
        "entre", "tout", "tous", "toute", "toutes", "cette", "ces", "cet", "son", "ses", "leur",
        "leurs", "nous", "vous", "ils", "elles", "aux", "ete", "etre", "avoir", "fait", "faire",
        "comment", "pourquoi", "quand", "quel", "quelle", "quels", "quelles", "peux", "explique",
        // Arabic
        "في", "من", "على", "إلى", "عن", "مع", "هذا", "هذه", "ذلك", "تلك", "التي", "الذي", "الذين",
        "اللذين", "ما", "ماذا", "لماذا", "كيف", "متى", "أين", "هل", "هو", "هي", "هم", "هن", "نحن",
        "أنت", "أنا", "كان", "كانت", "يكون", "أن", "إن", "لا", "لم", "لن", "قد", "ثم", "أو", "لكن",
        "بل", "حتى", "بعد", "قبل", "بين", "عند", "كل", "بعض", "غير", "فقط", "جدا", "اشرح", "عطيني"
    )

    private val SUMMARY_INTENT_REGEX = Regex(
        """(résum|resum|synth[èe]s|summary|summari|overview|key\s+points|exam\s+points|ملخص|لخص|تلخيص|خلاصة|أهم\s+الأفكار|نقاط\s+الامتحان|lakhis|molakhas)""",
        RegexOption.IGNORE_CASE
    )

    private val EXPLICIT_PAGE_REGEX = Regex(
        """(?:page|pages|pag|p\.?|صفحة|صفحه|ص\.?)\s*([0-9\u0660-\u0669]{1,3})""",
        RegexOption.IGNORE_CASE
    )

    private val TOKEN_SPLIT_REGEX = Regex("""[^\p{L}\p{N}]+""")

    fun buildChunks(
        doc: DarajaAiDocument,
        chunkTargetChars: Int = DEFAULT_CHUNK_TARGET,
        overlapChars: Int = DEFAULT_CHUNK_OVERLAP
    ): List<DarajaAiDocChunk> {
        val chunks = mutableListOf<DarajaAiDocChunk>()
        val safeTarget = chunkTargetChars.coerceIn(250, 1200)
        val safeOverlap = overlapChars.coerceIn(0, safeTarget / 3)

        for (page in doc.pages) {
            val cleaned = page.text.replace("\r\n", "\n").trim()
            if (cleaned.isEmpty()) continue
            if (cleaned.length <= safeTarget) {
                chunks.add(
                    DarajaAiDocChunk(
                        docId = doc.id,
                        docTitle = doc.title,
                        pageNumber = page.pageNumber,
                        text = cleaned
                    )
                )
                continue
            }

            var start = 0
            while (start < cleaned.length) {
                val hardEnd = (start + safeTarget).coerceAtMost(cleaned.length)
                val cut = if (hardEnd < cleaned.length) {
                    val paraBreak = cleaned.lastIndexOf("\n", startIndex = hardEnd)
                    val spaceBreak = cleaned.lastIndexOf(' ', startIndex = hardEnd)
                    when {
                        paraBreak > start + safeTarget / 2 -> paraBreak
                        spaceBreak > start + safeTarget / 2 -> spaceBreak
                        else -> hardEnd
                    }
                } else {
                    hardEnd
                }
                val slice = cleaned.substring(start, cut).trim()
                if (slice.isNotEmpty()) {
                    chunks.add(
                        DarajaAiDocChunk(
                            docId = doc.id,
                            docTitle = doc.title,
                            pageNumber = page.pageNumber,
                            text = slice
                        )
                    )
                }
                if (cut >= cleaned.length) break
                start = (cut - safeOverlap).coerceAtLeast(start + 1)
            }
        }
        return chunks
    }

    fun retrieveRelevantChunks(
        doc: DarajaAiDocument,
        query: String,
        maxChars: Int = MAX_RETRIEVAL_CHARS
    ): List<DarajaAiDocChunk> {
        val allChunks = buildChunks(doc)
        if (allChunks.isEmpty()) return emptyList()

        // If the entire document fits in budget, include it directly in page order.
        val totalLen = allChunks.sumOf { it.text.length + 24 }
        if (totalLen <= maxChars) return allChunks

        val explicitPages = EXPLICIT_PAGE_REGEX.findAll(query)
            .mapNotNull { normalizeCitationDigits(it.groupValues[1]).toIntOrNull() }
            .filter { it in 1..doc.pageCount }
            .toSet()

        val isSummaryQuery = SUMMARY_INTENT_REGEX.containsMatchIn(query)
        val queryTokens = tokenize(query)

        if (isSummaryQuery && explicitPages.isEmpty()) {
            return spreadChunksAcrossDocument(allChunks, maxChars)
        }

        val docFreq = mutableMapOf<String, Int>()
        val chunkTokensList = allChunks.map { chunk ->
            val tokens = tokenize(chunk.text)
            tokens.toSet().forEach { t -> docFreq[t] = (docFreq[t] ?: 0) + 1 }
            tokens
        }
        val numDocs = allChunks.size.toDouble()
        val normalizedPhrase = query.trim().lowercase().takeIf { it.length in 5..60 }

        val scored = allChunks.mapIndexed { idx, chunk ->
            var score = 0.0
            if (chunk.pageNumber in explicitPages) {
                score += 100.0
            }
            val tokens = chunkTokensList[idx]
            if (queryTokens.isNotEmpty() && tokens.isNotEmpty()) {
                val freq = mutableMapOf<String, Int>()
                tokens.forEach { t -> freq[t] = (freq[t] ?: 0) + 1 }
                for (qt in queryTokens) {
                    val tf = freq[qt] ?: 0
                    if (tf > 0) {
                        val df = docFreq[qt] ?: 1
                        val idf = ln((numDocs + 1.0) / (df + 0.5)) + 1.0
                        score += (1.0 + ln(tf.toDouble())) * idf
                    }
                }
            }
            if (normalizedPhrase != null && chunk.text.lowercase().contains(normalizedPhrase)) {
                score += 8.0
            }
            // Slight preference for earlier intro/definition chunks on ties
            score += (1.0 / (idx + 20.0))
            Triple(idx, chunk, score)
        }

        val hasPositiveMatch = explicitPages.isNotEmpty() || scored.any { it.third >= 0.5 }
        val ranked = if (hasPositiveMatch) {
            scored.sortedByDescending { it.third }.map { it.second }
        } else {
            return spreadChunksAcrossDocument(allChunks, maxChars)
        }

        val selected = mutableListOf<DarajaAiDocChunk>()
        var usedChars = 0
        for (chunk in ranked) {
            val cost = chunk.text.length + 24
            if (selected.isEmpty() || usedChars + cost <= maxChars) {
                selected.add(chunk)
                usedChars += cost
            }
            if (usedChars >= maxChars - 120) break
        }
        return selected.sortedBy { it.pageNumber }
    }

    private fun spreadChunksAcrossDocument(
        allChunks: List<DarajaAiDocChunk>,
        maxChars: Int
    ): List<DarajaAiDocChunk> {
        val selected = mutableListOf<DarajaAiDocChunk>()
        val targetCount = (maxChars / 680).coerceIn(3, allChunks.size)
        val usedIndices = mutableSetOf<Int>()
        var usedChars = 0

        if (targetCount == 1) {
            return listOf(allChunks.first())
        }
        for (slot in 0 until targetCount) {
            val idx = ((slot.toDouble() / (targetCount - 1).toDouble()) * (allChunks.size - 1)).toInt()
            if (!usedIndices.add(idx)) continue
            val chunk = allChunks[idx]
            val cost = chunk.text.length + 24
            if (selected.isNotEmpty() && usedChars + cost > maxChars) continue
            selected.add(chunk)
            usedChars += cost
        }
        return selected.sortedBy { it.pageNumber }
    }

    private fun tokenize(text: String): List<String> {
        if (text.isBlank()) return emptyList()
        return TOKEN_SPLIT_REGEX.split(normalizeCitationDigits(text).lowercase())
            .asSequence()
            .map { it.trim() }
            .filter { it.length >= 2 && it !in STOP_WORDS }
            .map { normalizeSimpleArabicPrefix(it) }
            .toList()
    }

    private fun normalizeSimpleArabicPrefix(token: String): String {
        return when {
            token.length > 4 && token.startsWith("ال") -> token.removePrefix("ال")
            token.length > 5 && token.startsWith("وال") -> token.removePrefix("وال")
            else -> token
        }
    }

    fun buildGroundedDocumentBlock(
        doc: DarajaAiDocument,
        chunks: List<DarajaAiDocChunk>,
        language: DarajaAiLanguage
    ): String {
        val citeTag = when (language) {
            DarajaAiLanguage.AR, DarajaAiLanguage.DZ_DARJA -> "[ص. X]"
            DarajaAiLanguage.FR, DarajaAiLanguage.EN -> "[p. X]"
        }
        return buildString {
            append("ATTACHED STUDY DOCUMENT (PRIMARY SOURCE): \"")
            append(doc.title)
            append("\" (")
            append(doc.pageCount)
            append(" pages)\n")
            if (doc.isPageCountTruncated) {
                append("Note: Only the first ${DarajaAiStore.MAX_PDF_PAGES} pages were indexed.\n")
            }
            append("STRICT GROUNDING RULES:\n")
            append("1. Answer strictly using the [Page X] excerpts below.\n")
            append("2. Cite every factual claim with exact page marker format ")
            append(citeTag)
            append(" matching the excerpt's page number.\n")
            append("3. If the requested information is NOT present in these excerpts, say so honestly instead of guessing.\n")
            append("4. Do NOT fabricate quotes, page numbers, or formulas.\n\n")
            append("DOCUMENT EXCERPTS:\n")
            for (chunk in chunks) {
                append("[Page ${chunk.pageNumber}]\n")
                append(chunk.text)
                append("\n\n")
            }
        }.trim()
    }

    fun buildSmartSummaryPrompt(
        doc: DarajaAiDocument,
        language: DarajaAiLanguage
    ): String = when (language) {
        DarajaAiLanguage.AR ->
            "قدّم ملخصاً ذكياً ومنظماً لمستند «${doc.title}» اعتماداً فقط على المقتطفات المرفقة، مع تقسيم الإجابة إلى 4 أقسام واضحة:\n" +
                "1. الأفكار الرئيسية\n" +
                "2. التعريفات المهمة\n" +
                "3. القوانين أو الصيغ الأساسية\n" +
                "4. نقاط متوقعة للامتحان\n" +
                "أضف مرجع الصفحة بصيغة [ص. X] بعد كل معلومة."
        DarajaAiLanguage.DZ_DARJA ->
            "ديرلي ملخص ذكي ومنظم للـ PDF «${doc.title}» اعتماداً غير على المقاطع المرفقة، في 4 أقسام واضحة:\n" +
                "1. الأفكار الرئيسية\n" +
                "2. التعريفات المهمة\n" +
                "3. القوانين ولا الصيغ الأساسية\n" +
                "4. نقاط يقدروا يطيحو في الامتحان\n" +
                "وزيد رقم الصفحة بصيغة [ص. X] بعد كل فكرة."
        DarajaAiLanguage.FR ->
            "Fais un résumé intelligent et structuré du document « ${doc.title} » uniquement à partir des extraits fournis, en 4 sections claires :\n" +
                "1. Idées clés\n" +
                "2. Définitions essentielles\n" +
                "3. Formules / règles importantes\n" +
                "4. Points probables d'examen\n" +
                "Ajoute une citation de page au format [p. X] après chaque fait."
        DarajaAiLanguage.EN ->
            "Create a structured Smart Summary of \"${doc.title}\" strictly from the provided excerpts, organized into 4 clear sections:\n" +
                "1. Key Ideas\n" +
                "2. Important Definitions\n" +
                "3. Formulas / Core Rules\n" +
                "4. Likely Exam Points\n" +
                "Include a page citation [p. X] after every factual claim."
    }
}
