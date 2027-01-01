package com.example.ai

import com.example.i18n.AppLanguage
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

data class DarajaQuizQuestion(
    val id: String = UUID.randomUUID().toString(),
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String = "",
    val pageNumber: Int? = null
)

data class DarajaQuizSession(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val sourceDocId: String? = null,
    val sourceDocTitle: String? = null,
    val createdAtMs: Long = System.currentTimeMillis(),
    val questions: List<DarajaQuizQuestion>,
    val bestScore: Int = 0,
    val lastScore: Int = 0,
    val attemptCount: Int = 0
)

data class DarajaFlashcard(
    val id: String = UUID.randomUUID().toString(),
    val front: String,
    val back: String,
    val pageNumber: Int? = null,
    val intervalDays: Int = 0,
    val easeFactor: Double = 2.5,
    val repetitions: Int = 0,
    val nextReviewAtMillis: Long = 0L
) {
    fun isDue(nowMs: Long = System.currentTimeMillis()): Boolean =
        nextReviewAtMillis <= nowMs
}

data class DarajaFlashcardDeck(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val sourceDocId: String? = null,
    val sourceDocTitle: String? = null,
    val createdAtMs: Long = System.currentTimeMillis(),
    val cards: List<DarajaFlashcard>
) {
    fun dueCount(nowMs: Long = System.currentTimeMillis()): Int =
        cards.count { it.isDue(nowMs) }
}

enum class Sm2Rating(val quality: Int) {
    AGAIN(1),
    HARD(3),
    GOOD(4),
    EASY(5);

    fun label(appLang: AppLanguage): String = when (this) {
        AGAIN -> when (appLang) {
            AppLanguage.ARABIC -> "مجدداً"
            AppLanguage.FRENCH -> "Revoir"
            AppLanguage.ENGLISH -> "Again"
        }
        HARD -> when (appLang) {
            AppLanguage.ARABIC -> "صعب"
            AppLanguage.FRENCH -> "Difficile"
            AppLanguage.ENGLISH -> "Hard"
        }
        GOOD -> when (appLang) {
            AppLanguage.ARABIC -> "جيد"
            AppLanguage.FRENCH -> "Bien"
            AppLanguage.ENGLISH -> "Good"
        }
        EASY -> when (appLang) {
            AppLanguage.ARABIC -> "سهل"
            AppLanguage.FRENCH -> "Facile"
            AppLanguage.ENGLISH -> "Easy"
        }
    }
}

private const val MINUTE_MS = 60_000L
private const val DAY_MS = 86_400_000L

/**
 * Simple, deterministic SM-2 spaced repetition scheduling update.
 */
internal fun applySm2Rating(
    card: DarajaFlashcard,
    rating: Sm2Rating,
    nowMs: Long = System.currentTimeMillis()
): DarajaFlashcard {
    val q = rating.quality
    val newEf = (card.easeFactor + (0.1 - (5 - q) * (0.08 + (5 - q) * 0.02))).coerceAtLeast(1.3)

    return if (q < 3) {
        // Forgotten: reset repetitions and bring back in 10 minutes
        card.copy(
            repetitions = 0,
            intervalDays = 0,
            easeFactor = newEf,
            nextReviewAtMillis = nowMs + 10L * MINUTE_MS
        )
    } else {
        val nextReps = card.repetitions + 1
        val baseInterval = when (nextReps) {
            1 -> if (rating == Sm2Rating.EASY) 4 else 1
            2 -> when (rating) {
                Sm2Rating.HARD -> 3
                Sm2Rating.EASY -> 8
                else -> 6
            }
            else -> {
                val raw = card.intervalDays.coerceAtLeast(1) * newEf
                val factor = when (rating) {
                    Sm2Rating.HARD -> 0.85
                    Sm2Rating.EASY -> 1.25
                    else -> 1.0
                }
                max(1, (raw * factor).roundToInt())
            }
        }.coerceAtMost(365)

        card.copy(
            repetitions = nextReps,
            intervalDays = baseInterval,
            easeFactor = newEf,
            nextReviewAtMillis = nowMs + baseInterval.toLong() * DAY_MS
        )
    }
}

internal fun previewSm2IntervalLabel(
    card: DarajaFlashcard,
    rating: Sm2Rating,
    appLang: AppLanguage
): String {
    val now = 0L
    val next = applySm2Rating(card, rating, nowMs = now)
    return if (next.intervalDays <= 0) {
        when (appLang) {
            AppLanguage.ARABIC -> "10 د"
            AppLanguage.FRENCH -> "10 min"
            AppLanguage.ENGLISH -> "10m"
        }
    } else {
        when (appLang) {
            AppLanguage.ARABIC -> "${next.intervalDays} ي"
            AppLanguage.FRENCH -> "${next.intervalDays} j"
            AppLanguage.ENGLISH -> "${next.intervalDays}d"
        }
    }
}

// --- Grounded Prompt Builders ---

