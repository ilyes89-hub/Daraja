package com.example.api

/**
 * Computes an optional, clearly-labeled "Estimate – not official" average
 * ONLY from official coefficients and published grades in the server response.
 *
 * Rules:
 * - Never replaces official averages (`AcademicTranscript.moyenneSemestre` / `moyenne`).
 * - Never fills unpublished grades with 0. If a module has no published exam mark or CC mark
 *   required by its official weights, or if its official coefficient is missing/null,
 *   it is excluded from the published subset and marked incomplete.
 */
data class ModuleEstimateItem(
    val subjectLabelFr: String,
    val subjectLabelAr: String,
    val periodLabelFr: String,
    val periodLabelAr: String,
    val subjectCoefficient: Double?,
    val examMark: Double?,
    val ccMark: Double?,
    val examWeight: Double?,
    val ccWeight: Double?,
    val estimatedModuleAverage: Double?,
    val isComplete: Boolean
)

data class SemesterEstimateResult(
    val items: List<ModuleEstimateItem>,
    val estimatedAverage: Double?,
    val totalPublishedCoefficients: Double,
    val totalAllCoefficients: Double,
    val completeModulesCount: Int,
    val totalModulesCount: Int
)

object EstimatedAverageCalculator {

    fun computeEstimate(
        examResults: List<ExamResult>,
        continuousAssessments: List<ContinuousAssessment>,
        courseCoefficients: List<CourseCoefficient>
    ): SemesterEstimateResult {
        val items = mutableListOf<ModuleEstimateItem>()

        for (exam in examResults) {
            val matchingCoeff = courseCoefficients.firstOrNull {
                it.mcLibelleFr.equals(exam.mcLibelleFr, ignoreCase = true) ||
                    it.mcLibelleAr == exam.mcLibelleAr
            }
            val matchingCcs = continuousAssessments.filter {
                it.rattachementMcMcLibelleFr.equals(exam.mcLibelleFr, ignoreCase = true) ||
                    it.rattachementMcMcLibelleAr == exam.mcLibelleAr
            }
            val publishedCcNotes = matchingCcs.mapNotNull { it.note?.numericValue }
            val ccAvg = if (publishedCcNotes.isNotEmpty()) {
                publishedCcNotes.average()
            } else {
                null
            }

            val exMark = exam.noteExamen?.numericValue
            val subjCoeff = exam.rattachementMcCoefficient?.numericValue

            val wEx = matchingCoeff?.coefficientExamen?.numericValue
            val wCc = matchingCoeff?.coefficientControleContinu?.numericValue
            val wCi = matchingCoeff?.coefficientControleIntermediaire?.numericValue ?: 0.0

            val moduleAvg: Double?
            val isComplete: Boolean

            if (subjCoeff == null || subjCoeff <= 0.0) {
                moduleAvg = null
                isComplete = false
            } else if (wEx != null && wCc != null && (wEx + wCc + wCi) > 0.0) {
                val totalWeight = wEx + wCc + wCi
                if (wCc + wCi == 0.0) {
                    if (exMark != null) {
                        moduleAvg = exMark
                        isComplete = true
                    } else {
                        moduleAvg = null
                        isComplete = false
                    }
                } else if (wEx == 0.0) {
                    if (ccAvg != null) {
                        moduleAvg = ccAvg
                        isComplete = true
                    } else {
                        moduleAvg = null
                        isComplete = false
                    }
                } else {
                    if (exMark != null && ccAvg != null) {
                        moduleAvg = (exMark * wEx + ccAvg * (wCc + wCi)) / totalWeight
                        isComplete = true
                    } else {
                        moduleAvg = null
                        isComplete = false
                    }
                }
            } else {
                if (matchingCcs.isEmpty() && exMark != null) {
                    moduleAvg = exMark
                    isComplete = true
                } else {
                    moduleAvg = null
                    isComplete = false
                }
            }

            items.add(
                ModuleEstimateItem(
                    subjectLabelFr = exam.mcLibelleFr,
                    subjectLabelAr = exam.mcLibelleAr,
                    periodLabelFr = matchingCoeff?.periodeLibelleFr ?: exam.planningSessionIntitule,
                    periodLabelAr = matchingCoeff?.periodeLibelleAr ?: exam.planningSessionIntitule,
                    subjectCoefficient = subjCoeff,
                    examMark = exMark,
                    ccMark = ccAvg,
                    examWeight = wEx,
                    ccWeight = if (wCc != null) wCc + wCi else null,
                    estimatedModuleAverage = moduleAvg,
                    isComplete = isComplete
                )
            )
        }

        val completeItems = items.filter {
            it.isComplete && it.estimatedModuleAverage != null && (it.subjectCoefficient ?: 0.0) > 0.0
        }
        val totalPublishedCoeff = completeItems.sumOf { it.subjectCoefficient ?: 0.0 }
        val totalAllCoeff = items.sumOf { it.subjectCoefficient ?: 0.0 }

        val weightedAvg = if (totalPublishedCoeff > 0.0) {
            completeItems.sumOf { it.estimatedModuleAverage!! * (it.subjectCoefficient ?: 0.0) } / totalPublishedCoeff
        } else {
            null
        }

        return SemesterEstimateResult(
            items = items,
            estimatedAverage = weightedAvg,
            totalPublishedCoefficients = totalPublishedCoeff,
            totalAllCoefficients = totalAllCoeff,
            completeModulesCount = completeItems.size,
            totalModulesCount = items.size
        )
    }
}
