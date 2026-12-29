package com.example.ui.screens

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.api.AcademicTranscript
import com.example.i18n.AppLanguage
import com.example.i18n.BidiText
import com.example.ui.components.Daraja3DPngIcon
import com.example.ui.components.GlassCard
import com.example.ui.components.darajaTactile
import com.example.ui.components.rememberDarajaTactileController
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDarajaPalette
import com.example.ui.theme.LocalDarajaStrings
import com.example.ui.theme.TabularGradeTextStyle
import com.example.viewmodel.DarajaUiState
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale
import java.util.UUID

/**
 * CC/Exam weighting ratios applicable ONLY to modules whose structure includes both
 * continuous assessment (TD and/or TP) and an exam (`TD_AND_EXAM`, `TP_AND_EXAM`, `TD_TP_AND_EXAM`).
 */
enum class GpaWeightPreset(
    val code: String,
    val examWeight: Double,
    val ccWeight: Double,
    val shortLabelAr: String,
    val shortLabelFr: String,
    val shortLabelEn: String
) {
    EXAM_60_CC_40("60_40", 0.60, 0.40, "60/40", "60/40", "60/40"),
    EXAM_50_CC_50("50_50", 0.50, 0.50, "50/50", "50/50", "50/50");

    fun next(): GpaWeightPreset = when (this) {
        EXAM_60_CC_40 -> EXAM_50_CC_50
        EXAM_50_CC_50 -> EXAM_60_CC_40
    }

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> shortLabelAr
        AppLanguage.FRENCH -> shortLabelFr
        AppLanguage.ENGLISH -> shortLabelEn
    }

    companion object {
        fun fromCode(code: String?): GpaWeightPreset = when (code) {
            EXAM_50_CC_50.code -> EXAM_50_CC_50
            else -> EXAM_60_CC_40
        }
    }
}

/**
 * Exact real evaluation structure of a module detected from PROGRES records
 * (`continuousAssessments`/`apCode`, `examResults`, `courseCoefficients`).
 */
enum class ModuleEvalStructure(
    val code: String,
    val defaultHasTd: Boolean,
    val defaultHasTp: Boolean,
    val hasExam: Boolean
) {
    EXAM_ONLY("exam_only", defaultHasTd = false, defaultHasTp = false, hasExam = true),
    TD_AND_EXAM("td_exam", defaultHasTd = true, defaultHasTp = false, hasExam = true),
    TP_AND_EXAM("tp_exam", defaultHasTd = false, defaultHasTp = true, hasExam = true),
    TD_TP_AND_EXAM("td_tp_exam", defaultHasTd = true, defaultHasTp = true, hasExam = true),
    CC_ONLY("cc_only", defaultHasTd = true, defaultHasTp = false, hasExam = false);

    val usesExamCcRatio: Boolean get() = hasExam && (defaultHasTd || defaultHasTp)

    fun badgeLabel(
        lang: AppLanguage,
        hasTd: Boolean = defaultHasTd,
        hasTp: Boolean = defaultHasTp
    ): String = when (this) {
        EXAM_ONLY -> when (lang) {
            AppLanguage.ARABIC -> "امتحان 100%"
            AppLanguage.FRENCH -> "Examen 100%"
            AppLanguage.ENGLISH -> "Exam 100%"
        }
        TD_AND_EXAM -> when (lang) {
            AppLanguage.ARABIC -> "TD + امتحان"
            AppLanguage.FRENCH -> "TD + Examen"
            AppLanguage.ENGLISH -> "TD + Exam"
        }
        TP_AND_EXAM -> when (lang) {
            AppLanguage.ARABIC -> "TP + امتحان"
            AppLanguage.FRENCH -> "TP + Examen"
            AppLanguage.ENGLISH -> "TP + Exam"
        }
        TD_TP_AND_EXAM -> when (lang) {
            AppLanguage.ARABIC -> "TD + TP + امتحان"
            AppLanguage.FRENCH -> "TD + TP + Examen"
            AppLanguage.ENGLISH -> "TD + TP + Exam"
        }
        CC_ONLY -> when {
            hasTd && hasTp -> "TD + TP 100%"
            hasTp -> "TP 100%"
            else -> "TD 100%"
        }
    }

    companion object {
        fun fromCode(code: String?): ModuleEvalStructure? =
            entries.firstOrNull { it.code == code }
    }
}

/**
 * Pure editable module row inside the interactive GPA simulator.
 * Never mutates official PROGRES state or `EncryptedAcademicCache`.
 */
data class GpaModuleRow(
    val id: String,
    val nameAr: String,
    val nameFr: String,
    val unitKey: String,
    val unitNameAr: String,
    val unitNameFr: String,
    val coefText: String,
    val credits: Double,
    val tdText: String,
    val tpText: String,
    val examText: String,
    val evalStructure: ModuleEvalStructure,
    val hasTd: Boolean = evalStructure.defaultHasTd,
    val hasTp: Boolean = evalStructure.defaultHasTp,
    val preset: GpaWeightPreset = GpaWeightPreset.EXAM_60_CC_40,
    val isCustom: Boolean = false,
    val isManualOverride: Boolean = false
) {
    /** Effective TD input visibility/usage strictly aligned with `evalStructure`. */
    val effectiveHasTd: Boolean
        get() = when (evalStructure) {
            ModuleEvalStructure.EXAM_ONLY, ModuleEvalStructure.TP_AND_EXAM -> false
            ModuleEvalStructure.TD_AND_EXAM, ModuleEvalStructure.TD_TP_AND_EXAM -> true
            ModuleEvalStructure.CC_ONLY -> hasTd || !hasTp
        }

    /** Effective TP input visibility/usage strictly aligned with `evalStructure`. */
    val effectiveHasTp: Boolean
        get() = when (evalStructure) {
            ModuleEvalStructure.EXAM_ONLY, ModuleEvalStructure.TD_AND_EXAM -> false
            ModuleEvalStructure.TP_AND_EXAM, ModuleEvalStructure.TD_TP_AND_EXAM -> true
            ModuleEvalStructure.CC_ONLY -> hasTp
        }

    val effectiveHasExam: Boolean
        get() = evalStructure.hasExam

    fun localizedName(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> nameAr.ifBlank { nameFr }
        AppLanguage.FRENCH, AppLanguage.ENGLISH -> nameFr.ifBlank { nameAr }
    }.ifBlank { "—" }

    fun localizedUnit(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> unitNameAr.ifBlank { unitNameFr }
        AppLanguage.FRENCH, AppLanguage.ENGLISH -> unitNameFr.ifBlank { unitNameAr }
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("nameAr", nameAr)
        put("nameFr", nameFr)
        put("unitKey", unitKey)
        put("unitNameAr", unitNameAr)
        put("unitNameFr", unitNameFr)
        put("coefText", coefText)
        put("credits", credits)
        put("tdText", tdText)
        put("tpText", tpText)
        put("examText", examText)
        put("evalStructure", evalStructure.code)
        put("hasTd", effectiveHasTd)
        put("hasTp", effectiveHasTp)
        put("preset", preset.code)
        put("isCustom", isCustom)
        put("isManualOverride", isManualOverride)
    }

    companion object {
        fun fromJson(obj: JSONObject): GpaModuleRow {
            val savedHasTp = obj.optBoolean("hasTp", false)
            val savedHasTd = obj.optBoolean("hasTd", !savedHasTp)
            val savedStructure = ModuleEvalStructure.fromCode(obj.optString("evalStructure"))
                ?: when {
                    obj.optString("preset") == "100_0" -> ModuleEvalStructure.EXAM_ONLY
                    savedHasTd && savedHasTp -> ModuleEvalStructure.TD_TP_AND_EXAM
                    savedHasTp -> ModuleEvalStructure.TP_AND_EXAM
                    else -> ModuleEvalStructure.TD_AND_EXAM
                }
            val resolvedHasTd = when (savedStructure) {
                ModuleEvalStructure.EXAM_ONLY, ModuleEvalStructure.TP_AND_EXAM -> false
                ModuleEvalStructure.TD_AND_EXAM, ModuleEvalStructure.TD_TP_AND_EXAM -> true
                ModuleEvalStructure.CC_ONLY -> savedHasTd || !savedHasTp
            }
            val resolvedHasTp = when (savedStructure) {
                ModuleEvalStructure.EXAM_ONLY, ModuleEvalStructure.TD_AND_EXAM -> false
                ModuleEvalStructure.TP_AND_EXAM, ModuleEvalStructure.TD_TP_AND_EXAM -> true
                ModuleEvalStructure.CC_ONLY -> savedHasTp
            }
            return GpaModuleRow(
                id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                nameAr = obj.optString("nameAr"),
                nameFr = obj.optString("nameFr"),
                unitKey = obj.optString("unitKey"),
                unitNameAr = obj.optString("unitNameAr"),
                unitNameFr = obj.optString("unitNameFr"),
                coefText = obj.optString("coefText", "1"),
                credits = obj.optDouble("credits", 0.0).takeIf { it.isFinite() && it >= 0.0 } ?: 0.0,
                tdText = obj.optString("tdText"),
                tpText = obj.optString("tpText"),
                examText = obj.optString("examText"),
                evalStructure = savedStructure,
                hasTd = resolvedHasTd,
                hasTp = resolvedHasTp,
                preset = GpaWeightPreset.fromCode(obj.optString("preset")),
                isCustom = obj.optBoolean("isCustom", false),
                isManualOverride = obj.optBoolean("isManualOverride", false)
            )
        }
    }
}

