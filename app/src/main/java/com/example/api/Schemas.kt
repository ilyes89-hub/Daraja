package com.example.api

/**
 * Thrown whenever a server response violates the verified PROGRES schema
 * (e.g. invalid JSON root, missing core record identity, or wrong primitive field type).
 * UI catches this and displays a readable step-specific diagnostic message:
 * "Couldn't read data from the server – not showing possibly wrong numbers (Schema: X, Field: Y)"
 */
class SchemaValidationException(
    val schemaName: String,
    val reason: String
) : Exception("Schema validation failed for $schemaName: $reason")

/**
 * Preserves BOTH the exact verbatim string token from the server response
 * (so numbers are never rounded, reformatted, or guessed) AND the parsed numeric value
 * for visual color cues on the /20 scale.
 */
data class VerbatimNumber(
    val rawText: String,
    val numericValue: Double
)

// 1. AuthResponse (lib/features/auth/data/models/auth_response.dart)
data class AuthResponse(
    val userName: String,
    val uuid: String,
    val userId: Int?,
    val idIndividu: Int?,
    val etablissementId: Int?,
    val token: String,
    val expirationDate: String?
)

// 2. StudentBasicInfo (lib/features/profile/data/models/student_basic_info.dart)
data class StudentBasicInfo(
    val dateNaissance: String,
    val id: Int,
    val lieuNaissance: String,
    val lieuNaissanceArabe: String,
    val nomArabe: String,
    val nomLatin: String,
    val nss: String,
    val prenomArabe: String,
    val prenomLatin: String
)

// 3. AcademicYear (lib/features/profile/data/models/academic_year.dart)
data class AcademicYear(
    val id: Int,
    val code: String
)

// 4. StudentDetailedInfo (lib/features/profile/data/models/student_detailed_info.dart)
data class StudentDetailedInfo(
    val anneeAcademiqueCode: String,
    val anneeAcademiqueId: Int,
    val id: Int,
    val individuNomArabe: String,
    val individuNomLatin: String,
    val individuPrenomArabe: String,
    val individuPrenomLatin: String,
    val niveauId: Int,
    val niveauLibelleLongAr: String,
    val niveauLibelleLongLt: String,
    val numeroInscription: String,
    val ouvertureOffreFormationId: Int,
    val photo: String?,
    val refLibelleCycle: String,
    val refLibelleCycleAr: String,
    val situationId: Int,
    val transportPaye: Boolean?
)

// 5. AcademicPeriod (lib/features/profile/data/models/academic_period.dart)
data class AcademicPeriod(
    val code: String,
    val id: Int,
    val libelleLongAr: String,
    val libelleLongArCycle: String,
    val libelleLongArNiveau: String,
    val libelleLongFrCycle: String,
    val libelleLongFrNiveau: String,
    val libelleLongLt: String,
    val rang: Int
)

// 6. Enrollment (lib/features/enrollment/data/models/enrollment.dart)
data class Enrollment(
    val anneeAcademiqueCode: String,
    val anneeAcademiqueId: Int,
    val id: Int,
    val llEtablissementArabe: String?,
    val llEtablissementLatin: String?,
    val niveauId: Int,
    val niveauLibelleLongAr: String?,
    val niveauLibelleLongLt: String?,
    val numeroInscription: String?,
    val ofLlDomaine: String?,
    val ofLlDomaineArabe: String?,
    val ofLlFiliere: String?,
    val ofLlFiliereArabe: String?,
    val ofLlSpecialite: String?,
    val ofLlSpecialiteArabe: String?,
    val ouvertureOffreFormationId: Int,
    val refLibelleCycle: String?,
    val refLibelleCycleAr: String?,
    val situationId: Int
)

// 7. ExamResult (lib/features/academics/data/models/exam_result.dart)
data class ExamResult(
    val autorisationDemandeRecours: Boolean,
    val dateDebutDepotRecours: String?,
    val dateLimiteDepotRecours: String?,
    val id: Int,
    val idPeriode: Int,
    val idDia: Int,
    val mcLibelleAr: String,
    val mcLibelleFr: String,
    val noteExamen: VerbatimNumber?,
    val planningSessionId: Int,
    val planningSessionIntitule: String,
    val rattachementMcCoefficient: VerbatimNumber?,
    val rattachementMcId: Int,
    val recoursAccorde: Boolean?,
    val recoursDemande: Boolean?
)

