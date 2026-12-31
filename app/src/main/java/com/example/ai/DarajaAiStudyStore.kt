package com.example.ai

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class DarajaAiStudyData(
    val quizzes: List<DarajaQuizSession> = emptyList(),
    val decks: List<DarajaFlashcardDeck> = emptyList()
)

/**
 * Atomic JSON persistence for Phase 3 quizzes and SM-2 flashcard decks under
 * `context.filesDir/daraja_ai/study_data.json`.
 * Automatically excluded from cloud backup and wiped by `DarajaAiStore.clearAllOnLogout()`.
 */
object DarajaAiStudyStore {
    private const val STUDY_FILE_NAME = "study_data.json"
    private const val MAX_QUIZZES = 20
    private const val MAX_DECKS = 20

    private fun studyFile(context: Context): File =
        File(DarajaAiStore.storeDir(context), STUDY_FILE_NAME)

    fun load(context: Context): DarajaAiStudyData {
        val file = studyFile(context)
        if (!file.exists()) return DarajaAiStudyData()
        return runCatching {
            val root = JSONObject(file.readText(Charsets.UTF_8))
            val quizzes = parseQuizzes(root.optJSONArray("quizzes"))
            val decks = parseDecks(root.optJSONArray("decks"))
            DarajaAiStudyData(
                quizzes = quizzes.sortedByDescending { it.createdAtMs },
                decks = decks.sortedByDescending { it.createdAtMs }
            )
        }.getOrDefault(DarajaAiStudyData())
    }

    @Synchronized
    fun save(context: Context, data: DarajaAiStudyData): Boolean {
        val root = JSONObject().apply {
            put("quizzes", serializeQuizzes(data.quizzes.sortedByDescending { it.createdAtMs }.take(MAX_QUIZZES)))
            put("decks", serializeDecks(data.decks.sortedByDescending { it.createdAtMs }.take(MAX_DECKS)))
        }
        return DarajaAiStore.writeAtomicBytes(studyFile(context), root.toString().toByteArray(Charsets.UTF_8))
    }

    @Synchronized
    fun upsertQuiz(context: Context, quiz: DarajaQuizSession): DarajaAiStudyData {
        val current = load(context)
        val updated = listOf(quiz) + current.quizzes.filterNot { it.id == quiz.id }
        val next = current.copy(quizzes = updated.take(MAX_QUIZZES))
        save(context, next)
        return next
    }

    @Synchronized
    fun deleteQuiz(context: Context, quizId: String): DarajaAiStudyData {
        val current = load(context)
        val next = current.copy(quizzes = current.quizzes.filterNot { it.id == quizId })
        save(context, next)
        return next
    }

    @Synchronized
    fun upsertDeck(context: Context, deck: DarajaFlashcardDeck): DarajaAiStudyData {
        val current = load(context)
        val updated = listOf(deck) + current.decks.filterNot { it.id == deck.id }
        val next = current.copy(decks = updated.take(MAX_DECKS))
        save(context, next)
        return next
    }

    @Synchronized
    fun deleteDeck(context: Context, deckId: String): DarajaAiStudyData {
        val current = load(context)
        val next = current.copy(decks = current.decks.filterNot { it.id == deckId })
        save(context, next)
        return next
    }

