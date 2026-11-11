import { z } from 'zod';

/**
 * Runtime Zod schemas matching the real PROGRES / WebEtu (MESRS) server responses
 * from github.com/AliAkrem/progres.
 *
 * Accuracy Rules:
 * - Strict runtime type validation (rejects non-numeric grades or malformed structures).
 * - Individual missing/null fields are preserved as null/undefined so the UI renders "—"
 *   for that field only (and "Not published yet" for unpublished grades) instead of
 *   crashing or showing a blank screen.
 * - Never rounds, recomputes, guesses, or fills missing grades with 0.
 */

const NullableString = z.string().nullable().optional();
const NullableNumber = z.number().nullable().optional();
const NullableInt = z.number().int().nullable().optional();
const NullableBool = z.boolean().nullable().optional();

// 1. AuthResponse (lib/features/auth/data/models/auth_response.dart)
export const AuthResponseSchema = z.object({
  userName: NullableString,
  uuid: z.string().min(1),
  userId: NullableInt,
  idIndividu: NullableInt,
  etablissementId: NullableInt,
  token: z.string().min(1),
  expirationDate: NullableString,
});
export type AuthResponse = z.infer<typeof AuthResponseSchema>;

// 2. StudentBasicInfo (lib/features/profile/data/models/student_basic_info.dart)
export const StudentBasicInfoSchema = z.object({
  dateNaissance: NullableString,
  id: NullableInt,
  lieuNaissance: NullableString,
  lieuNaissanceArabe: NullableString,
  nomArabe: NullableString,
  nomLatin: NullableString,
  nss: NullableString,
  prenomArabe: NullableString,
  prenomLatin: NullableString,
});
export type StudentBasicInfo = z.infer<typeof StudentBasicInfoSchema>;

// 3. AcademicYear (lib/features/profile/data/models/academic_year.dart)
export const AcademicYearSchema = z.object({
  id: z.number().int(),
  code: NullableString,
});
export type AcademicYear = z.infer<typeof AcademicYearSchema>;

// 4. StudentDetailedInfo (lib/features/profile/data/models/student_detailed_info.dart)
export const StudentDetailedInfoSchema = z.object({
  anneeAcademiqueCode: NullableString,
  anneeAcademiqueId: NullableInt,
  id: NullableInt,
  individuNomArabe: NullableString,
  individuNomLatin: NullableString,
  individuPrenomArabe: NullableString,
  individuPrenomLatin: NullableString,
  niveauId: NullableInt,
  niveauLibelleLongAr: NullableString,
  niveauLibelleLongLt: NullableString,
  numeroInscription: NullableString,
  ouvertureOffreFormationId: NullableInt,
  photo: NullableString,
  refLibelleCycle: NullableString,
  refLibelleCycleAr: NullableString,
  situationId: NullableInt,
  transportPaye: NullableBool,
});
export type StudentDetailedInfo = z.infer<typeof StudentDetailedInfoSchema>;

// 5. AcademicPeriod (lib/features/profile/data/models/academic_period.dart)
export const AcademicPeriodSchema = z.object({
  code: NullableString,
  id: z.number().int(),
  libelleLongAr: NullableString,
  libelleLongArCycle: NullableString,
  libelleLongArNiveau: NullableString,
  libelleLongFrCycle: NullableString,
  libelleLongFrNiveau: NullableString,
  libelleLongLt: NullableString,
  rang: NullableInt,
});
export const AcademicPeriodListSchema = z.array(AcademicPeriodSchema);
export type AcademicPeriod = z.infer<typeof AcademicPeriodSchema>;

// 6. Enrollment (lib/features/enrollment/data/models/enrollment.dart)
export const EnrollmentSchema = z.object({
  anneeAcademiqueCode: NullableString,
  anneeAcademiqueId: z.number().int(),
  id: z.number().int(),
  llEtablissementArabe: NullableString,
  llEtablissementLatin: NullableString,
  niveauId: NullableInt,
  niveauLibelleLongAr: NullableString,
  niveauLibelleLongLt: NullableString,
  numeroInscription: NullableString,
  ofLlDomaine: NullableString,
  ofLlDomaineArabe: NullableString,
  ofLlFiliere: NullableString,
  ofLlFiliereArabe: NullableString,
  ofLlSpecialite: NullableString,
  ofLlSpecialiteArabe: NullableString,
  ouvertureOffreFormationId: NullableInt,
  refLibelleCycle: NullableString,
  refLibelleCycleAr: NullableString,
  situationId: NullableInt,
});
export const EnrollmentListSchema = z.array(EnrollmentSchema);
export type Enrollment = z.infer<typeof EnrollmentSchema>;

