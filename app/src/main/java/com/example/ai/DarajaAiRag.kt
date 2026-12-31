package com.example.ai

import kotlin.math.ln

/**
 * On-device retrieval & Smart Summary builder for Daraja AI.
 * - Full documents fitting within [MAX_FULL_DOC_CHARS] (48,000 chars) are sent completely with [Page X] headers.
 * - On broad overview/summary queries over larger docs, allocates a proportional per-page budget
 *   so every single page is represented instead of stopping at pages 1–3.
 * - Targeted questions over huge docs use [MAX_RETRIEVAL_CHARS] (24,000 chars) with TF/IDF + page-number boost.
 */
object DarajaAiRag {

    const val MAX_FULL_DOC_CHARS = 48_000
    const val MAX_RETRIEVAL_CHARS = 24_000
    private const val DEFAULT_CHUNK_TARGET = 800
    private const val DEFAULT_CHUNK_OVERLAP = 100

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

    private val BROAD_EXPLAIN_INTENT_REGEX = Regex(
        """(résum|resum|synth[èe]s|summary|summari|overview|explain|explique|comprehend|tout\s+le|entier|full\s+doc|key\s+points|exam\s+points|quiz|qcm|flashcard|ملخص|لخص|تلخيص|خلاصة|اشرح|شرح|فهمني|فهم|كامل|أهم\s+الأفكار|نقاط\s+الامتحان|lakhis|molakhas|fahamni)""",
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
        val safeTarget = chunkTargetChars.coerceIn(250, 1600)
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
        val nonEmptyPages = doc.pages
            .map { it.copy(text = it.text.replace("\r\n", "\n").trim()) }
            .filter { it.text.isNotEmpty() }
            .sortedBy { it.pageNumber }
        if (nonEmptyPages.isEmpty()) return emptyList()

        // 1. If the entire document fits inside MAX_FULL_DOC_CHARS (48,000), send EVERY extracted page in full!
        val fullDocLen = nonEmptyPages.sumOf { it.text.length + 20 }
        if (fullDocLen <= MAX_FULL_DOC_CHARS) {
            return nonEmptyPages.map {
                DarajaAiDocChunk(
                    docId = doc.id,
                    docTitle = doc.title,
                    pageNumber = it.pageNumber,
                    text = it.text
                )
            }
        }

        val explicitPages = EXPLICIT_PAGE_REGEX.findAll(query)
            .mapNotNull { normalizeCitationDigits(it.groupValues[1]).toIntOrNull() }
            .filter { it in 1..doc.pageCount }
            .toSet()

        val trimmedQuery = query.trim()
        val isBroadQuery = BROAD_EXPLAIN_INTENT_REGEX.containsMatchIn(trimmedQuery) ||
            trimmedQuery.length <= 18

        // 2. Broad overview / summary / short prompts ("اشرح لي", "لخص", "résume", "explain")
        // over huge docs (> 48,000 chars): include proportional excerpts from EVERY page!
        if (isBroadQuery && explicitPages.isEmpty()) {
            return proportionalAllPagesExcerpts(doc, nonEmptyPages, MAX_FULL_DOC_CHARS)
        }

        // 3. Targeted question over a large doc (> 48,000 chars): TF/IDF + page boost within MAX_RETRIEVAL_CHARS (24,000).
        val allChunks = buildChunks(doc)
        if (allChunks.isEmpty()) return emptyList()

        val queryTokens = tokenize(trimmedQuery)
        val docFreq = mutableMapOf<String, Int>()
        val chunkTokensList = allChunks.map { chunk ->
            val tokens = tokenize(chunk.text)
            tokens.toSet().forEach { t -> docFreq[t] = (docFreq[t] ?: 0) + 1 }
            tokens
        }
        val numDocs = allChunks.size.toDouble()
        val normalizedPhrase = trimmedQuery.lowercase().takeIf { it.length in 5..60 }

        val scored = allChunks.mapIndexed { idx, chunk ->
            var score = 0.0
            if (chunk.pageNumber in explicitPages) {
                score += 120.0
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
                score += 10.0
            }
            score += (1.0 / (idx + 20.0))
            Triple(idx, chunk, score)
        }

        val hasPositiveMatch = explicitPages.isNotEmpty() || scored.any { it.third >= 0.5 }
        if (!hasPositiveMatch) {
            return proportionalAllPagesExcerpts(doc, nonEmptyPages, maxChars)
        }

        val ranked = scored.sortedByDescending { it.third }.map { it.second }
        val selected = mutableListOf<DarajaAiDocChunk>()
        var usedChars = 0
        for (chunk in ranked) {
            val cost = chunk.text.length + 24
            if (selected.isEmpty() || usedChars + cost <= maxChars) {
                selected.add(chunk)
                usedChars += cost
            }
            if (usedChars >= maxChars - 160) break
        }
        return selected.sortedBy { it.pageNumber }
    }