    private fun parseQuizzes(arr: JSONArray?): List<DarajaQuizSession> {
        if (arr == null) return emptyList()
        val out = mutableListOf<DarajaQuizSession>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val id = obj.optString("id", "").takeIf { it.isNotBlank() } ?: continue
            val title = obj.optString("title", "Quiz").ifBlank { "Quiz" }
            val qArr = obj.optJSONArray("questions") ?: continue
            val questions = mutableListOf<DarajaQuizQuestion>()
            for (j in 0 until qArr.length()) {
                val qObj = qArr.optJSONObject(j) ?: continue
                val qText = qObj.optString("question", "").trim()
                val optArr = qObj.optJSONArray("options") ?: continue
                val options = mutableListOf<String>()
                for (k in 0 until optArr.length()) {
                    options.add(optArr.optString(k, ""))
                }
                val correctIdx = qObj.optInt("correctIndex", -1)
                if (qText.isBlank() || options.size != 4 || correctIdx !in 0..3) continue
                questions.add(
                    DarajaQuizQuestion(
                        id = qObj.optString("id", "").ifBlank { "${id}_$j" },
                        question = qText,
                        options = options,
                        correctIndex = correctIdx,
                        explanation = qObj.optString("explanation", ""),
                        pageNumber = if (qObj.has("pageNumber") && !qObj.isNull("pageNumber")) qObj.optInt("pageNumber") else null
                    )
                )
            }
            if (questions.isEmpty()) continue
            out.add(
                DarajaQuizSession(
                    id = id,
                    title = title,
                    sourceDocId = obj.optString("sourceDocId", "").takeIf { it.isNotBlank() },
                    sourceDocTitle = obj.optString("sourceDocTitle", "").takeIf { it.isNotBlank() },
                    createdAtMs = obj.optLong("createdAtMs", System.currentTimeMillis()),
                    questions = questions,
                    bestScore = obj.optInt("bestScore", 0),
                    lastScore = obj.optInt("lastScore", 0),
                    attemptCount = obj.optInt("attemptCount", 0)
                )
            )
        }
        return out
    }

    private fun parseDecks(arr: JSONArray?): List<DarajaFlashcardDeck> {
        if (arr == null) return emptyList()
        val out = mutableListOf<DarajaFlashcardDeck>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val id = obj.optString("id", "").takeIf { it.isNotBlank() } ?: continue
            val title = obj.optString("title", "Deck").ifBlank { "Deck" }
            val cArr = obj.optJSONArray("cards") ?: continue
            val cards = mutableListOf<DarajaFlashcard>()
            for (j in 0 until cArr.length()) {
                val cObj = cArr.optJSONObject(j) ?: continue
                val front = cObj.optString("front", "").trim()
                val back = cObj.optString("back", "").trim()
                if (front.isEmpty() || back.isEmpty()) continue
                cards.add(
                    DarajaFlashcard(
                        id = cObj.optString("id", "").ifBlank { "${id}_$j" },
                        front = front,
                        back = back,
                        pageNumber = if (cObj.has("pageNumber") && !cObj.isNull("pageNumber")) cObj.optInt("pageNumber") else null,
                        intervalDays = cObj.optInt("intervalDays", 0).coerceAtLeast(0),
                        easeFactor = cObj.optDouble("easeFactor", 2.5).coerceAtLeast(1.3),
                        repetitions = cObj.optInt("repetitions", 0).coerceAtLeast(0),
                        nextReviewAtMillis = cObj.optLong("nextReviewAtMillis", 0L).coerceAtLeast(0L)
                    )
                )
            }
            if (cards.isEmpty()) continue
            out.add(
                DarajaFlashcardDeck(
                    id = id,
                    title = title,
                    sourceDocId = obj.optString("sourceDocId", "").takeIf { it.isNotBlank() },
                    sourceDocTitle = obj.optString("sourceDocTitle", "").takeIf { it.isNotBlank() },
                    createdAtMs = obj.optLong("createdAtMs", System.currentTimeMillis()),
                    cards = cards
                )
            )
        }
        return out
    }

    private fun serializeQuizzes(quizzes: List<DarajaQuizSession>): JSONArray {
        val arr = JSONArray()
        for (q in quizzes) {
            val qArr = JSONArray()
            for (item in q.questions) {
                val oArr = JSONArray()
                item.options.forEach { oArr.put(it) }
                qArr.put(
                    JSONObject().apply {
                        put("id", item.id)
                        put("question", item.question)
                        put("options", oArr)
                        put("correctIndex", item.correctIndex)
                        put("explanation", item.explanation)
                        if (item.pageNumber != null) put("pageNumber", item.pageNumber)
                    }
                )
            }
            arr.put(
                JSONObject().apply {
                    put("id", q.id)
                    put("title", q.title)
                    if (q.sourceDocId != null) put("sourceDocId", q.sourceDocId)
                    if (q.sourceDocTitle != null) put("sourceDocTitle", q.sourceDocTitle)
                    put("createdAtMs", q.createdAtMs)
                    put("bestScore", q.bestScore)
                    put("lastScore", q.lastScore)
                    put("attemptCount", q.attemptCount)
                    put("questions", qArr)
                }
            )
        }
        return arr
    }

    private fun serializeDecks(decks: List<DarajaFlashcardDeck>): JSONArray {
        val arr = JSONArray()
        for (d in decks) {
            val cArr = JSONArray()
            for (c in d.cards) {
                cArr.put(
                    JSONObject().apply {
                        put("id", c.id)
                        put("front", c.front)
                        put("back", c.back)
                        if (c.pageNumber != null) put("pageNumber", c.pageNumber)
                        put("intervalDays", c.intervalDays)
                        put("easeFactor", c.easeFactor)
                        put("repetitions", c.repetitions)
                        put("nextReviewAtMillis", c.nextReviewAtMillis)
                    }
                )
            }
            arr.put(
                JSONObject().apply {
                    put("id", d.id)
                    put("title", d.title)
                    if (d.sourceDocId != null) put("sourceDocId", d.sourceDocId)
                    if (d.sourceDocTitle != null) put("sourceDocTitle", d.sourceDocTitle)
                    put("createdAtMs", d.createdAtMs)
                    put("cards", cArr)
                }
            )
        }
        return arr
    }
}
