package com.example.ai

import com.example.viewmodel.DarajaUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Builds a compact, strictly factual, ANONYMIZED **study-only** context string from live
 * [DarajaUiState] for the Daraja AI Study Assistant.
 *
 * Privacy blocklist (NEVER read or emitted):
 * - Grades, scores, averages, GPA, decisions, rankings, acquired/obtained credits, appeals,
 *   debts, absences, or observations (`moyenne*`, `note*`, `creditAcquis`, `creditObtenu`,
 *   `absent`, `observation`, `typeDecision*`, `annualSummary`, `academicDebts`, `recours*`).
 * - Personal identity & private account info (full name, matricule / registration number,
 *   email, phone, password, tokens, UUID, photo, birth date/place, address, NSS/NIN,
 *   residence/room number, wilaya, teachers/instructors, discharge, or meal reservations).
 *
 * Only non-sensitive academic structure & schedule fields are included:
 * institution, track, current year, all enrollment years/levels, semester/module names with
 * curriculum coefficients/unit credits (when present), upcoming general exam schedule, and
 * weekly timetable.
 */
object DarajaAiContextBuilder {
    private const val DEFAULT_MAX_CHARS = 4800
    private const val MAX_HISTORY_YEARS = 12
    private const val MAX_EXAMS = 12
    private const val MAX_SESSIONS = 28
    private const val MAX_SEMESTER_GROUPS = 14
    private const val MAX_MODULES_PER_GROUP = 18

    private data class ModuleEntry(
        val name: String,
        val coef: String? = null
    )

    private data class UnitGroup(
        val name: String,
        val credit: String? = null,
        val modules: LinkedHashMap<String, ModuleEntry> = linkedMapOf()
    )

    private class SemesterBucket(
        val displayLabel: String,
        val sortYearDesc: String = "",
        val modules: LinkedHashMap<String, ModuleEntry> = linkedMapOf(),
        val units: LinkedHashMap<String, UnitGroup> = linkedMapOf()
    )

    fun buildAnonymizedContext(
        state: DarajaUiState,
        maxChars: Int = DEFAULT_MAX_CHARS
    ): String {
        val trackBlock = buildTrackBlock(state)
        val examsBlock = buildUpcomingExamsBlock(state)
        val historyBlock = buildAcademicHistoryBlock(state)
        val timetableBlock = buildTimetableBlock(state)

        // Assemble fixed priority blocks first so the module catalog adapts cleanly to the
        // remaining budget without slicing any section mid-line.
        val fixedBlocks = listOf(trackBlock, examsBlock, historyBlock, timetableBlock)
            .filter { it.isNotBlank() }
        val fixedLength = fixedBlocks.sumOf { it.length } + (fixedBlocks.size * 2)
        val modulesBudget = (maxChars - fixedLength).coerceAtLeast(350)
        val modulesBlock = buildModulesBlock(state, modulesBudget)

        val orderedBlocks = listOf(
            trackBlock,
            examsBlock,
            historyBlock,
            modulesBlock,
            timetableBlock
        ).filter { it.isNotBlank() }

        if (orderedBlocks.isEmpty()) return ""
        val joined = orderedBlocks.joinToString("\n\n")
        return if (joined.length <= maxChars) joined else joined.take(maxChars - 1).trimEnd() + "…"
    }

    private fun buildTrackBlock(state: DarajaUiState): String {
        val enr = state.selectedEnrollment
        val lines = mutableListOf<String>()

        if (enr != null) {
            firstNonBlank(enr.llEtablissementLatin, enr.llEtablissementArabe)
                ?.let { lines.add("University: $it") }
            firstNonBlank(enr.ofLlDomaine, enr.ofLlDomaineArabe)
                ?.let { lines.add("Domain: $it") }
            firstNonBlank(enr.ofLlFiliere, enr.ofLlFiliereArabe)
                ?.let { lines.add("Field: $it") }
            firstNonBlank(enr.ofLlSpecialite, enr.ofLlSpecialiteArabe)
                ?.let { lines.add("Specialty: $it") }
            firstNonBlank(enr.refLibelleCycle, enr.refLibelleCycleAr)
                ?.let { lines.add("Cycle: $it") }
            firstNonBlank(enr.niveauLibelleLongLt, enr.niveauLibelleLongAr)
                ?.let { lines.add("Current level: $it") }
        }

        val currentYear = firstNonBlank(
            enr?.anneeAcademiqueCode,
            state.currentAcademicYear?.code
        )
        if (currentYear != null) {
            lines.add("Current year: $currentYear")
        }

        return if (lines.isEmpty()) "" else "Institution & track:\n" + lines.joinToString("\n")
    }