enum class ModuleCalcSource {
    FULL,
    EXAM_ONLY,
    CC_ONLY,
    INCOMPLETE_CC,
    INCOMPLETE_EXAM,
    EMPTY
}

data class ModuleCalcResult(
    val average: Double?,
    val coef: Double,
    val source: ModuleCalcSource,
    val passed: Boolean,
    val invalidInput: Boolean
)

data class UnitCalcResult(
    val unitKey: String,
    val labelAr: String,
    val labelFr: String,
    val average: Double?,
    val totalCoef: Double,
    val totalCredits: Double,
    val validatedCredits: Double
)

data class SemesterCalcSummary(
    val semesterAverage: Double?,
    val totalCoefAll: Double,
    val totalCoefCounted: Double,
    val totalCredits: Double,
    val validatedCredits: Double,
    val moduleResults: Map<String, ModuleCalcResult>,
    val unitResults: List<UnitCalcResult>,
    val hasUnitGrouping: Boolean
)

data class GpaSemesterSeed(
    val key: String,
    val labelAr: String,
    val labelFr: String,
    val modules: List<GpaModuleRow>
) {
    fun localizedLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> labelAr.ifBlank { labelFr }
        AppLanguage.FRENCH, AppLanguage.ENGLISH -> labelFr.ifBlank { labelAr }
    }.ifBlank { key }
}

/**
 * Pure, dependency-free Algerian LMD GPA calculation helpers with exact HALF_UP rounding,
 * `.`/`,` decimal normalization, Arabic-Indic digit support, and divide-by-zero guards.
 */
object DarajaGpaMath {