    /**
     * Distributes budget proportionally across every single non-empty page so broad summaries
     * and explanations cover the entire document from page 1 to the final page.
     */
    private fun proportionalAllPagesExcerpts(
        doc: DarajaAiDocument,
        nonEmptyPages: List<DarajaAiDocPage>,
        maxChars: Int
    ): List<DarajaAiDocChunk> {
        val overheadPerPage = 18
        val availableBudget = (maxChars - nonEmptyPages.size * overheadPerPage).coerceAtLeast(nonEmptyPages.size * 120)
        val totalLen = nonEmptyPages.sumOf { it.text.length }.coerceAtLeast(1)
        val minPerPage = (availableBudget / (nonEmptyPages.size * 2)).coerceIn(80, 320)

        return nonEmptyPages.map { page ->
            val share = ((page.text.length.toDouble() / totalLen.toDouble()) * availableBudget).toInt()
            val target = share.coerceAtLeast(minPerPage).coerceAtMost(page.text.length)
            val excerpt = if (page.text.length <= target) {
                page.text
            } else {
                // Keep opening (70%) + closing (30%) so definitions and concluding rules both survive
                val headLen = ((target * 7) / 10).coerceAtLeast(40)
                val tailLen = (target - headLen - 5).coerceAtLeast(20)
                val head = page.text.substring(0, headLen).substringBeforeLast(' ', page.text.substring(0, headLen)).trim()
                val tailRaw = page.text.substring((page.text.length - tailLen).coerceAtLeast(headLen))
                val tail = tailRaw.substringAfter(' ', tailRaw).trim()
                "$head … $tail"
            }
            DarajaAiDocChunk(
                docId = doc.id,
                docTitle = doc.title,
                pageNumber = page.pageNumber,
                text = excerpt
            )
        }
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
        val coveredPages = chunks.map { it.pageNumber }.distinct().sorted()
        return buildString {
            append("ATTACHED STUDY DOCUMENT (PRIMARY SOURCE): \"")
            append(doc.title)
            append("\" (")
            append(doc.pageCount)
            append(" total pages; ")
            append(coveredPages.size)
            append(" pages provided below)\n")
            if (doc.isPageCountTruncated) {
                append("Note: Only the first ${DarajaAiStore.MAX_PDF_PAGES} pages were extracted.\n")
            }
            append("STRICT TUTOR & GROUNDING RULES:\n")
            append("1. Understand the student's exact question context (this attached document, their anonymized academic profile/modules, and the conversation history).\n")
            append("2. Never stall, refuse, or ask unnecessary clarifying questions on short prompts like \"اشرح لي\" / \"explique\" / \"explain\" — immediately deliver a clear, complete, thorough, well-structured explanation covering the whole document.\n")
            append("3. Answer strictly from the [Page X] content below and cite every factual claim using exact format ")
            append(citeTag)
            append(".\n")
            append("4. Keep scientific and technical terms exact in their original notation/language when clearer.\n")
            append("5. Avoid Markdown pipe tables (| col | col |); prefer crisp headings and concise bullet lists for comfortable mobile reading.\n")
            append("6. If something asked is genuinely NOT in these pages, say so honestly instead of fabricating quotes, page numbers, or formulas.\n\n")
            append("DOCUMENT CONTENT:\n")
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
            "قدّم ملخصاً ذكياً وشاملاً ومنظماً لكامل مستند «${doc.title}» (${doc.pageCount} صفحات) اعتماداً على المحتوى المرفق، بدون استخدام جداول Markdown، مع تقسيم الإجابة إلى 4 أقسام واضحة وكاملة:\n" +
                "## 1. الأفكار الرئيسية\n" +
                "## 2. التعريفات المهمة\n" +
                "## 3. القوانين والصيغ الأساسية\n" +
                "## 4. نقاط متوقعة للامتحان\n" +
                "أضف مرجع الصفحة بصيغة [ص. X] بعد كل معلومة."
        DarajaAiLanguage.DZ_DARJA ->
            "ديرلي ملخص ذكي وشامل لكامل الـ PDF «${doc.title}» (${doc.pageCount} صفحات) اعتماداً على المقاطع المرفقة، بدون جداول Markdown، في 4 أقسام واضحة:\n" +
                "## 1. الأفكار الرئيسية\n" +
                "## 2. التعريفات المهمة\n" +
                "## 3. القوانين والصيغ الأساسية\n" +
                "## 4. نقاط يقدروا يطيحو في الامتحان\n" +
                "وزيد رقم الصفحة بصيغة [ص. X] بعد كل فكرة."
        DarajaAiLanguage.FR ->
            "Fais un résumé intelligent, complet et structuré de l'ensemble du document « ${doc.title} » (${doc.pageCount} pages) à partir des extraits fournis, sans tableaux Markdown, en 4 sections claires :\n" +
                "## 1. Idées clés\n" +
                "## 2. Définitions essentielles\n" +
                "## 3. Formules / règles importantes\n" +
                "## 4. Points probables d'examen\n" +
                "Ajoute une citation de page au format [p. X] après chaque fait."
        DarajaAiLanguage.EN ->
            "Create a complete, structured Smart Summary covering all of \"${doc.title}\" (${doc.pageCount} pages) from the provided content, without Markdown pipe tables, organized into 4 clear sections:\n" +
                "## 1. Key Ideas\n" +
                "## 2. Important Definitions\n" +
                "## 3. Formulas / Core Rules\n" +
                "## 4. Likely Exam Points\n" +
                "Include a page citation [p. X] after every factual claim."
    }
}