internal fun buildQuizGenerationPrompt(
    topic: String,
    questionCount: Int,
    doc: DarajaAiDocument?,
    language: DarajaAiLanguage
): String {
    val langInstruction = when (language) {
        DarajaAiLanguage.AR -> "Write all questions, options, and explanations in Modern Standard Arabic (keeping exact scientific terms when clearer)."
        DarajaAiLanguage.DZ_DARJA -> "Write questions, options, and explanations in clear academic Arabic with light accessible phrasing."
        DarajaAiLanguage.FR -> "Rédige toutes les questions, options et explications en français clair."
        DarajaAiLanguage.EN -> "Write all questions, options, and explanations in clear English."
    }
    val sourceLine = if (doc != null && !doc.isScannedOrUnreadable) {
        "Source document: \"${doc.title}\" (${doc.pageCount} pages). Ground every question strictly in the provided [Page X] content and include the exact integer \"pageNumber\"."
    } else {
        "Topic: \"$topic\". Create accurate university-level multiple-choice questions."
    }

    return buildString {
        append("Generate exactly $questionCount multiple-choice (QCM) quiz questions.\n")
        append(sourceLine).append('\n')
        append(langInstruction).append('\n')
        append("Return ONLY a valid JSON array (no intro, no markdown prose outside JSON). Each element must match:\n")
        append("[{\"question\":\"...\",\"options\":[\"A\",\"B\",\"C\",\"D\"],\"correctIndex\":0,\"explanation\":\"...\",\"pageNumber\":1}]\n")
        append("Rules: exactly 4 distinct options per question, correctIndex is 0..3, concise accurate explanation, pageNumber is integer or null.")
    }
}

internal fun buildFlashcardsGenerationPrompt(
    topic: String,
    cardCount: Int,
    doc: DarajaAiDocument?,
    language: DarajaAiLanguage
): String {
    val langInstruction = when (language) {
        DarajaAiLanguage.AR -> "Write front and back in Modern Standard Arabic (keeping exact scientific terms when clearer)."
        DarajaAiLanguage.DZ_DARJA -> "Write front and back in clear academic Arabic with simple accessible explanations."
        DarajaAiLanguage.FR -> "Rédige le recto et le verso en français clair et concis."
        DarajaAiLanguage.EN -> "Write concise, accurate fronts and backs in English."
    }
    val sourceLine = if (doc != null && !doc.isScannedOrUnreadable) {
        "Source document: \"${doc.title}\" (${doc.pageCount} pages). Ground every card strictly in the provided [Page X] content and include the exact integer \"pageNumber\"."
    } else {
        "Topic: \"$topic\". Create high-yield university study flashcards."
    }

    return buildString {
        append("Generate exactly $cardCount high-yield study flashcards.\n")
        append(sourceLine).append('\n')
        append(langInstruction).append('\n')
        append("Return ONLY a valid JSON array (no intro, no markdown prose outside JSON). Each element must match:\n")
        append("[{\"front\":\"concise question or term\",\"back\":\"clear concise answer or formula\",\"pageNumber\":1}]\n")
        append("Rules: keep each front under 120 chars and each back clear and memorable, pageNumber is integer or null.")
    }
}

// --- Defensive JSON Parsers (strips markdown fences & stray prose safely) ---

private val THINK_BLOCK_REGEX = Regex("""<think>[\s\S]*?</think>""", RegexOption.IGNORE_CASE)

private fun extractJsonArraySubstring(raw: String): String? {
    var cleaned = THINK_BLOCK_REGEX.replace(raw, "").trim()
    // Strip ```json ... ``` or ``` ... ``` fences if present
    val fenceRegex = Regex("""```(?:json)?\s*([\s\S]*?)```""", RegexOption.IGNORE_CASE)
    val fenceMatch = fenceRegex.find(cleaned)
    if (fenceMatch != null) {
        cleaned = fenceMatch.groupValues[1].trim()
    }
    val start = cleaned.indexOf('[')
    val end = cleaned.lastIndexOf(']')
    if (start < 0 || end <= start) return null
    return cleaned.substring(start, end + 1)
}

internal fun parseQuizQuestionsFromAi(raw: String, maxPageNumber: Int? = null): List<DarajaQuizQuestion> {
    val jsonSlice = extractJsonArraySubstring(raw) ?: return emptyList()
    return runCatching {
        val arr = JSONArray(jsonSlice)
        val out = mutableListOf<DarajaQuizQuestion>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val question = obj.optString("question", "").trim()
            if (question.isEmpty()) continue

            val optArr = obj.optJSONArray("options") ?: continue
            val options = mutableListOf<String>()
            for (j in 0 until optArr.length()) {
                val opt = optArr.optString(j, "").trim()
                if (opt.isNotEmpty()) options.add(opt)
            }
            if (options.size < 4) continue
            val trimmedOptions = options.take(4)

            val rawIdx = obj.optInt("correctIndex", -1)
            if (rawIdx !in 0..3) continue

            val explanation = obj.optString("explanation", "").trim()
            val rawPage = if (obj.has("pageNumber") && !obj.isNull("pageNumber")) {
                obj.optInt("pageNumber", -1)
            } else -1
            val validPage = rawPage.takeIf { p ->
                p >= 1 && (maxPageNumber == null || p <= maxPageNumber)
            }

            out.add(
                DarajaQuizQuestion(
                    question = question,
                    options = trimmedOptions,
                    correctIndex = rawIdx,
                    explanation = explanation,
                    pageNumber = validPage
                )
            )
        }
        out.take(20)
    }.getOrDefault(emptyList())
}

internal fun parseFlashcardsFromAi(raw: String, maxPageNumber: Int? = null): List<DarajaFlashcard> {
    val jsonSlice = extractJsonArraySubstring(raw) ?: return emptyList()
    return runCatching {
        val arr = JSONArray(jsonSlice)
        val out = mutableListOf<DarajaFlashcard>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val front = obj.optString("front", "").trim()
            val back = obj.optString("back", "").trim()
            if (front.isEmpty() || back.isEmpty()) continue

            val rawPage = if (obj.has("pageNumber") && !obj.isNull("pageNumber")) {
                obj.optInt("pageNumber", -1)
            } else -1
            val validPage = rawPage.takeIf { p ->
                p >= 1 && (maxPageNumber == null || p <= maxPageNumber)
            }

            out.add(
                DarajaFlashcard(
                    front = front,
                    back = back,
                    pageNumber = validPage
                )
            )
        }
        out.take(20)
    }.getOrDefault(emptyList())
}