    private fun normalizeNumericString(raw: String): String {
        val sb = StringBuilder(raw.length)
        for (ch in raw.trim()) {
            when (ch) {
                '٠' -> sb.append('0')
                '١' -> sb.append('1')
                '٢' -> sb.append('2')
                '٣' -> sb.append('3')
                '٤' -> sb.append('4')
                '٥' -> sb.append('5')
                '٦' -> sb.append('6')
                '٧' -> sb.append('7')
                '٨' -> sb.append('8')
                '٩' -> sb.append('9')
                ',', '٫' -> sb.append('.')
                ' ' -> Unit
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    /** Parses a grade string strictly validating 0.00..20.00; returns null if blank or invalid. */
    fun parseGrade(raw: String): Double? {
        val norm = normalizeNumericString(raw)
        if (norm.isEmpty()) return null
        val v = norm.toDoubleOrNull() ?: return null
        if (!v.isFinite() || v < 0.0 || v > 20.0) return null
        return v
    }

    fun isGradeOutOfRangeOrBad(raw: String): Boolean {
        if (raw.trim().isEmpty()) return false
        return parseGrade(raw) == null
    }

    /** Parses a coefficient safely (>= 0); returns 0.0 if blank, negative, or invalid. */
    fun parseCoef(raw: String): Double {
        val norm = normalizeNumericString(raw)
        if (norm.isEmpty()) return 0.0
        val v = norm.toDoubleOrNull() ?: return 0.0
        return if (v.isFinite() && v > 0.0) v else 0.0
    }

    fun round2(value: Double): Double {
        if (!value.isFinite()) return 0.0
        return BigDecimal.valueOf(value)
            .setScale(2, RoundingMode.HALF_UP)
            .toDouble()
    }

    fun format2(value: Double): String =
        String.format(Locale.US, "%.2f", round2(value))

    /**
     * Applies the global CC/Exam ratio (`60/40` or `50/50`) STRICTLY to modules whose
     * evaluation structure includes TD/TP + Exam. Never mutates `EXAM_ONLY` or `CC_ONLY`.
     */
    fun applyGlobalWeight(rows: List<GpaModuleRow>, ratio: GpaWeightPreset): List<GpaModuleRow> =
        rows.map { row ->
            if (row.evalStructure.usesExamCcRatio) {
                row.copy(preset = ratio)
            } else {
                row
            }
        }

    /**
     * Detects the exact evaluation structure from real PROGRES records.
     */
    fun detectEvalStructure(
        hasTdRecord: Boolean,
        hasTpRecord: Boolean,
        hasExamRecord: Boolean,
        examWeight: Double?,
        ccWeight: Double
    ): Triple<ModuleEvalStructure, Boolean, Boolean> {
        val hasWeights = (examWeight ?: 0.0) + ccWeight > 0.0
        val weightExpectsExam = hasWeights && (examWeight ?: 0.0) > 0.0
        val weightExpectsCc = hasWeights && ccWeight > 0.0
        val includeExam = hasExamRecord || weightExpectsExam

        return when {
            hasTdRecord && hasTpRecord && includeExam ->
                Triple(ModuleEvalStructure.TD_TP_AND_EXAM, true, true)
            hasTdRecord && hasTpRecord && !includeExam ->
                Triple(ModuleEvalStructure.CC_ONLY, true, true)
            hasTdRecord && !hasTpRecord && includeExam ->
                Triple(ModuleEvalStructure.TD_AND_EXAM, true, false)
            hasTdRecord && !hasTpRecord && !includeExam ->
                Triple(ModuleEvalStructure.CC_ONLY, true, false)
            !hasTdRecord && hasTpRecord && includeExam ->
                Triple(ModuleEvalStructure.TP_AND_EXAM, false, true)
            !hasTdRecord && hasTpRecord && !includeExam ->
                Triple(ModuleEvalStructure.CC_ONLY, false, true)
            // No TD and no TP record in PROGRES
            hasExamRecord && !weightExpectsCc ->
                Triple(ModuleEvalStructure.EXAM_ONLY, false, false)
            hasExamRecord && weightExpectsCc ->
                Triple(ModuleEvalStructure.TD_AND_EXAM, true, false)
            weightExpectsCc && !weightExpectsExam ->
                Triple(ModuleEvalStructure.CC_ONLY, true, false)
            weightExpectsCc && weightExpectsExam ->
                Triple(ModuleEvalStructure.TD_AND_EXAM, true, false)
            else ->
                Triple(ModuleEvalStructure.EXAM_ONLY, false, false)
        }
    }

    fun computeModule(row: GpaModuleRow): ModuleCalcResult {
        val coef = parseCoef(row.coefText)
        val useTd = row.effectiveHasTd
        val useTp = row.effectiveHasTp
        val useExam = row.effectiveHasExam

        val td = if (useTd) parseGrade(row.tdText) else null
        val tp = if (useTp) parseGrade(row.tpText) else null
        val ex = if (useExam) parseGrade(row.examText) else null

        val invalidInput = (useTd && isGradeOutOfRangeOrBad(row.tdText)) ||
            (useTp && isGradeOutOfRangeOrBad(row.tpText)) ||
            (useExam && isGradeOutOfRangeOrBad(row.examText))

        val cc: Double? = when {
            useTd && useTp -> when {
                td != null && tp != null -> (td + tp) / 2.0
                td != null -> td
                tp != null -> tp
                else -> null
            }
            useTd -> td
            useTp -> tp
            else -> null
        }

        val (avgRaw, source) = when (row.evalStructure) {
            ModuleEvalStructure.EXAM_ONLY -> {
                if (ex != null) ex to ModuleCalcSource.EXAM_ONLY
                else null to ModuleCalcSource.EMPTY
            }
            ModuleEvalStructure.CC_ONLY -> {
                if (cc != null) cc to ModuleCalcSource.CC_ONLY
                else null to ModuleCalcSource.EMPTY
            }
            ModuleEvalStructure.TD_AND_EXAM,
            ModuleEvalStructure.TP_AND_EXAM,
            ModuleEvalStructure.TD_TP_AND_EXAM -> {
                val ratio = row.preset
                when {
                    ex != null && cc != null ->
                        (ex * ratio.examWeight + cc * ratio.ccWeight) to ModuleCalcSource.FULL
                    ex != null && cc == null ->
                        null to ModuleCalcSource.INCOMPLETE_CC
                    ex == null && cc != null ->
                        null to ModuleCalcSource.INCOMPLETE_EXAM
                    else -> null to ModuleCalcSource.EMPTY
                }
            }
        }

        val avgRounded = avgRaw?.coerceIn(0.0, 20.0)?.let(::round2)
        return ModuleCalcResult(
            average = avgRounded,
            coef = coef,
            source = source,
            passed = (avgRounded ?: -1.0) >= 10.0,
            invalidInput = invalidInput
        )
    }

    fun computeSemester(rows: List<GpaModuleRow>): SemesterCalcSummary {
        val moduleResults = rows.associate { it.id to computeModule(it) }
        val counted = rows.mapNotNull { row ->
            val res = moduleResults[row.id] ?: return@mapNotNull null
            val avg = res.average ?: return@mapNotNull null
            if (res.coef <= 0.0) return@mapNotNull null
            Triple(row, res, avg)
        }

        val totalCoefAll = rows.sumOf { moduleResults[it.id]?.coef ?: 0.0 }
        val totalCoefCounted = counted.sumOf { it.second.coef }
        val semesterAvg = if (totalCoefCounted > 0.0) {
            round2(counted.sumOf { it.third * it.second.coef } / totalCoefCounted)
        } else {
            null
        }

        val unitGroups = rows.groupBy { it.unitKey.ifBlank { "__default__" } }
        val hasUnitGrouping = unitGroups.keys.any { it != "__default__" }

        val unitResults = unitGroups.map { (key, unitRows) ->
            val labelAr = unitRows.firstOrNull { it.unitNameAr.isNotBlank() }?.unitNameAr.orEmpty()
            val labelFr = unitRows.firstOrNull { it.unitNameFr.isNotBlank() }?.unitNameFr.orEmpty()
            val uCounted = unitRows.mapNotNull { r ->
                val res = moduleResults[r.id] ?: return@mapNotNull null
                val avg = res.average ?: return@mapNotNull null
                if (res.coef <= 0.0) return@mapNotNull null
                res.coef to avg
            }
            val uCoefSum = uCounted.sumOf { it.first }
            val uAvg = if (uCoefSum > 0.0) {
                round2(uCounted.sumOf { it.second * it.first } / uCoefSum)
            } else {
                null
            }
            val uTotalCredits = unitRows.sumOf { it.credits.coerceAtLeast(0.0) }
            val uValidatedCredits = when {
                (semesterAvg ?: -1.0) >= 10.0 && uTotalCredits > 0.0 -> uTotalCredits
                (uAvg ?: -1.0) >= 10.0 && uTotalCredits > 0.0 -> uTotalCredits
                else -> unitRows.sumOf { r ->
                    val passed = moduleResults[r.id]?.passed == true
                    if (passed) r.credits.coerceAtLeast(0.0) else 0.0
                }
            }
            UnitCalcResult(
                unitKey = key,
                labelAr = labelAr,
                labelFr = labelFr,
                average = uAvg,
                totalCoef = unitRows.sumOf { moduleResults[it.id]?.coef ?: 0.0 },
                totalCredits = uTotalCredits,
                validatedCredits = uValidatedCredits
            )
        }

        val totalCredits = rows.sumOf { it.credits.coerceAtLeast(0.0) }
        val validatedCredits = if ((semesterAvg ?: -1.0) >= 10.0 && totalCredits > 0.0) {
            totalCredits
        } else {
            unitResults.sumOf { it.validatedCredits }
        }

        return SemesterCalcSummary(
            semesterAverage = semesterAvg,
            totalCoefAll = totalCoefAll,
            totalCoefCounted = totalCoefCounted,
            totalCredits = totalCredits,
            validatedCredits = validatedCredits,
            moduleResults = moduleResults,
            unitResults = unitResults,
            hasUnitGrouping = hasUnitGrouping
        )
    }
}

/**
 * Isolated local draft store for GPA simulations (`daraja_gpa_drafts`).
 * Uses versioned `draft_v2_` keys so stale drafts without `evalStructure` never hide
 * real PROGRES evaluation structures. Never touches `EncryptedAcademicCache`.
 */
private object GpaDraftStore {
    private const val PREFS_NAME = "daraja_gpa_drafts"
    private const val KEY_PREFIX = "draft_v2_"
    private const val LEGACY_PREFIX = "draft_"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadDraft(context: Context, semesterKey: String): List<GpaModuleRow>? {
        val raw = prefs(context).getString("$KEY_PREFIX$semesterKey", null) ?: return null
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { add(GpaModuleRow.fromJson(it)) }
                }
            }
        }.getOrNull()
    }

    fun saveDraft(context: Context, semesterKey: String, rows: List<GpaModuleRow>) {
        val arr = JSONArray()
        rows.forEach { arr.put(it.toJson()) }
        prefs(context).edit().putString("$KEY_PREFIX$semesterKey", arr.toString()).apply()
    }

    fun clearDraft(context: Context, semesterKey: String) {
        prefs(context).edit()
            .remove("$KEY_PREFIX$semesterKey")
            .remove("$LEGACY_PREFIX$semesterKey")
            .apply()
    }
}

private fun normalizeKey(value: String): String =
    value.trim().lowercase(Locale.US).replace(Regex("\\s+"), " ")

private fun extractSemesterNumber(fr: String, ar: String): String? {
    val combined = "${normalizeKey(fr)} ${normalizeKey(ar)}"
    return Regex("(?:semestre|s|الفصل|سداسي)\\s*([1-6])").find(combined)?.groupValues?.getOrNull(1)
}

private fun periodsCompatible(
    targetFr: String,
    targetAr: String,
    candidateFr: String,
    candidateAr: String
): Boolean {
    val nTargetFr = normalizeKey(targetFr)
    val nTargetAr = normalizeKey(targetAr)
    val nCandFr = normalizeKey(candidateFr)
    val nCandAr = normalizeKey(candidateAr)

    if ((nTargetFr.isNotBlank() && nCandFr.isNotBlank() && nTargetFr == nCandFr) ||
        (nTargetAr.isNotBlank() && nCandAr.isNotBlank() && nTargetAr == nCandAr)
    ) {
        return true
    }
    val targetSem = extractSemesterNumber(targetFr, targetAr)
    val candSem = extractSemesterNumber(candidateFr, candidateAr)
    if (targetSem != null && candSem != null) {
        return targetSem == candSem
    }
    return true
}

private fun isTpApCode(apCode: String): Boolean =
    apCode.trim().uppercase(Locale.US).contains("TP")

private fun isPureExamApCode(apCode: String): Boolean {
    val up = apCode.trim().uppercase(Locale.US)
    return up == "EXAM" || up == "EXAMEN" || up == "EF"
}

private fun isTdApCode(apCode: String): Boolean {
    val up = apCode.trim().uppercase(Locale.US)
    if (up.isBlank() || isPureExamApCode(up)) return false
    if (up.contains("TD") || up.contains("CC") || up.contains("CI") ||
        up.contains("CT") || up.contains("INT") || up.contains("PROJ")
    ) {
        return true
    }
    return !isTpApCode(up)
}