// 8. ContinuousAssessment (lib/features/academics/data/models/continuous_assessment.dart)
data class ContinuousAssessment(
    val absent: Boolean?,
    val apCode: String,
    val autorisationDemandeRecours: Boolean,
    val id: Int,
    val idDia: Int,
    val llPeriode: String,
    val llPeriodeAr: String,
    val note: VerbatimNumber?,
    val observation: String?,
    val rattachementMcMcLibelleAr: String,
    val rattachementMcMcLibelleFr: String,
    val recoursAccorde: Boolean?,
    val recoursDemande: Boolean?
)

// 9. AcademicTranscript (lib/features/transcript/data/models/academic_transcript.dart)
data class TranscriptModuleComponent(
    val coefficient: VerbatimNumber?,
    val creditObtenu: VerbatimNumber?,
    val idBilanUe: Int,
    val mcLibelleAr: String,
    val mcLibelleFr: String,
    val moyenneGenerale: VerbatimNumber?
)

data class TranscriptUnit(
    val moyenne: VerbatimNumber?,
    val credit: VerbatimNumber?,
    val creditAcquis: VerbatimNumber?,
    val idBilanSession: Int,
    val ueLibelleAr: String,
    val ueLibelleFr: String,
    val ueNatureLcAr: String,
    val ueNatureLcFr: String,
    val bilanMcs: List<TranscriptModuleComponent>
)

data class AcademicTranscript(
    val moyenne: VerbatimNumber?,
    val moyenneSemestre: VerbatimNumber?,
    val moyenneSn: VerbatimNumber?,
    val creditAcquis: VerbatimNumber?,
    val id: Int,
    val niveauLibelleLongAr: String,
    val niveauLibelleLongLt: String,
    val periodeLibelleAr: String,
    val periodeLibelleFr: String,
    val bilanUes: List<TranscriptUnit>
)

// 10. AnnualTranscriptSummary (lib/features/transcript/data/models/annual_transcript_summary.dart)
data class AnnualTranscriptSummary(
    val creditAcquis: VerbatimNumber?,
    val moyenne: VerbatimNumber?,
    val typeDecisionLibelleAr: String?,
    val typeDecisionLibelleFr: String?
)

// 11. CourseCoefficient (lib/features/subject/data/models/course_coefficient.dart)
data class CourseCoefficient(
    val coefficientControleContinu: VerbatimNumber?,
    val coefficientControleIntermediaire: VerbatimNumber?,
    val coefficientExamen: VerbatimNumber?,
    val mcLibelleAr: String,
    val mcLibelleFr: String,
    val periodeLibelleAr: String,
    val periodeLibelleFr: String
)

// 12. StudentGroup (lib/features/groups/data/models/group.dart)
data class StudentGroup(
    val id: Int,
    val nomGroupePedagogique: String,
    val nomSection: String,
    val periodeId: Int,
    val periodeLibelleLongLt: String
)

// 13. CourseSession (lib/features/timeline/data/models/course_session.dart)
data class CourseSession(
    val ap: String,
    val groupe: String,
    val id: Int,
    val jourId: Int,
    val jourLibelleAr: String,
    val jourLibelleFr: String,
    val matiere: String,
    val matiereAr: String,
    val nomEnseignantArabe: String?,
    val nomEnseignantLatin: String?,
    val periodeId: Int,
    val plageHoraireHeureDebut: String,
    val plageHoraireHeureFin: String,
    val plageHoraireLibelleFr: String,
    val prenomEnseignantArabe: String?,
    val prenomEnseignantLatin: String?,
    val refLieuDesignation: String?
)

// 14. AcademicYearDebt & DebtCourse (lib/features/debts/data/models/)
data class DebtCourse(
    val mcFr: String,
    val mcAr: String,
    val nfr: String,
    val nar: String,
    val pfr: String,
    val par: String,
    val m: VerbatimNumber?,
    val md: VerbatimNumber?,
    val cc: VerbatimNumber?,
    val ccd: VerbatimNumber?,
    val ex: VerbatimNumber?,
    val exd: VerbatimNumber?
)

data class AcademicYearDebt(
    val annee: String,
    val idAnneeAcademique: Int,
    val rang: Int,
    val dette: List<DebtCourse>
)

// 15. StudentDischarge (lib/features/discharge/data/models/discharge.dart)
data class StudentDischarge(
    val sitDep: Boolean,
    val sitBf: Boolean,
    val sitBc: Boolean,
    val sitRu: Boolean,
    val sitBrs: Boolean
)

// 16. Dynamic API Configuration (/infos/configuration)
data class AppConfiguration(
    val urlApiOnou: String,
    val urlApiTrans: String
)

// 17. Wilaya Inscription (/infos/wilayaInscription/{diaId})
data class WilayaInscription(
    val wilayaCode: String,
    val wilayaLabelFr: String?,
    val wilayaLabelAr: String?
)

