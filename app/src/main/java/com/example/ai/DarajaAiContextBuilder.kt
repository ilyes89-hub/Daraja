package com.example.ai

import com.example.viewmodel.DarajaUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Builds a compact, strictly factual, ANONYMIZED academic context string from live
 * [DarajaUiState] for the Daraja AI Study Assistant.
 *
 * Privacy guarantees:
 * - NEVER includes full name, matricule / registration number, email, password, tokens,
 *   UUID, birth date, photo, or residence room/address.
 * - NEVER invents missing fields.
 */
object DarajaAiContextBuilder {
    private const val MAX_MODULES = 20
    private const val MAX_EXAMS = 10
    private const val MAX_SESSIONS = 24

    fun buildAnonymizedContext(
        state: DarajaUiState,
        maxChars: Int = 4000
    ): String {
        val sections = mutableListOf<String>()

        state.selectedEnrollment?.let { enr ->
            val profileLines = mutableListOf<String>()
            val university = enr.llEtablissementLatin?.takeIf { it.isNotBlank() }
                ?: enr.llEtablissementArabe?.takeIf { it.isNotBlank() }
            if (university != null) profileLines.add("University: $university")

            val domain = enr.ofLlDomaine?.takeIf { it.isNotBlank() }
                ?: enr.ofLlDomaineArabe?.takeIf { it.isNotBlank() }
            if (domain != null) profileLines.add("Domain: $domain")

            val field = enr.ofLlFiliere?.takeIf { it.isNotBlank() }
                ?: enr.ofLlFiliereArabe?.takeIf { it.isNotBlank() }
            if (field != null) profileLines.add("Field: $field")

            val specialty = enr.ofLlSpecialite?.takeIf { it.isNotBlank() }
                ?: enr.ofLlSpecialiteArabe?.takeIf { it.isNotBlank() }
            if (specialty != null) profileLines.add("Specialty: $specialty")

            val level = enr.niveauLibelleLongLt?.takeIf { it.isNotBlank() }
                ?: enr.niveauLibelleLongAr?.takeIf { it.isNotBlank() }
            if (level != null) profileLines.add("Level: $level")

            val cycle = enr.refLibelleCycle?.takeIf { it.isNotBlank() }
                ?: enr.refLibelleCycleAr?.takeIf { it.isNotBlank() }
            if (cycle != null) profileLines.add("Cycle: $cycle")

            if (enr.anneeAcademiqueCode.isNotBlank()) {
                profileLines.add("Academic year: ${enr.anneeAcademiqueCode}")
            }

            if (profileLines.isNotEmpty()) {
                sections.add("Academic profile (anonymized):\n" + profileLines.joinToString("\n"))
            }
        }

        val semesters = buildSet {
            state.courseCoefficients.forEach { c ->
                val p = c.periodeLibelleFr.ifBlank { c.periodeLibelleAr }.trim()
                if (p.isNotEmpty()) add(p)
            }
            state.transcripts.forEach { t ->
                val p = t.periodeLibelleFr.ifBlank { t.periodeLibelleAr }.trim()
                if (p.isNotEmpty()) add(p)
            }
        }
        if (semesters.isNotEmpty()) {
            sections.add("Semesters: " + semesters.joinToString(", "))
        }

        val modules = linkedSetOf<String>()
        state.courseCoefficients.forEach { c ->
            val name = c.mcLibelleFr.ifBlank { c.mcLibelleAr }.trim()
            if (name.isNotEmpty()) modules.add(name)
        }
        state.examResults.forEach { r ->
            val name = r.mcLibelleFr.ifBlank { r.mcLibelleAr }.trim()
            if (name.isNotEmpty()) modules.add(name)
        }
        state.transcripts.forEach { t ->
            t.bilanUes.forEach { ue ->
                ue.bilanMcs.forEach { mc ->
                    val name = mc.mcLibelleFr.ifBlank { mc.mcLibelleAr }.trim()
                    if (name.isNotEmpty()) modules.add(name)
                }
            }
        }
        if (modules.isNotEmpty()) {
            val limited = modules.take(MAX_MODULES)
            val suffix = if (modules.size > MAX_MODULES) "\n... (${modules.size - MAX_MODULES} more)" else ""
            sections.add("Modules:\n- " + limited.joinToString("\n- ") + suffix)
        }

        val todayIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("GMT+1")
        }.format(Date())
        val upcomingExams = state.examSchedule
            .filter { !it.dateExamen.isNullOrBlank() && it.dateExamen.take(10) >= todayIso }
            .sortedBy { "${it.dateExamen?.take(10)} ${it.heureDebut.orEmpty()}" }
            .take(MAX_EXAMS)
        if (upcomingExams.isNotEmpty()) {
            val lines = upcomingExams.map { ex ->
                val name = ex.mcLibelleFr.ifBlank { ex.mcLibelleAr }.trim()
                val date = ex.dateExamen?.take(10).orEmpty()
                val time = ex.heureDebut?.trim()?.takeIf { it.isNotEmpty() }?.let { " $it" }.orEmpty()
                val place = ex.lieu?.trim()?.takeIf { it.isNotEmpty() }?.let { " @ $it" }.orEmpty()
                "- $name: $date$time$place"
            }
            sections.add("Upcoming exams:\n" + lines.joinToString("\n"))
        }

        val timetableLines = if (state.preferCustomTimetable && state.customTimetableEntries.isNotEmpty()) {
            state.customTimetableEntries
                .sortedWith(compareBy({ daySortOrder(it.dayId) }, { it.startTime }))
                .take(MAX_SESSIONS)
                .map { entry ->
                    val day = dayNameEn(entry.dayId)
                    val room = entry.room.trim().takeIf { it.isNotEmpty() }?.let { " @ $it" }.orEmpty()
                    "- $day ${entry.startTime}-${entry.endTime} [${entry.type}] ${entry.moduleName}$room"
                }
        } else {
            state.weeklySessions
                .sortedWith(compareBy({ daySortOrder(it.jourId) }, { it.plageHoraireHeureDebut }))
                .take(MAX_SESSIONS)
                .map { s ->
                    val day = s.jourLibelleFr.ifBlank { dayNameEn(s.jourId) }
                    val name = s.matiere.ifBlank { s.matiereAr }.trim()
                    val start = s.plageHoraireHeureDebut.take(5)
                    val end = s.plageHoraireHeureFin.take(5)
                    val room = s.refLieuDesignation?.trim()?.takeIf { it.isNotEmpty() }?.let { " @ $it" }.orEmpty()
                    "- $day $start-$end [${s.ap}] $name$room"
                }
        }
        if (timetableLines.isNotEmpty()) {
            sections.add("Weekly timetable:\n" + timetableLines.joinToString("\n"))
        }

        if (sections.isEmpty()) return ""
        val joined = sections.joinToString("\n\n")
        return if (joined.length <= maxChars) joined else joined.take(maxChars - 1) + "…"
    }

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