private fun buildSemesterSeedsFromState(uiState: DarajaUiState): List<GpaSemesterSeed> {
    val exams = uiState.examResults
    val ccs = uiState.continuousAssessments
    val coeffs = uiState.courseCoefficients

    fun matchModuleName(aFr: String, aAr: String, bFr: String, bAr: String): Boolean =
        (aFr.isNotBlank() && bFr.isNotBlank() && normalizeKey(aFr) == normalizeKey(bFr)) ||
            (aAr.isNotBlank() && bAr.isNotBlank() && normalizeKey(aAr) == normalizeKey(bAr))

    fun findRatioFromWeights(wEx: Double?, wCc: Double): GpaWeightPreset {
        val total = (wEx ?: 0.0) + wCc
        if (total <= 0.0 || wEx == null) return GpaWeightPreset.EXAM_60_CC_40
        val exRatio = wEx / total
        return if (exRatio <= 0.54) GpaWeightPreset.EXAM_50_CC_50 else GpaWeightPreset.EXAM_60_CC_40
    }

    fun buildModuleRow(
        id: String,
        nameAr: String,
        nameFr: String,
        unitKey: String,
        unitAr: String,
        unitFr: String,
        coefDouble: Double?,
        creditsDouble: Double,
        periodFr: String = "",
        periodAr: String = ""
    ): GpaModuleRow {
        val nameExams = exams.filter { matchModuleName(it.mcLibelleFr, it.mcLibelleAr, nameFr, nameAr) }
        val exMatch = nameExams.firstOrNull {
            periodFr.isNotBlank() && normalizeKey(it.planningSessionIntitule) == normalizeKey(periodFr)
        } ?: nameExams.firstOrNull()

        val nameCcs = ccs.filter {
            matchModuleName(it.rattachementMcMcLibelleFr, it.rattachementMcMcLibelleAr, nameFr, nameAr)
        }
        val periodFilteredCcs = if (periodFr.isNotBlank() || periodAr.isNotBlank()) {
            val exact = nameCcs.filter {
                (periodFr.isNotBlank() && normalizeKey(it.llPeriode) == normalizeKey(periodFr)) ||
                    (periodAr.isNotBlank() && normalizeKey(it.llPeriodeAr) == normalizeKey(periodAr))
            }
            if (exact.isNotEmpty()) exact
            else nameCcs.filter { periodsCompatible(periodFr, periodAr, it.llPeriode, it.llPeriodeAr) }
        } else {
            nameCcs
        }

        val nameCoeffs = coeffs.filter {
            matchModuleName(it.mcLibelleFr, it.mcLibelleAr, nameFr, nameAr)
        }
        val coeffMatch = if (periodFr.isNotBlank() || periodAr.isNotBlank()) {
            nameCoeffs.firstOrNull {
                (periodFr.isNotBlank() && normalizeKey(it.periodeLibelleFr) == normalizeKey(periodFr)) ||
                    (periodAr.isNotBlank() && normalizeKey(it.periodeLibelleAr) == normalizeKey(periodAr))
            } ?: nameCoeffs.firstOrNull {
                periodsCompatible(periodFr, periodAr, it.periodeLibelleFr, it.periodeLibelleAr)
            }
        } else {
            nameCoeffs.firstOrNull()
        }

        val wEx = coeffMatch?.coefficientExamen?.numericValue
        val wCc = (coeffMatch?.coefficientControleContinu?.numericValue ?: 0.0) +
            (coeffMatch?.coefficientControleIntermediaire?.numericValue ?: 0.0)

        val tpRecords = periodFilteredCcs.filter { isTpApCode(it.apCode) }
        val tdRecords = periodFilteredCcs.filter { isTdApCode(it.apCode) }

        val hasTpRecord = tpRecords.isNotEmpty()
        val hasTdRecord = tdRecords.isNotEmpty()
        val hasExamRecord = exMatch != null

        val (evalStructure, detectedHasTd, detectedHasTp) = DarajaGpaMath.detectEvalStructure(
            hasTdRecord = hasTdRecord,
            hasTpRecord = hasTpRecord,
            hasExamRecord = hasExamRecord,
            examWeight = wEx,
            ccWeight = wCc
        )

        val tpNotes = tpRecords.mapNotNull { it.note?.numericValue }
        val tdNotes = tdRecords.mapNotNull { it.note?.numericValue }

        val resolvedCoef = coefDouble ?: exMatch?.rattachementMcCoefficient?.numericValue ?: 1.0
        val cleanCoef = if (resolvedCoef > 0.0) {
            if (resolvedCoef % 1.0 == 0.0) resolvedCoef.toInt().toString() else DarajaGpaMath.format2(resolvedCoef)
        } else {
            "1"
        }

        return GpaModuleRow(
            id = id,
            nameAr = nameAr.trim(),
            nameFr = nameFr.trim(),
            unitKey = unitKey,
            unitNameAr = unitAr.trim(),
            unitNameFr = unitFr.trim(),
            coefText = cleanCoef,
            credits = creditsDouble,
            tdText = if (tdNotes.isNotEmpty()) DarajaGpaMath.format2(tdNotes.average()) else "",
            tpText = if (tpNotes.isNotEmpty()) DarajaGpaMath.format2(tpNotes.average()) else "",
            examText = exMatch?.noteExamen?.numericValue?.let(DarajaGpaMath::format2).orEmpty(),
            evalStructure = evalStructure,
            hasTd = detectedHasTd,
            hasTp = detectedHasTp,
            preset = findRatioFromWeights(wEx, wCc),
            isCustom = false,
            isManualOverride = false
        )
    }

    // Primary source: Official semester transcripts with Teaching Units (UE) & credits
    if (uiState.transcripts.isNotEmpty()) {
        return uiState.transcripts.mapIndexed { tIdx, tr: AcademicTranscript ->
            val rows = mutableListOf<GpaModuleRow>()
            tr.bilanUes.forEachIndexed { uIdx, ue ->
                val uKey = "ue_${tr.id}_$uIdx"
                val uAr = ue.ueLibelleAr.ifBlank { ue.ueNatureLcAr }
                val uFr = ue.ueLibelleFr.ifBlank { ue.ueNatureLcFr }
                val perModuleFallbackCredit = if (ue.bilanMcs.isNotEmpty()) {
                    (ue.credit?.numericValue ?: ue.creditAcquis?.numericValue ?: 0.0) / ue.bilanMcs.size
                } else {
                    0.0
                }
                ue.bilanMcs.forEachIndexed { mIdx, mc ->
                    val creditVal = mc.creditObtenu?.numericValue
                        ?.takeIf { it > 0.0 }
                        ?: perModuleFallbackCredit
                    rows.add(
                        buildModuleRow(
                            id = "tr_${tr.id}_${uIdx}_$mIdx",
                            nameAr = mc.mcLibelleAr,
                            nameFr = mc.mcLibelleFr,
                            unitKey = uKey,
                            unitAr = uAr,
                            unitFr = uFr,
                            coefDouble = mc.coefficient?.numericValue,
                            creditsDouble = DarajaGpaMath.round2(creditVal),
                            periodFr = tr.periodeLibelleFr,
                            periodAr = tr.periodeLibelleAr
                        )
                    )
                }
            }
            GpaSemesterSeed(
                key = "tr_${tr.id}_${tIdx}",
                labelAr = tr.periodeLibelleAr.ifBlank { tr.periodeLibelleFr },
                labelFr = tr.periodeLibelleFr.ifBlank { tr.periodeLibelleAr },
                modules = rows
            )
        }
    }

    // Fallback source: published exams / CC / coefficients grouped by period when transcripts aren't posted yet
    val periodKeys = linkedSetOf<String>()
    coeffs.forEach { if (it.periodeLibelleFr.isNotBlank() || it.periodeLibelleAr.isNotBlank()) periodKeys.add(it.periodeLibelleFr.ifBlank { it.periodeLibelleAr }) }
    ccs.forEach { if (it.llPeriode.isNotBlank() || it.llPeriodeAr.isNotBlank()) periodKeys.add(it.llPeriode.ifBlank { it.llPeriodeAr }) }
    if (periodKeys.isEmpty() && exams.isNotEmpty()) {
        exams.mapNotNull { it.planningSessionIntitule.takeIf { s -> s.isNotBlank() } }.distinct().forEach { periodKeys.add(it) }
    }

    if (periodKeys.isNotEmpty()) {
        return periodKeys.mapIndexed { pIdx, pKey ->
            val labelAr = coeffs.firstOrNull { (it.periodeLibelleFr.ifBlank { it.periodeLibelleAr }) == pKey }?.periodeLibelleAr
                ?: ccs.firstOrNull { (it.llPeriode.ifBlank { it.llPeriodeAr }) == pKey }?.llPeriodeAr
                ?: pKey
            val seen = linkedMapOf<String, GpaModuleRow>()
            coeffs.filter { (it.periodeLibelleFr.ifBlank { it.periodeLibelleAr }) == pKey }.forEachIndexed { idx, c ->
                val norm = normalizeKey(c.mcLibelleFr.ifBlank { c.mcLibelleAr })
                seen.putIfAbsent(
                    norm,
                    buildModuleRow("cf_${pIdx}_$idx", c.mcLibelleAr, c.mcLibelleFr, "", "", "", null, 0.0, pKey, labelAr)
                )
            }
            ccs.filter { (it.llPeriode.ifBlank { it.llPeriodeAr }) == pKey }.forEachIndexed { idx, c ->
                val norm = normalizeKey(c.rattachementMcMcLibelleFr.ifBlank { c.rattachementMcMcLibelleAr })
                seen.putIfAbsent(
                    norm,
                    buildModuleRow("cc_${pIdx}_$idx", c.rattachementMcMcLibelleAr, c.rattachementMcMcLibelleFr, "", "", "", null, 0.0, pKey, labelAr)
                )
            }
            exams.filter { pKey == it.planningSessionIntitule || periodKeys.size == 1 }.forEachIndexed { idx, e ->
                val norm = normalizeKey(e.mcLibelleFr.ifBlank { e.mcLibelleAr })
                seen.putIfAbsent(
                    norm,
                    buildModuleRow("ex_${e.id}_$idx", e.mcLibelleAr, e.mcLibelleFr, "", "", "", e.rattachementMcCoefficient?.numericValue, 0.0, pKey, labelAr)
                )
            }
            GpaSemesterSeed(
                key = "p_${normalizeKey(pKey)}_$pIdx",
                labelAr = labelAr.ifBlank { pKey },
                labelFr = pKey,
                modules = seen.values.toList()
            )
        }
    }

    // Empty fallback (still lets student add custom modules manually!)
    return listOf(
        GpaSemesterSeed(
            key = "custom_default",
            labelAr = "فصل مخصّص",
            labelFr = "Semestre personnalisé",
            modules = emptyList()
        )
    )
}