// 7. ExamResult (lib/features/academics/data/models/exam_result.dart)
export const ExamResultSchema = z.object({
  autorisationDemandeRecours: NullableBool,
  dateDebutDepotRecours: NullableString,
  dateLimiteDepotRecours: NullableString,
  id: z.number().int(),
  idPeriode: NullableInt,
  id_dia: NullableInt,
  mcLibelleAr: NullableString,
  mcLibelleFr: NullableString,
  noteExamen: NullableNumber,
  planningSessionId: NullableInt,
  planningSessionIntitule: NullableString,
  rattachementMcCoefficient: NullableNumber,
  rattachementMcId: NullableInt,
  recoursAccorde: NullableBool,
  recoursDemande: NullableBool,
});
export const ExamResultListSchema = z.array(ExamResultSchema);
export type ExamResult = z.infer<typeof ExamResultSchema>;

// 8. ContinuousAssessment (lib/features/academics/data/models/continuous_assessment.dart)
export const ContinuousAssessmentSchema = z.object({
  absent: NullableBool,
  apCode: NullableString,
  autorisationDemandeRecours: NullableBool,
  id: z.number().int(),
  id_dia: NullableInt,
  llPeriode: NullableString,
  llPeriodeAr: NullableString,
  note: NullableNumber,
  observation: NullableString,
  rattachementMcMcLibelleAr: NullableString,
  rattachementMcMcLibelleFr: NullableString,
  recoursAccorde: NullableBool,
  recoursDemande: NullableBool,
});
export const ContinuousAssessmentListSchema = z.array(ContinuousAssessmentSchema);
export type ContinuousAssessment = z.infer<typeof ContinuousAssessmentSchema>;

// 9. AcademicTranscript & Nested Units/Modules (lib/features/transcript/data/models/academic_transcript.dart)
export const TranscriptModuleComponentSchema = z.object({
  coefficient: NullableNumber,
  creditObtenu: NullableNumber,
  id_bilan_ue: NullableInt,
  mcLibelleAr: NullableString,
  mcLibelleFr: NullableString,
  moyenneGenerale: NullableNumber,
});
export type TranscriptModuleComponent = z.infer<typeof TranscriptModuleComponentSchema>;

export const TranscriptUnitSchema = z.object({
  moyenne: NullableNumber,
  credit: NullableNumber,
  creditAcquis: NullableNumber,
  id_bilan_session: NullableInt,
  ueLibelleAr: NullableString,
  ueLibelleFr: NullableString,
  ueNatureLcAr: NullableString,
  ueNatureLcFr: NullableString,
  bilanMcs: z.array(TranscriptModuleComponentSchema).nullable().optional(),
});
export type TranscriptUnit = z.infer<typeof TranscriptUnitSchema>;

export const AcademicTranscriptSchema = z.object({
  moyenne: NullableNumber,
  moyenneSemestre: NullableNumber,
  moyenneSn: NullableNumber,
  creditAcquis: NullableNumber,
  id: z.number().int(),
  niveauLibelleLongAr: NullableString,
  niveauLibelleLongLt: NullableString,
  periodeLibelleAr: NullableString,
  periodeLibelleFr: NullableString,
  bilanUes: z.array(TranscriptUnitSchema).nullable().optional(),
});
export const AcademicTranscriptListSchema = z.array(AcademicTranscriptSchema);
export type AcademicTranscript = z.infer<typeof AcademicTranscriptSchema>;