// 18. Student Accommodation / Residence (/infos/bac/{uuid}/demandesHebregement)
data class AccommodationInfo(
    val id: Int?,
    val douLabelFr: String?,
    val douLabelAr: String?,
    val residenceCode: String?,
    val residenceLabelFr: String?,
    val residenceLabelAr: String?,
    val pavillon: String?,
    val chambre: String?,
    val wilayaCode: String?,
    val wilayaLabelFr: String?,
    val wilayaLabelAr: String?,
    val anneeAcademiqueCode: String?,
    val accepted: Boolean?,
    val idResidance: String? = null,
    val idAnneeAcademique: Int? = null,
    val wilayaId: String? = null
)

// 19. Student Transport Demand Status (/infos/demandeTransport/{uuid}/{diaId})
data class TransportStatus(
    val id: Int?,
    val paid: Boolean?,
    val accepted: Boolean?,
    val anneeAcademiqueCode: String?,
    val refLibelleFr: String?,
    val refLibelleAr: String?,
    val wilayaLabelFr: String?,
    val wilayaLabelAr: String?
)

// 20. Exam Schedule (/infos/Examens/{ouvertureOffreFormationId}/niveau/{niveauId}/examens)
data class ExamScheduleItem(
    val id: Int,
    val mcLibelleFr: String,
    val mcLibelleAr: String,
    val dateExamen: String?,
    val heureDebut: String?,
    val heureFin: String?,
    val lieu: String?,
    val groupe: String?,
    val section: String?,
    val periodeLibelleFr: String?,
    val periodeLibelleAr: String?,
    val sessionLabel: String?
)

// 21. ONOU Restaurant / Depot ({onouBase}/getdepotres)
data class OnouDepot(
    val idDepot: Int,
    val name: String,
    val code: String?,
    val idRaw: String = idDepot.toString(),
    val nameAr: String? = null,
    val nameFr: String? = null
)

// 22. ONOU Meal Reservation ({onouBase}/meal-reservations/student)
data class MealReservation(
    val id: String,
    val dateReserve: String,
    val menuType: Int, // 1=Breakfast, 2=Lunch, 3=Dinner
    val idDepot: Int?,
    val depotName: String?,
    val status: String?,
    val depotNameAr: String? = null,
    val depotNameFr: String? = null,
    val canDelete: Boolean = true
)

// 23. MyBus Line & Departure Times
data class BusStopCoord(
    val name: String,
    val lat: Double? = null,
    val lng: Double? = null
)

data class BusLine(
    val id: String,
    val name: String,
    val startStation: String?,
    val endStation: String?,
    val code: String?,
    val nameAr: String? = null,
    val nameFr: String? = null,
    val stops: List<String> = emptyList(),
    val originLat: Double? = null,
    val originLng: Double? = null,
    val destLat: Double? = null,
    val destLng: Double? = null,
    val stopCoords: List<BusStopCoord> = emptyList()
)

data class BusStartTime(
    val id: String?,
    val time: String,
    val direction: String?
)

data class FavoriteBusLine(
    val id: String,
    val name: String,
    val startStation: String?,
    val endStation: String?
)

data class LiveBusPosition(
    val busId: String,
    val lineId: String,
    val lat: Double,
    val lng: Double,
    val label: String? = null,
    val updatedAt: String? = null
)

// 24. Student Absences & Exclusions (/infos/bac/{uuid}/dias/{diaId}/absences & /infos/dias/{diaId}/exclusions)
enum class AbsenceStanding {
    NORMAL,
    WARNING,
    EXCLUDED
}

data class AbsenceRecord(
    val id: String,
    val moduleNameFr: String,
    val moduleNameAr: String,
    val sessionType: String?,
    val date: String?,
    val time: String?,
    val justified: Boolean,
    val reason: String?,
    val standing: AbsenceStanding = AbsenceStanding.NORMAL,
    val exclusionNote: String? = null,
    val countWeight: Int = 1,
    val isExclusionOnly: Boolean = false
)

data class ModuleAbsenceGroup(
    val key: String,
    val moduleNameFr: String,
    val moduleNameAr: String,
    val sessionTypes: List<String>,
    val records: List<AbsenceRecord>,
    val totalCount: Int,
    val justifiedCount: Int,
    val unjustifiedCount: Int,
    val standing: AbsenceStanding,
    val exclusionNote: String? = null
)

data class AbsencesPayload(
    val records: List<AbsenceRecord>,
    val serverEndpointMissing: Boolean = false
)