/**
 * Interactive, real-data-bound Algerian LMD GPA / Average Calculator (`حاسبة المعدل`).
 * - Pre-fills directly from the student's loaded PROGRES transcripts, exams, CC/TP, and coefficients.
 * - Preserves each module's real evaluation structure (`EXAM_ONLY`, `TD_AND_EXAM`, `TP_AND_EXAM`, `TD_TP_AND_EXAM`, `CC_ONLY`).
 * - Global ratio toggle (`60/40 | 50/50`) applies strictly to modules with TD/TP + Exam; optional per-module override available.
 * - Saves simulations strictly inside isolated `daraja_gpa_drafts` SharedPreferences.
 */
@Composable
fun DarajaGpaCalculatorScreen(
    uiState: DarajaUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val palette = LocalDarajaPalette.current
    val strings = LocalDarajaStrings.current
    val lang = LocalAppLanguage.current
    val isArabic = lang == AppLanguage.ARABIC
    val tactile = rememberDarajaTactileController()

    val seeds = remember(uiState.transcripts, uiState.examResults, uiState.continuousAssessments, uiState.courseCoefficients) {
        buildSemesterSeedsFromState(uiState)
    }

    var selectedSemesterIdx by remember { mutableIntStateOf(0) }
    val safeIdx = selectedSemesterIdx.coerceIn(0, seeds.lastIndex)
    val activeSeed = seeds[safeIdx]

    var rows by remember(activeSeed.key) {
        mutableStateOf(GpaDraftStore.loadDraft(context, activeSeed.key) ?: activeSeed.modules)
    }
    var globalPreset by remember { mutableStateOf(GpaWeightPreset.EXAM_60_CC_40) }
    var showAddModuleDialog by remember { mutableStateOf(false) }

    val summary = remember(rows) { DarajaGpaMath.computeSemester(rows) }

    fun updateRows(next: List<GpaModuleRow>) {
        rows = next
        GpaDraftStore.saveDraft(context, activeSeed.key, next)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("gpa_calc_back_button")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.surface)
                        .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = strings.backButtonLabel,
                        tint = palette.ink,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
            Daraja3DPngIcon(
                resId = R.drawable.ic_3d_academic_progress,
                size = 44.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "حاسبة المعدل"
                        AppLanguage.FRENCH -> "Simulateur de moyenne"
                        AppLanguage.ENGLISH -> "GPA Calculator"
                    },
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = palette.ink
                )
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "مرتبطة بنقاطك ومعاملات PROGRES الحقيقية"
                        AppLanguage.FRENCH -> "Lié à vos modules et coefficients PROGRES"
                        AppLanguage.ENGLISH -> "Bound to your real PROGRES modules & coefs"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.muted
                )
            }
        }

        // Simulation Disclaimer Banner
        Surface(
            color = palette.surface2,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = palette.green,
                    modifier = Modifier.size(17.dp)
                )
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "محاكاة محلية تقديرية فقط — لا تغيّر بيانات أو كشف PROGRES الرسمي."
                        AppLanguage.FRENCH -> "Simulation locale indicative — ne modifie jamais vos données PROGRES."
                        AppLanguage.ENGLISH -> "Local simulation only — never modifies your official PROGRES records."
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.muted
                )
            }
        }

        // Semester Selector
        if (seeds.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                seeds.forEachIndexed { idx, seed ->
                    val active = idx == safeIdx
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (active) palette.green else palette.surface)
                            .border(
                                1.dp,
                                if (active) palette.green else palette.border,
                                RoundedCornerShape(999.dp)
                            )
                            .darajaTactile(onClick = { selectedSemesterIdx = idx })
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .testTag("gpa_semester_$idx")
                    ) {
                        Text(
                            text = seed.localizedLabel(lang),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (active) {
                                if (palette.isDark) Color(0xFF061610) else Color.White
                            } else {
                                palette.ink
                            },
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Hero Live Semester Average Card
        val avg = summary.semesterAverage
        val isPassing = (avg ?: -1.0) >= 10.0
        val statusColor by animateColorAsState(
            targetValue = when {
                avg == null -> palette.unknownFg
                isPassing -> palette.validatedFg
                else -> palette.danger
            },
            animationSpec = tween(220),
            label = "gpa_status_color"
        )
        val statusBg by animateColorAsState(
            targetValue = when {
                avg == null -> palette.unknownBg
                isPassing -> palette.validatedBg
                else -> palette.dangerSoft
            },
            animationSpec = tween(220),
            label = "gpa_status_bg"
        )
        val statusText = when {
            avg == null -> when (lang) {
                AppLanguage.ARABIC -> "أدخل النقاط"
                AppLanguage.FRENCH -> "Saisir les notes"
                AppLanguage.ENGLISH -> "Enter grades"
            }
            isPassing -> when (lang) {
                AppLanguage.ARABIC -> "ناجح / مكتسب"
                AppLanguage.FRENCH -> "Admis / Validé"
                AppLanguage.ENGLISH -> "Passed"
            }
            else -> when (lang) {
                AppLanguage.ARABIC -> "تحت المعدل"
                AppLanguage.FRENCH -> "Sous la moyenne"
                AppLanguage.ENGLISH -> "Below 10.00"
            }
        }

        GlassCard(
            cornerRadius = 24.dp,
            contentPadding = 18.dp,
            borderColorOverride = if (avg != null) statusColor.copy(alpha = 0.42f) else palette.border,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("gpa_summary_card")
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "المعدل الفصلي التقديري"
                                AppLanguage.FRENCH -> "Moyenne semestrielle"
                                AppLanguage.ENGLISH -> "Semester Average"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = palette.muted
                        )
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = BidiText.ltr(avg?.let(DarajaGpaMath::format2) ?: "--.--"),
                                style = TabularGradeTextStyle.copy(
                                    fontSize = 36.sp,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = if (avg == null) palette.muted else statusColor,
                                modifier = Modifier.testTag("gpa_overall_value")
                            )
                            Text(
                                text = BidiText.ltr("/ 20"),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.muted,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(statusBg)
                            .border(1.dp, statusColor.copy(alpha = 0.35f), RoundedCornerShape(999.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = statusColor
                        )
                    }
                }

                // Animated Progress Bar (0..20 scale)
                val progressFraction = ((avg ?: 0.0) / 20.0).toFloat().coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.surface2)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progressFraction)
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                Brush.horizontalGradient(
                                    if (isPassing) listOf(palette.green, Color(0xFF34D399))
                                    else listOf(palette.danger, Color(0xFFF59E0B))
                                )
                            )
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SummaryMetricChip(
                        label = when (lang) {
                            AppLanguage.ARABIC -> "مجموع المعاملات"
                            AppLanguage.FRENCH -> "Total coef."
                            AppLanguage.ENGLISH -> "Total Coef"
                        },
                        value = BidiText.ltr("${formatCompact(summary.totalCoefCounted)} / ${formatCompact(summary.totalCoefAll)}"),
                        modifier = Modifier.weight(1f)
                    )
                    if (summary.totalCredits > 0.0) {
                        SummaryMetricChip(
                            label = when (lang) {
                                AppLanguage.ARABIC -> "الأرصدة المكتسبة"
                                AppLanguage.FRENCH -> "Crédits validés"
                                AppLanguage.ENGLISH -> "Credits"
                            },
                            value = BidiText.ltr("${formatCompact(summary.validatedCredits)} / ${formatCompact(summary.totalCredits)}"),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Global CC/Exam Ratio Control (60/40 | 50/50) — applies strictly to TD/TP + Exam modules
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = when (lang) {
                    AppLanguage.ARABIC -> "نسبة مواد الأعمال (تُطبَّق فقط على مواد TD / TP)"
                    AppLanguage.FRENCH -> "Pondération CC (modules TD / TP uniquement)"
                    AppLanguage.ENGLISH -> "CC Ratio (applies only to TD / TP modules)"
                },
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.muted
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.surface2)
                    .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                GpaWeightPreset.entries.forEach { preset ->
                    val active = globalPreset == preset
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (active) palette.green else Color.Transparent)
                            .darajaTactile(onClick = {
                                globalPreset = preset
                                updateRows(DarajaGpaMath.applyGlobalWeight(rows, preset))
                            })
                            .testTag("gpa_preset_${preset.code}")
                    ) {
                        Text(
                            text = BidiText.ltr(preset.label(lang)),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (active) {
                                if (palette.isDark) Color(0xFF061610) else Color.White
                            } else {
                                palette.muted
                            },
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Action Buttons: + Add Custom Module | Reset to Real PROGRES Grades
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    tactile.tap()
                    showAddModuleDialog = true
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.green,
                    contentColor = if (palette.isDark) Color(0xFF061610) else Color.White
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .testTag("gpa_add_custom_module")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "إضافة مادة"
                        AppLanguage.FRENCH -> "Ajouter un module"
                        AppLanguage.ENGLISH -> "Add Module"
                    },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
            }
            OutlinedButton(
                onClick = {
                    tactile.tap()
                    GpaDraftStore.clearDraft(context, activeSeed.key)
                    rows = activeSeed.modules
                    val msg = when (lang) {
                        AppLanguage.ARABIC -> "تمت إعادة التعيين للنقاط الحقيقية"
                        AppLanguage.FRENCH -> "Notes PROGRES restaurées"
                        AppLanguage.ENGLISH -> "Reset to official PROGRES grades"
                    }
                    runCatching { Toast.makeText(context, msg, Toast.LENGTH_SHORT).show() }
                },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .testTag("gpa_reset_button")
            ) {
                Icon(
                    Icons.Rounded.Refresh,
                    contentDescription = null,
                    tint = palette.ink,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "إعادة التعيين للنقاط الحقيقية"
                        AppLanguage.FRENCH -> "Réinitialiser"
                        AppLanguage.ENGLISH -> "Reset Grades"
                    },
                    color = palette.ink,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Modules List (Grouped by Teaching Unit when available)
        if (rows.isEmpty()) {
            GlassCard(cornerRadius = 22.dp, contentPadding = 22.dp, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "لا توجد مواد محمّلة بعد — يمكنك إضافة موادك يدوياً الآن أو تحديث البيانات من PROGRES."
                        AppLanguage.FRENCH -> "Aucun module chargé — ajoutez vos modules manuellement ou actualisez PROGRES."
                        AppLanguage.ENGLISH -> "No loaded modules yet — add modules manually or sync with PROGRES."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.muted
                )
            }
        } else {
            val grouped = rows.groupBy { it.unitKey.ifBlank { "__default__" } }
            grouped.forEach { (unitKey, unitRows) ->
                val unitResult = summary.unitResults.firstOrNull { it.unitKey == unitKey }
                if (summary.hasUnitGrouping && unitResult != null && unitKey != "__default__") {
                    val uLabel = when (lang) {
                        AppLanguage.ARABIC -> unitResult.labelAr.ifBlank { unitResult.labelFr }
                        AppLanguage.FRENCH, AppLanguage.ENGLISH -> unitResult.labelFr.ifBlank { unitResult.labelAr }
                    }.ifBlank { if (isArabic) "وحدة تعليمية" else "Teaching Unit" }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, start = 4.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = uLabel,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.green,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val uAvg = unitResult.average
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    when {
                                        uAvg == null -> palette.unknownBg
                                        uAvg >= 10.0 -> palette.validatedBg
                                        else -> palette.dangerSoft
                                    }
                                )
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${if (isArabic) "معدل الوحدة" else "UE"}: ${BidiText.ltr(uAvg?.let(DarajaGpaMath::format2) ?: "--")}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = when {
                                    uAvg == null -> palette.unknownFg
                                    uAvg >= 10.0 -> palette.validatedFg
                                    else -> palette.danger
                                }
                            )
                        }
                    }
                }

                unitRows.forEach { row ->
                    val calc = summary.moduleResults[row.id]
                    GpaModuleEditorCard(
                        row = row,
                        calc = calc,
                        lang = lang,
                        onUpdate = { updated ->
                            updateRows(rows.map { if (it.id == row.id) updated else it })
                        },
                        onDelete = if (row.isCustom) {
                            { updateRows(rows.filterNot { it.id == row.id }) }
                        } else null
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(110.dp))
    }

    if (showAddModuleDialog) {
        AddCustomGpaModuleDialog(
            lang = lang,
            defaultPreset = globalPreset,
            onDismiss = { showAddModuleDialog = false },
            onAdd = { newRow ->
                updateRows(rows + newRow)
                showAddModuleDialog = false
            }
        )
    }
}