// 10. AnnualTranscriptSummary (lib/features/transcript/data/models/annual_transcript_summary.dart)
export const AnnualTranscriptSummarySchema = z.object({
  creditAcquis: NullableNumber,
  moyenne: NullableNumber,
  typeDecisionLibelleAr: NullableString,
  typeDecisionLibelleFr: NullableString,
});
export const AnnualTranscriptSummaryListSchema = z.array(AnnualTranscriptSummarySchema);
export type AnnualTranscriptSummary = z.infer<typeof AnnualTranscriptSummarySchema>;

// 11. CourseCoefficient (lib/features/subject/data/models/course_coefficient.dart)
export const CourseCoefficientSchema = z.object({
  coefficientControleContinu: NullableNumber,
  coefficientControleIntermediaire: NullableNumber,
  coefficientExamen: NullableNumber,
  mcLibelleAr: NullableString,
  mcLibelleFr: NullableString,
  periodeLibelleAr: NullableString,
  periodeLibelleFr: NullableString,
});
export const CourseCoefficientListSchema = z.array(CourseCoefficientSchema);
export type CourseCoefficient = z.infer<typeof CourseCoefficientSchema>;

// 12. StudentGroup (lib/features/groups/data/models/group.dart)
export const StudentGroupSchema = z.object({
  id: z.number().int(),
  nomGroupePedagogique: NullableString,
  nomSection: NullableString,
  periodeId: NullableInt,
  periodeLibelleLongLt: NullableString,
});
export const StudentGroupListSchema = z.array(StudentGroupSchema);
export type StudentGroup = z.infer<typeof StudentGroupSchema>;

// 13. CourseSession / Weekly Timetable (lib/features/timeline/data/models/course_session.dart)
export const CourseSessionSchema = z.object({
  ap: NullableString,
  groupe: NullableString,
  id: z.number().int(),
  jourId: NullableInt,
  jourLibelleAr: NullableString,
  jourLibelleFr: NullableString,
  matiere: NullableString,
  matiereAr: NullableString,
  nomEnseignantArabe: NullableString,
  nomEnseignantLatin: NullableString,
  periodeId: NullableInt,
  plageHoraireHeureDebut: NullableString,
  plageHoraireHeureFin: NullableString,
  plageHoraireLibelleFr: NullableString,
  prenomEnseignantArabe: NullableString,
  prenomEnseignantLatin: NullableString,
  refLieuDesignation: NullableString,
});
export const CourseSessionListSchema = z.array(CourseSessionSchema);
export type CourseSession = z.infer<typeof CourseSessionSchema>;

// 14. DebtCourse & AcademicYearDebt (lib/features/debts/data/models/)
export const DebtCourseSchema = z.object({
  mcFr: NullableString,
  mcAr: NullableString,
  nfr: NullableString,
  nar: NullableString,
  pfr: NullableString,
  par: NullableString,
  m: NullableNumber,
  md: NullableNumber,
  cc: NullableNumber,
  ccd: NullableNumber,
  ex: NullableNumber,
  exd: NullableNumber,
});
export const AcademicYearDebtSchema = z.object({
  annee: NullableString,
  id_annee_academique: NullableInt,
  rang: NullableInt,
  dette: z.array(DebtCourseSchema).nullable().optional(),
});
export const AcademicYearDebtListSchema = z.array(AcademicYearDebtSchema);
export type DebtCourse = z.infer<typeof DebtCourseSchema>;
export type AcademicYearDebt = z.infer<typeof AcademicYearDebtSchema>;

// 15. StudentDischarge (lib/features/discharge/data/models/discharge.dart)
const CoercedBoolSchema = z
  .union([z.boolean(), z.number(), z.string(), z.null(), z.undefined()])
  .transform((val) => {
    if (typeof val === 'boolean') return val;
    if (typeof val === 'number') return val === 1;
    if (typeof val === 'string') return val.toLowerCase() === 'true' || val === '1';
    return false;
  });

export const StudentDischargeSchema = z.object({
  sitDep: CoercedBoolSchema,
  sitBf: CoercedBoolSchema,
  sitBc: CoercedBoolSchema,
  sitRu: CoercedBoolSchema,
  sitBrs: CoercedBoolSchema,
});
export const StudentDischargeListSchema = z.array(StudentDischargeSchema);
export type StudentDischarge = z.infer<typeof StudentDischargeSchema>;
