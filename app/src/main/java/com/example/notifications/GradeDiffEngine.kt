package com.example.notifications

import com.example.api.AcademicTranscript
import com.example.api.ContinuousAssessment
import com.example.api.ExamResult
import kotlin.math.min
import kotlin.math.pow
import kotlin.random.Random

/**
 * Represents a verified grade change detected between the last verified cache
 * and a newly validated server response.
 */
enum class GradeChangeKind {
    EXAM_NEWLY_PUBLISHED,
    EXAM_UPDATED,
    CC_NEWLY_PUBLISHED,
    CC_UPDATED,
    TRANSCRIPT_AVERAGE_PUBLISHED,
    TRANSCRIPT_AVERAGE_UPDATED
}

data class GradeDiffNotification(
    val kind: GradeChangeKind,
    val subjectLabelFr: String,
    val subjectLabelAr: String,
    val previousRawValue: String?,
    val newRawValue: String
)

/**
 * Pure, deterministic diff engine and background check scheduler for new-grade notifications.
 *
 * Rules Enforced:
 * - Notifies ONLY when a published value differs from the last verified cache.
 * - Never notifies when a value is still unpublished (`null`).
 * - Periodic background check interval: 30–60 min with random jitter.
 * - Exponential backoff on server errors.
 */
object GradeDiffEngine {

    /**
     * Compares previous verified exam results with newly validated exam results.
     * Only emits a notification when `newExam.noteExamen` is non-null AND either:
     * - It was previously null/absent in the verified cache (newly published), OR
     * - Its verbatim `rawText` differs from the previous verified `rawText` (e.g. updated after appeal).
     */
    fun diffExamResults(
        previousCache: List<ExamResult>,
        latestVerified: List<ExamResult>
    ): List<GradeDiffNotification> {
        val prevById = previousCache.associateBy { it.id }
        val notifications = mutableListOf<GradeDiffNotification>()

        for (exam in latestVerified) {
            val newMark = exam.noteExamen ?: continue // Unpublished -> never notify
            val prevExam = prevById[exam.id]
            val prevMark = prevExam?.noteExamen

            if (prevExam == null || prevMark == null) {
                notifications.add(
                    GradeDiffNotification(
                        kind = GradeChangeKind.EXAM_NEWLY_PUBLISHED,
                        subjectLabelFr = exam.mcLibelleFr,
                        subjectLabelAr = exam.mcLibelleAr,
                        previousRawValue = null,
                        newRawValue = newMark.rawText
                    )
                )
            } else if (prevMark.rawText != newMark.rawText) {
                notifications.add(
                    GradeDiffNotification(
                        kind = GradeChangeKind.EXAM_UPDATED,
                        subjectLabelFr = exam.mcLibelleFr,
                        subjectLabelAr = exam.mcLibelleAr,
                        previousRawValue = prevMark.rawText,
                        newRawValue = newMark.rawText
                    )
                )
            }
        }
        return notifications
    }

    /**
     * Compares previous verified continuous assessments (TD/TP/PRJ) with newly validated ones.
     */
    fun diffContinuousAssessments(
        previousCache: List<ContinuousAssessment>,
        latestVerified: List<ContinuousAssessment>
    ): List<GradeDiffNotification> {
        val prevById = previousCache.associateBy { it.id }
        val notifications = mutableListOf<GradeDiffNotification>()

        for (cc in latestVerified) {
            val newNote = cc.note ?: continue // Unpublished -> never notify
            val prevCc = prevById[cc.id]
            val prevNote = prevCc?.note

            if (prevCc == null || prevNote == null) {
                notifications.add(
                    GradeDiffNotification(
                        kind = GradeChangeKind.CC_NEWLY_PUBLISHED,
                        subjectLabelFr = "${cc.rattachementMcMcLibelleFr} (${cc.apCode})",
                        subjectLabelAr = "${cc.rattachementMcMcLibelleAr} (${cc.apCode})",
                        previousRawValue = null,
                        newRawValue = newNote.rawText
                    )
                )
            } else if (prevNote.rawText != newNote.rawText) {
                notifications.add(
                    GradeDiffNotification(
                        kind = GradeChangeKind.CC_UPDATED,
                        subjectLabelFr = "${cc.rattachementMcMcLibelleFr} (${cc.apCode})",
                        subjectLabelAr = "${cc.rattachementMcMcLibelleAr} (${cc.apCode})",
                        previousRawValue = prevNote.rawText,
                        newRawValue = newNote.rawText
                    )
                )
            }
        }
        return notifications
    }

    /**
     * Compares previous verified semester transcripts with newly validated transcripts.
     */
    fun diffTranscripts(
        previousCache: List<AcademicTranscript>,
        latestVerified: List<AcademicTranscript>
    ): List<GradeDiffNotification> {
        val prevById = previousCache.associateBy { it.id }
        val notifications = mutableListOf<GradeDiffNotification>()

        for (tr in latestVerified) {
            val newAvg = tr.moyenneSemestre ?: tr.moyenne ?: continue
            val prevTr = prevById[tr.id]
            val prevAvg = prevTr?.moyenneSemestre ?: prevTr?.moyenne

            if (prevTr == null || prevAvg == null) {
                notifications.add(
                    GradeDiffNotification(
                        kind = GradeChangeKind.TRANSCRIPT_AVERAGE_PUBLISHED,
                        subjectLabelFr = tr.periodeLibelleFr,
                        subjectLabelAr = tr.periodeLibelleAr,
                        previousRawValue = null,
                        newRawValue = newAvg.rawText
                    )
                )
            } else if (prevAvg.rawText != newAvg.rawText) {
                notifications.add(
                    GradeDiffNotification(
                        kind = GradeChangeKind.TRANSCRIPT_AVERAGE_UPDATED,
                        subjectLabelFr = tr.periodeLibelleFr,
                        subjectLabelAr = tr.periodeLibelleAr,
                        previousRawValue = prevAvg.rawText,
                        newRawValue = newAvg.rawText
                    )
                )
            }
        }
        return notifications
    }

    /**
     * Computes the next background check delay in milliseconds:
     * - Normal operation (consecutiveServerErrors == 0): random interval in [30 min, 60 min] with jitter.
     * - On server errors (consecutiveServerErrors > 0): exponential backoff starting at 60 min
     *   up to a maximum of 6 hours, plus random jitter.
     */
    fun computeNextCheckDelayMs(
        consecutiveServerErrors: Int,
        random: Random = Random.Default
    ): Long {
        val minIntervalMs = 30L * 60L * 1000L // 30 minutes
        val maxIntervalMs = 60L * 60L * 1000L // 60 minutes

        if (consecutiveServerErrors <= 0) {
            return random.nextLong(minIntervalMs, maxIntervalMs + 1L)
        }

        val maxBackoffMs = 6L * 60L * 60L * 1000L // 6 hours cap
        val multiplier = 2.0.pow(min(consecutiveServerErrors, 6).toDouble()).toLong()
        val baseBackoff = min(minIntervalMs * multiplier, maxBackoffMs)
        val jitterMs = random.nextLong(0L, 5L * 60L * 1000L + 1L) // up to 5 min jitter
        return min(baseBackoff + jitterMs, maxBackoffMs)
    }
}