@Composable
private fun SummaryMetricChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalDarajaPalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(palette.surface2)
            .border(0.8.dp, palette.border, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.muted,
            maxLines = 1
        )
        Text(
            text = value,
            style = TabularGradeTextStyle.copy(
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold
            ),
            color = palette.ink
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GpaModuleEditorCard(
    row: GpaModuleRow,
    calc: ModuleCalcResult?,
    lang: AppLanguage,
    onUpdate: (GpaModuleRow) -> Unit,
    onDelete: (() -> Unit)?
) {
    val palette = LocalDarajaPalette.current
    val isArabic = lang == AppLanguage.ARABIC
    var showOverrideDialog by remember(row.id) { mutableStateOf(false) }

    val avg = calc?.average
    val statusColor = when {
        avg == null -> palette.unknownFg
        avg >= 10.0 -> palette.validatedFg
        else -> palette.danger
    }
    val statusBg = when {
        avg == null -> palette.unknownBg
        avg >= 10.0 -> palette.validatedBg
        else -> palette.dangerSoft
    }

    val structureBadgeText = row.evalStructure.badgeLabel(
        lang = lang,
        hasTd = row.effectiveHasTd,
        hasTp = row.effectiveHasTp
    )

    GlassCard(
        cornerRadius = 20.dp,
        contentPadding = 13.dp,
        borderColorOverride = if (calc?.invalidInput == true) palette.danger else palette.border,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("gpa_module_card_${row.id}")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = row.localizedName(lang),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        SmallMetaPill(
                            text = "${if (isArabic) "معامل" else "Coef"} ${BidiText.ltr(row.coefText.ifBlank { "0" })}"
                        )
                        if (row.credits > 0.0) {
                            SmallMetaPill(
                                text = "${BidiText.ltr(formatCompact(row.credits))} ${if (isArabic) "رصيد" else "cr"}"
                            )
                        }
                        // Real evaluation structure badge on every module card
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (row.evalStructure == ModuleEvalStructure.EXAM_ONLY) palette.surface2
                                    else palette.greenSoft
                                )
                                .border(
                                    0.7.dp,
                                    if (row.evalStructure == ModuleEvalStructure.EXAM_ONLY) palette.border
                                    else palette.green.copy(alpha = 0.28f),
                                    RoundedCornerShape(999.dp)
                                )
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                .testTag("gpa_structure_badge_${row.id}")
                        ) {
                            Text(
                                text = structureBadgeText,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (row.evalStructure == ModuleEvalStructure.EXAM_ONLY) palette.ink else palette.green,
                                maxLines = 1
                            )
                        }
                        // Ratio chip (60/40 | 50/50) ONLY for modules that use CC + Exam
                        if (row.evalStructure.usesExamCcRatio) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(palette.greenSoft)
                                    .darajaTactile(onClick = { onUpdate(row.copy(preset = row.preset.next())) })
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                                    .testTag("gpa_ratio_chip_${row.id}")
                            ) {
                                Text(
                                    text = BidiText.ltr(row.preset.label(lang)),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.green,
                                    maxLines = 1
                                )
                            }
                        }
                        if (row.isManualOverride) {
                            SmallMetaPill(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "مخصّص"
                                    AppLanguage.FRENCH -> "Modifié"
                                    AppLanguage.ENGLISH -> "Custom"
                                }
                            )
                        }
                        if (calc?.source == ModuleCalcSource.INCOMPLETE_CC) {
                            SmallMetaPill(
                                text = when {
                                    row.evalStructure == ModuleEvalStructure.TP_AND_EXAM -> when (lang) {
                                        AppLanguage.ARABIC -> "بانتظار TP"
                                        AppLanguage.FRENCH -> "TP manquant"
                                        AppLanguage.ENGLISH -> "TP needed"
                                    }
                                    row.evalStructure == ModuleEvalStructure.TD_AND_EXAM -> when (lang) {
                                        AppLanguage.ARABIC -> "بانتظار TD"
                                        AppLanguage.FRENCH -> "TD manquant"
                                        AppLanguage.ENGLISH -> "TD needed"
                                    }
                                    else -> when (lang) {
                                        AppLanguage.ARABIC -> "بانتظار TD/TP"
                                        AppLanguage.FRENCH -> "TD/TP manquant"
                                        AppLanguage.ENGLISH -> "TD/TP needed"
                                    }
                                }
                            )
                        } else if (calc?.source == ModuleCalcSource.INCOMPLETE_EXAM) {
                            SmallMetaPill(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "بانتظار الامتحان"
                                    AppLanguage.FRENCH -> "Examen manquant"
                                    AppLanguage.ENGLISH -> "Exam needed"
                                }
                            )
                        }
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(statusBg)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = BidiText.ltr(avg?.let(DarajaGpaMath::format2) ?: "--"),
                        style = TabularGradeTextStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.ExtraBold),
                        color = statusColor
                    )
                }

                // Subtle per-module override trigger (only mutates this single module)
                IconButton(
                    onClick = { showOverrideDialog = true },
                    modifier = Modifier
                        .size(30.dp)
                        .testTag("gpa_override_btn_${row.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = when (lang) {
                            AppLanguage.ARABIC -> "تخصيص نظام المادة"
                            AppLanguage.FRENCH -> "Personnaliser la formule"
                            AppLanguage.ENGLISH -> "Customize structure"
                        },
                        tint = if (row.isManualOverride) palette.green else palette.muted,
                        modifier = Modifier.size(17.dp)
                    )
                }

                if (onDelete != null) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete",
                            tint = palette.danger,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Inputs Row — strictly mirrors the module's real evaluation structure
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (row.effectiveHasTd) {
                    CompactGradeField(
                        value = row.tdText,
                        onValueChange = { onUpdate(row.copy(tdText = it)) },
                        label = "TD",
                        isError = DarajaGpaMath.isGradeOutOfRangeOrBad(row.tdText),
                        imeAction = if (row.effectiveHasTp || row.effectiveHasExam) ImeAction.Next else ImeAction.Done,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (row.effectiveHasTp) {
                    CompactGradeField(
                        value = row.tpText,
                        onValueChange = { onUpdate(row.copy(tpText = it)) },
                        label = "TP",
                        isError = DarajaGpaMath.isGradeOutOfRangeOrBad(row.tpText),
                        imeAction = if (row.effectiveHasExam) ImeAction.Next else ImeAction.Done,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (row.effectiveHasExam) {
                    CompactGradeField(
                        value = row.examText,
                        onValueChange = { onUpdate(row.copy(examText = it)) },
                        label = when (lang) {
                            AppLanguage.ARABIC -> "الامتحان"
                            AppLanguage.FRENCH -> "Examen"
                            AppLanguage.ENGLISH -> "Exam"
                        },
                        isError = DarajaGpaMath.isGradeOutOfRangeOrBad(row.examText),
                        imeAction = ImeAction.Next,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    if (showOverrideDialog) {
        ModuleStructureOverrideDialog(
            row = row,
            lang = lang,
            onDismiss = { showOverrideDialog = false },
            onApply = { newStructure, newHasTd, newHasTp, newPreset ->
                onUpdate(
                    row.copy(
                        evalStructure = newStructure,
                        hasTd = newHasTd,
                        hasTp = newHasTp,
                        preset = newPreset,
                        isManualOverride = true
                    )
                )
                showOverrideDialog = false
            }
        )
    }
}

@Composable
private fun ModuleStructureOverrideDialog(
    row: GpaModuleRow,
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onApply: (ModuleEvalStructure, Boolean, Boolean, GpaWeightPreset) -> Unit
) {
    val palette = LocalDarajaPalette.current
    var selectedStructure by remember { mutableStateOf(row.evalStructure) }
    var selectedHasTd by remember { mutableStateOf(row.effectiveHasTd) }
    var selectedHasTp by remember { mutableStateOf(row.effectiveHasTp) }
    var selectedPreset by remember { mutableStateOf(row.preset) }

    val options = listOf(
        Triple(ModuleEvalStructure.EXAM_ONLY, false, false),
        Triple(ModuleEvalStructure.TD_AND_EXAM, true, false),
        Triple(ModuleEvalStructure.TP_AND_EXAM, false, true),
        Triple(ModuleEvalStructure.TD_TP_AND_EXAM, true, true),
        Triple(ModuleEvalStructure.CC_ONLY, true, false)
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        shape = RoundedCornerShape(24.dp),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "تخصيص نظام التقييم"
                        AppLanguage.FRENCH -> "Personnaliser la formule"
                        AppLanguage.ENGLISH -> "Customize Module Formula"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = palette.ink
                )
                Text(
                    text = row.localizedName(lang),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "هذا التعديل يُطبَّق على هذه المادة فقط."
                        AppLanguage.FRENCH -> "Ce réglage s'applique uniquement à ce module."
                        AppLanguage.ENGLISH -> "Applies only to this single module."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.muted
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    options.forEach { (structure, optTd, optTp) ->
                        val active = selectedStructure == structure
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) palette.green else palette.surface2)
                                .border(
                                    1.dp,
                                    if (active) palette.green else palette.border,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    selectedStructure = structure
                                    selectedHasTd = if (structure == ModuleEvalStructure.CC_ONLY && row.evalStructure == ModuleEvalStructure.CC_ONLY) {
                                        row.effectiveHasTd
                                    } else {
                                        optTd
                                    }
                                    selectedHasTp = if (structure == ModuleEvalStructure.CC_ONLY && row.evalStructure == ModuleEvalStructure.CC_ONLY) {
                                        row.effectiveHasTp
                                    } else {
                                        optTp
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = structure.badgeLabel(
                                    lang = lang,
                                    hasTd = if (structure == ModuleEvalStructure.CC_ONLY) selectedHasTd else optTd,
                                    hasTp = if (structure == ModuleEvalStructure.CC_ONLY) selectedHasTp else optTp
                                ),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (active) {
                                    if (palette.isDark) Color(0xFF061610) else Color.White
                                } else {
                                    palette.ink
                                }
                            )
                        }
                    }
                }

                if (selectedStructure == ModuleEvalStructure.CC_ONLY) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            Triple(true, false, "TD 100%"),
                            Triple(false, true, "TP 100%"),
                            Triple(true, true, "TD + TP")
                        ).forEach { (tdFlag, tpFlag, lbl) ->
                            val active = selectedHasTd == tdFlag && selectedHasTp == tpFlag
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) palette.greenSoft else palette.surface2)
                                    .border(1.dp, if (active) palette.green else palette.border, RoundedCornerShape(10.dp))
                                    .clickable {
                                        selectedHasTd = tdFlag
                                        selectedHasTp = tpFlag
                                    }
                                    .padding(vertical = 7.dp)
                            ) {
                                Text(
                                    text = lbl,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (active) palette.green else palette.muted
                                )
                            }
                        }
                    }
                }

                if (selectedStructure.usesExamCcRatio) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.surface2)
                            .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        GpaWeightPreset.entries.forEach { preset ->
                            val active = selectedPreset == preset
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (active) palette.green else Color.Transparent)
                                    .clickable { selectedPreset = preset }
                                    .padding(vertical = 8.dp)
                            ) {
                                Text(
                                    text = BidiText.ltr(preset.label(lang)),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (active) {
                                        if (palette.isDark) Color(0xFF061610) else Color.White
                                    } else {
                                        palette.muted
                                    }
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onApply(selectedStructure, selectedHasTd, selectedHasTp, selectedPreset) },
                colors = ButtonDefaults.buttonColors(containerColor = palette.green)
            ) {
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "تطبيق"
                        AppLanguage.FRENCH -> "Appliquer"
                        AppLanguage.ENGLISH -> "Apply"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "إلغاء"
                        AppLanguage.FRENCH -> "Annuler"
                        AppLanguage.ENGLISH -> "Cancel"
                    },
                    color = palette.muted
                )
            }
        }
    )
}