    private fun buildUpcomingExamsBlock(state: DarajaUiState): String {
        val todayIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("GMT+1")
        }.format(Date())

        val upcoming = state.examSchedule
            .filter { !it.dateExamen.isNullOrBlank() && it.dateExamen.take(10) >= todayIso }
            .sortedBy { "${it.dateExamen?.take(10)} ${it.heureDebut.orEmpty()}" }
            .take(MAX_EXAMS)

        if (upcoming.isEmpty()) return ""
        val lines = upcoming.mapNotNull { ex ->
            val name = firstNonBlank(ex.mcLibelleFr, ex.mcLibelleAr) ?: return@mapNotNull null
            val date = ex.dateExamen?.take(10).orEmpty()
            val start = ex.heureDebut?.trim()?.take(5)?.takeIf { it.isNotEmpty() }
            val end = ex.heureFin?.trim()?.take(5)?.takeIf { it.isNotEmpty() }
            val timeRange = when {
                start != null && end != null -> " $start-$end"
                start != null -> " $start"
                else -> ""
            }
            val place = ex.lieu?.trim()?.takeIf { it.isNotEmpty() }?.let { " @ $it" }.orEmpty()
            val session = ex.sessionLabel?.trim()?.takeIf { it.isNotEmpty() }?.let { " ($it)" }.orEmpty()
            "- $name: $date$timeRange$place$session"
        }
        return if (lines.isEmpty()) "" else "Upcoming exams:\n" + lines.joinToString("\n")
    }

    private fun buildAcademicHistoryBlock(state: DarajaUiState): String {
        val currentUniv = state.selectedEnrollment?.let {
            normalizeKey(firstNonBlank(it.llEtablissementLatin, it.llEtablissementArabe).orEmpty())
        }.orEmpty()

        val source = if (state.enrollments.isNotEmpty()) {
            state.enrollments
        } else {
            listOfNotNull(state.selectedEnrollment)
        }
        if (source.isEmpty()) return ""

        val seen = linkedSetOf<String>()
        val lines = source
            .sortedWith(
                compareByDescending<com.example.api.Enrollment> { it.anneeAcademiqueCode }
                    .thenByDescending { it.anneeAcademiqueId }
            )
            .mapNotNull { enr ->
                val year = enr.anneeAcademiqueCode.trim()
                val level = firstNonBlank(enr.niveauLibelleLongLt, enr.niveauLibelleLongAr)
                val cycle = firstNonBlank(enr.refLibelleCycle, enr.refLibelleCycleAr)
                val track = firstNonBlank(
                    enr.ofLlSpecialite,
                    enr.ofLlSpecialiteArabe,
                    enr.ofLlFiliere,
                    enr.ofLlFiliereArabe
                )
                val univ = firstNonBlank(enr.llEtablissementLatin, enr.llEtablissementArabe)

                val parts = mutableListOf<String>()
                if (level != null) parts.add(level)
                if (cycle != null && (level == null || !level.contains(cycle, ignoreCase = true))) {
                    parts.add("($cycle)")
                }
                val trackSuffix = if (track != null) " — $track" else ""
                val univSuffix = if (univ != null && currentUniv.isNotEmpty() && normalizeKey(univ) != currentUniv) {
                    " | $univ"
                } else ""

                val core = (parts.joinToString(" ") + trackSuffix + univSuffix).trim()
                if (year.isEmpty() && core.isEmpty()) return@mapNotNull null

                val line = if (year.isNotEmpty() && core.isNotEmpty()) "- $year: $core"
                else if (year.isNotEmpty()) "- $year"
                else "- $core"

                if (seen.add(normalizeKey(line))) line else null
            }
            .take(MAX_HISTORY_YEARS)

        return if (lines.isEmpty()) "" else "Academic history (newest first):\n" + lines.joinToString("\n")
    }

    private fun buildModulesBlock(state: DarajaUiState, budgetChars: Int): String {
        val currentLevel = state.selectedEnrollment?.let {
            firstNonBlank(it.niveauLibelleLongLt, it.niveauLibelleLongAr)
        }.orEmpty()
        val currentYear = firstNonBlank(
            state.selectedEnrollment?.anneeAcademiqueCode,
            state.currentAcademicYear?.code
        ).orEmpty()

        // Lookup table of real module coefficients by normalized module name (NO grades read).
        val coefByModule = mutableMapOf<String, String>()
        state.examResults.forEach { res ->
            val modName = firstNonBlank(res.mcLibelleFr, res.mcLibelleAr) ?: return@forEach
            val coef = res.rattachementMcCoefficient?.rawText?.trim()?.takeIf { it.isNotEmpty() }
                ?: return@forEach
            coefByModule.putIfAbsent(normalizeKey(modName), coef)
        }

        val buckets = linkedMapOf<String, SemesterBucket>()

        fun getOrCreateBucket(levelRaw: String?, periodRaw: String?, fallbackLabel: String): SemesterBucket {
            val level = levelRaw?.trim().orEmpty()
            val period = periodRaw?.trim().orEmpty()
            val label = when {
                level.isNotEmpty() && period.isNotEmpty() &&
                    !period.contains(level, ignoreCase = true) -> "$level · $period"
                period.isNotEmpty() -> period
                level.isNotEmpty() -> level
                else -> fallbackLabel
            }
            val key = normalizeKey(label).ifEmpty { normalizeKey(fallbackLabel) }
            return buckets.getOrPut(key) {
                SemesterBucket(
                    displayLabel = label,
                    sortYearDesc = if (level == currentLevel) currentYear else ""
                )
            }
        }

        fun upsertModule(target: LinkedHashMap<String, ModuleEntry>, rawName: String, rawCoef: String?) {
            val cleanName = rawName.trim()
            if (cleanName.isEmpty()) return
            val k = normalizeKey(cleanName)
            val resolvedCoef = rawCoef?.trim()?.takeIf { it.isNotEmpty() } ?: coefByModule[k]
            val existing = target[k]
            if (existing == null) {
                target[k] = ModuleEntry(name = cleanName, coef = resolvedCoef)
            } else if (existing.coef == null && resolvedCoef != null) {
                target[k] = existing.copy(coef = resolvedCoef)
            }
        }

        // 1. Current curriculum modules (names + periods only; NO scores).
        state.courseCoefficients.forEach { c ->
            val name = firstNonBlank(c.mcLibelleFr, c.mcLibelleAr) ?: return@forEach
            val period = firstNonBlank(c.periodeLibelleFr, c.periodeLibelleAr)
            val bucket = getOrCreateBucket(currentLevel, period, "Current semester")
            upsertModule(bucket.modules, name, null)
        }

        // 2. Upcoming exam schedule modules (names + periods only).
        state.examSchedule.forEach { ex ->
            val name = firstNonBlank(ex.mcLibelleFr, ex.mcLibelleAr) ?: return@forEach
            val period = firstNonBlank(ex.periodeLibelleFr, ex.periodeLibelleAr)
            val bucket = getOrCreateBucket(currentLevel, period, "Current semester")
            upsertModule(bucket.modules, name, null)
        }

        // 3. Structural module names from continuous assessment schedule (strictly NO marks/status).
        state.continuousAssessments.forEach { ca ->
            val name = firstNonBlank(ca.rattachementMcMcLibelleFr, ca.rattachementMcMcLibelleAr)
                ?: return@forEach
            val period = firstNonBlank(ca.llPeriode, ca.llPeriodeAr)
            val bucket = getOrCreateBucket(currentLevel, period, "Current semester")
            upsertModule(bucket.modules, name, null)
        }

        // 4. Curriculum structure across current & previous semesters/years from PROGRES:
        //    STRICTLY reads only level, period, UE name, UE curriculum credit, MC name, and
        //    MC coefficient. NEVER reads averages, scores, acquired credits, or decisions.
        state.transcripts.forEach { tr ->
            val level = firstNonBlank(tr.niveauLibelleLongLt, tr.niveauLibelleLongAr)
            val period = firstNonBlank(tr.periodeLibelleFr, tr.periodeLibelleAr)
            val bucket = getOrCreateBucket(level, period, "Previous semester")

            tr.bilanUes.forEach { ue ->
                val ueName = firstNonBlank(ue.ueLibelleFr, ue.ueLibelleAr)
                val ueCredit = ue.credit?.rawText?.trim()?.takeIf { it.isNotEmpty() }
                if (ueName != null) {
                    val ueKey = normalizeKey(ueName)
                    val unitGroup = bucket.units.getOrPut(ueKey) {
                        UnitGroup(name = ueName, credit = ueCredit)
                    }
                    ue.bilanMcs.forEach { mc ->
                        val mcName = firstNonBlank(mc.mcLibelleFr, mc.mcLibelleAr) ?: return@forEach
                        val mcCoef = mc.coefficient?.rawText?.trim()?.takeIf { it.isNotEmpty() }
                        upsertModule(unitGroup.modules, mcName, mcCoef)
                        upsertModule(bucket.modules, mcName, mcCoef)
                    }
                } else {
                    ue.bilanMcs.forEach { mc ->
                        val mcName = firstNonBlank(mc.mcLibelleFr, mc.mcLibelleAr) ?: return@forEach
                        val mcCoef = mc.coefficient?.rawText?.trim()?.takeIf { it.isNotEmpty() }
                        upsertModule(bucket.modules, mcName, mcCoef)
                    }
                }
            }
        }

        // 5. Fallback: module names from examResults that had no period match yet.
        val knownModuleKeys = buckets.values
            .flatMap { it.modules.keys }
            .toMutableSet()
        state.examResults.forEach { res ->
            val name = firstNonBlank(res.mcLibelleFr, res.mcLibelleAr) ?: return@forEach
            val key = normalizeKey(name)
            if (key !in knownModuleKeys) {
                val bucket = getOrCreateBucket(currentLevel, null, "Other modules")
                val coef = res.rattachementMcCoefficient?.rawText?.trim()?.takeIf { it.isNotEmpty() }
                upsertModule(bucket.modules, name, coef)
                knownModuleKeys.add(key)
            }
        }

        if (buckets.isEmpty()) return ""

        val lines = mutableListOf<String>()
        var usedChars = "Modules studied (no grades):\n".length
        val selectedBuckets = buckets.values
            .filter { it.modules.isNotEmpty() }
            .take(MAX_SEMESTER_GROUPS)

        for (bucket in selectedBuckets) {
            val formattedLine = if (bucket.units.isNotEmpty() && budgetChars >= 1400) {
                val unitSegments = bucket.units.values.mapNotNull { unit ->
                    if (unit.modules.isEmpty()) return@mapNotNull null
                    val modList = unit.modules.values.take(MAX_MODULES_PER_GROUP).joinToString(", ") {
                        formatModule(it)
                    }
                    val crTag = unit.credit?.let { " ($it cr)" }.orEmpty()
                    "[${unit.name}$crTag: $modList]"
                }
                if (unitSegments.isNotEmpty()) {
                    "- ${bucket.displayLabel}: ${unitSegments.joinToString("; ")}"
                } else {
                    formatFlatBucket(bucket)
                }
            } else {
                formatFlatBucket(bucket)
            }

            // If unit-annotated line is tight against budget, retry compact flat format.
            val candidate = if (usedChars + formattedLine.length + 1 > budgetChars) {
                formatFlatBucket(bucket)
            } else {
                formattedLine
            }

            if (lines.isNotEmpty() && usedChars + candidate.length + 1 > budgetChars) {
                lines.add("... (more semesters omitted for brevity)")
                break
            }
            lines.add(candidate)
            usedChars += candidate.length + 1
        }

        return if (lines.isEmpty()) "" else "Modules studied (no grades):\n" + lines.joinToString("\n")
    }

    private fun formatFlatBucket(bucket: SemesterBucket): String {
        val limited = bucket.modules.values.take(MAX_MODULES_PER_GROUP)
        val joined = limited.joinToString(", ") { formatModule(it) }
        val extra = bucket.modules.size - limited.size
        val suffix = if (extra > 0) ", +$extra more" else ""
        return "- ${bucket.displayLabel}: $joined$suffix"
    }

    private fun formatModule(mod: ModuleEntry): String =
        if (mod.coef != null) "${mod.name} (coef ${mod.coef})" else mod.name

    private fun buildTimetableBlock(state: DarajaUiState): String {
        val useCustom = (state.preferCustomTimetable && state.customTimetableEntries.isNotEmpty()) ||
            (state.weeklySessions.isEmpty() && state.customTimetableEntries.isNotEmpty())

        // Never include teacher / instructor names.
        val lines = if (useCustom) {
            state.customTimetableEntries
                .sortedWith(compareBy({ daySortOrder(it.dayId) }, { it.startTime }))
                .take(MAX_SESSIONS)
                .mapNotNull { entry ->
                    val name = entry.moduleName.trim()
                    if (name.isEmpty()) return@mapNotNull null
                    val day = dayNameEn(entry.dayId)
                    val type = normalizeSessionType(entry.type)
                    val room = entry.room.trim().takeIf { it.isNotEmpty() }?.let { " @ $it" }.orEmpty()
                    "- $day ${entry.startTime}-${entry.endTime} [$type] $name$room"
                }
        } else {
            state.weeklySessions
                .sortedWith(compareBy({ daySortOrder(it.jourId) }, { it.plageHoraireHeureDebut }))
                .take(MAX_SESSIONS)
                .mapNotNull { s ->
                    val name = firstNonBlank(s.matiere, s.matiereAr) ?: return@mapNotNull null
                    val day = s.jourLibelleFr.ifBlank { dayNameEn(s.jourId) }
                    val start = s.plageHoraireHeureDebut.take(5)
                    val end = s.plageHoraireHeureFin.take(5)
                    val type = normalizeSessionType(s.ap)
                    val room = s.refLieuDesignation?.trim()?.takeIf { it.isNotEmpty() }?.let { " @ $it" }.orEmpty()
                    "- $day $start-$end [$type] $name$room"
                }
        }
        return if (lines.isEmpty()) "" else "Weekly timetable:\n" + lines.joinToString("\n")
    }

    private fun normalizeSessionType(raw: String): String {
        val cleaned = raw.trim().uppercase(Locale.US)
        return when {
            cleaned.contains("TP") -> "TP"
            cleaned.contains("TD") -> "TD"
            cleaned.contains("CM") || cleaned.contains("COURS") -> "CM"
            cleaned.isNotEmpty() -> cleaned
            else -> "CM"
        }
    }

    private fun firstNonBlank(vararg values: String?): String? =
        values.firstOrNull { !it.isNullOrBlank() }?.trim()

    private fun normalizeKey(text: String): String =
        text.trim().lowercase(Locale.ROOT).replace(Regex("""\s+"""), " ")

    private fun daySortOrder(dayId: Int): Int = when (dayId) {
        7 -> 0 // Saturday
        1 -> 1 // Sunday
        2 -> 2 // Monday
        3 -> 3 // Tuesday
        4 -> 4 // Wednesday
        5 -> 5 // Thursday
        6 -> 6 // Friday
        else -> 7
    }

    private fun dayNameEn(dayId: Int): String = when (dayId) {
        7 -> "Sat"
        1 -> "Sun"
        2 -> "Mon"
        3 -> "Tue"
        4 -> "Wed"
        5 -> "Thu"
        6 -> "Fri"
        else -> "Day"
    }
}