@Composable
private fun CompactGradeField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    isError: Boolean,
    imeAction: ImeAction,
    modifier: Modifier = Modifier
) {
    val palette = LocalDarajaPalette.current
    OutlinedTextField(
        value = value,
        onValueChange = { next ->
            if (next.length <= 6) {
                onValueChange(next)
            }
        },
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1
            )
        },
        singleLine = true,
        isError = isError,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Decimal,
            imeAction = imeAction
        ),
        shape = RoundedCornerShape(12.dp),
        textStyle = TabularGradeTextStyle.copy(
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        ),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = palette.green,
            unfocusedBorderColor = palette.border,
            errorBorderColor = palette.danger,
            focusedContainerColor = palette.surface2,
            unfocusedContainerColor = palette.surface2,
            focusedTextColor = palette.ink,
            unfocusedTextColor = palette.ink
        ),
        modifier = modifier
    )
}

@Composable
private fun SmallMetaPill(text: String) {
    val palette = LocalDarajaPalette.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(palette.surface2)
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = palette.muted,
            maxLines = 1
        )
    }
}

@Composable
private fun AddCustomGpaModuleDialog(
    lang: AppLanguage,
    defaultPreset: GpaWeightPreset,
    onDismiss: () -> Unit,
    onAdd: (GpaModuleRow) -> Unit
) {
    val palette = LocalDarajaPalette.current
    var name by remember { mutableStateOf("") }
    var coefText by remember { mutableStateOf("2") }
    var creditsText by remember { mutableStateOf("3") }
    var selectedStructure by remember { mutableStateOf(ModuleEvalStructure.TD_AND_EXAM) }

    val structureOptions = listOf(
        ModuleEvalStructure.EXAM_ONLY,
        ModuleEvalStructure.TD_AND_EXAM,
        ModuleEvalStructure.TP_AND_EXAM,
        ModuleEvalStructure.TD_TP_AND_EXAM
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = when (lang) {
                    AppLanguage.ARABIC -> "إضافة مادة مخصّصة"
                    AppLanguage.FRENCH -> "Ajouter un module"
                    AppLanguage.ENGLISH -> "Add Custom Module"
                },
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = palette.ink
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = {
                        Text(
                            when (lang) {
                                AppLanguage.ARABIC -> "اسم المادة"
                                AppLanguage.FRENCH -> "Nom du module"
                                AppLanguage.ENGLISH -> "Module name"
                            }
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CompactGradeField(
                        value = coefText,
                        onValueChange = { coefText = it },
                        label = when (lang) {
                            AppLanguage.ARABIC -> "المعامل"
                            AppLanguage.FRENCH -> "Coef."
                            AppLanguage.ENGLISH -> "Coef"
                        },
                        isError = DarajaGpaMath.parseCoef(coefText) <= 0.0,
                        imeAction = ImeAction.Next,
                        modifier = Modifier.weight(1f)
                    )
                    CompactGradeField(
                        value = creditsText,
                        onValueChange = { creditsText = it },
                        label = when (lang) {
                            AppLanguage.ARABIC -> "الأرصدة"
                            AppLanguage.FRENCH -> "Crédits"
                            AppLanguage.ENGLISH -> "Credits"
                        },
                        isError = false,
                        imeAction = ImeAction.Done,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "نظام تقييم المادة"
                        AppLanguage.FRENCH -> "Structure d'évaluation"
                        AppLanguage.ENGLISH -> "Evaluation Structure"
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.muted
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    structureOptions.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            pair.forEach { option ->
                                val active = selectedStructure == option
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (active) palette.green else palette.surface2)
                                        .border(
                                            1.dp,
                                            if (active) palette.green else palette.border,
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable { selectedStructure = option }
                                        .padding(horizontal = 8.dp, vertical = 9.dp)
                                ) {
                                    Text(
                                        text = option.badgeLabel(lang),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (active) {
                                            if (palette.isDark) Color(0xFF061610) else Color.White
                                        } else {
                                            palette.ink
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank() && DarajaGpaMath.parseCoef(coefText) > 0.0,
                onClick = {
                    val cr = creditsText.replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    onAdd(
                        GpaModuleRow(
                            id = "custom_${UUID.randomUUID()}",
                            nameAr = name.trim(),
                            nameFr = name.trim(),
                            unitKey = "",
                            unitNameAr = "",
                            unitNameFr = "",
                            coefText = coefText.trim().ifBlank { "1" },
                            credits = cr,
                            tdText = "",
                            tpText = "",
                            examText = "",
                            evalStructure = selectedStructure,
                            hasTd = selectedStructure.defaultHasTd,
                            hasTp = selectedStructure.defaultHasTp,
                            preset = defaultPreset,
                            isCustom = true,
                            isManualOverride = false
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.green)
            ) {
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "إضافة"
                        AppLanguage.FRENCH -> "Ajouter"
                        AppLanguage.ENGLISH -> "Add"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "إلغاء"
                        AppLanguage.FRENCH -> "Annuler"
                        AppLanguage.ENGLISH -> "Cancel"
                    },
                    color = palette.muted
                )
            }
        }
    )
}

private fun formatCompact(v: Double): String =
    if (v % 1.0 == 0.0) v.toInt().toString() else DarajaGpaMath.format2(v)
