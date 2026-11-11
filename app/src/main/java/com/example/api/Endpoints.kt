package com.example.api

import java.net.URLEncoder

/**
 * Typed error thrown when an endpoint or server feature is not present
 * in the attached open-source reference client (github.com/AliAkrem/progres).
 * Per specification: never guess or invent endpoints.
 */
class NotConfiguredError(
    val featureName: String,
    override val message: String = "Endpoint for '$featureName' is not present in the attached PROGRES reference source code."
) : Exception(message)

/**
 * Official PROGRES / WebEtu (MESRS) endpoints extracted strictly from:
 * - lib/core/network/api_client.dart
 * - lib/features/discharge/data/services/discharge_api_client.dart
 * - lib/features/{feature}/data/repositories/{name}_repository_impl.dart
 */
object ProgresEndpoints {
    const val PROGRES_BASE_URL = "https://progres.mesrs.dz/api"
    const val QUITTANCE_BASE_URL = "https://quittance.mesrs.dz/api"

    val ALLOWED_HOSTS = setOf("progres.mesrs.dz", "quittance.mesrs.dz")

    private fun encodeSegment(segment: String): String =
        URLEncoder.encode(segment, Charsets.UTF_8.name()).replace("+", "%20")

    /**
     * Exact headers from lib/core/network/api_client.dart:
     * - Content-Type: application/json
     * - authorization: <raw token> (no Bearer prefix)
     */
    fun buildHeaders(token: String? = null): Map<String, String> {
        val headers = mutableMapOf("Content-Type" to "application/json")
        if (!token.isNullOrBlank()) {
            headers["authorization"] = token
        }
        return headers
    }

    // POST /authentication/v1/
    fun login(): String = "/authentication/v1/"

    // GET /infos/bac/$uuid/individu
    fun studentBasicInfo(uuid: String): String = "/infos/bac/${encodeSegment(uuid)}/individu"

    // GET /infos/bac/$uuid/dias
    fun studentEnrollments(uuid: String): String = "/infos/bac/${encodeSegment(uuid)}/dias"

    // GET /infos/AnneeAcademiqueEncours
    fun currentAcademicYear(): String = "/infos/AnneeAcademiqueEncours"

    // GET /infos/bac/$uuid/anneeAcademique/$academicYearId/dia
    fun studentDetailedInfo(uuid: String, academicYearId: Int): String =
        "/infos/bac/${encodeSegment(uuid)}/anneeAcademique/$academicYearId/dia"

    // GET /infos/image/$uuid
    fun studentProfileImage(uuid: String): String = "/infos/image/${encodeSegment(uuid)}"

    // GET /infos/logoEtablissement/$etablissementId
    fun institutionLogo(etablissementId: Int): String =
        "/infos/logoEtablissement/$etablissementId"

    // GET /infos/niveau/$niveauId/periodes
    fun academicPeriods(niveauId: Int): String = "/infos/niveau/$niveauId/periodes"

    // GET /infos/planningSession/dia/$cardId/noteExamens
    fun examResults(cardId: Int): String = "/infos/planningSession/dia/$cardId/noteExamens"

    // GET /infos/controleContinue/dia/$cardId/notesCC
    fun continuousAssessments(cardId: Int): String =
        "/infos/controleContinue/dia/$cardId/notesCC"

    // GET /infos/bac/$uuid/dias/$enrollmentId/periode/bilans
    fun academicTranscripts(uuid: String, enrollmentId: Int): String =
        "/infos/bac/${encodeSegment(uuid)}/dias/$enrollmentId/periode/bilans"

    // GET /infos/bac/$uuid/dia/$enrollmentId/annuel/bilan
    fun annualTranscriptSummary(uuid: String, enrollmentId: Int): String =
        "/infos/bac/${encodeSegment(uuid)}/dia/$enrollmentId/annuel/bilan"

    // GET /infos/offreFormation/$ouvertureOffreFormationId/niveau/$niveauId/Coefficients
    fun courseCoefficients(ouvertureOffreFormationId: Int, niveauId: Int): String =
        "/infos/offreFormation/$ouvertureOffreFormationId/niveau/$niveauId/Coefficients"

    // GET /infos/dia/$cardId/groups
    fun studentGroups(cardId: Int): String = "/infos/dia/$cardId/groups"

    // GET /infos/seanceEmploi/inscription/$enrollmentId
    fun weeklyTimetable(enrollmentId: Int): String =
        "/infos/seanceEmploi/inscription/$enrollmentId"

    // GET /infos/dettes/$uuid
    fun studentDebts(uuid: String): String = "/infos/dettes/${encodeSegment(uuid)}"

    // GET https://quittance.mesrs.dz/api/$uuid/qitus
    fun studentDischarge(uuid: String): String = "/${encodeSegment(uuid)}/qitus"

    /**
     * UNVERIFIED IN ATTACHED SOURCE CODE:
     * Official PDF transcript download endpoint is not present in github.com/AliAkrem/progres.
     */
    val transcriptPdfDownload: String? = null

    @Throws(NotConfiguredError::class)
    fun requireTranscriptPdfEndpoint(): String {
        throw NotConfiguredError(
            featureName = "transcriptPdfDownload",
            message = "Official PDF transcript download endpoint is not present in the attached PROGRES source code; only JSON transcript bilans (/infos/bac/{uuid}/dias/{enrollmentId}/periode/bilans) are verified."
        )
    }

    /**
     * UNVERIFIED IN ATTACHED SOURCE CODE:
     * Dedicated exam room/date schedule endpoint is not present in github.com/AliAkrem/progres.
     */
    val examScheduleTimetable: String? = null

    @Throws(NotConfiguredError::class)
    fun requireExamScheduleTimetableEndpoint(): String {
        throw NotConfiguredError(
            featureName = "examScheduleTimetable",
            message = "Dedicated exam date/room schedule endpoint is not present in the attached PROGRES source code; only weekly class schedule (/infos/seanceEmploi/inscription/{enrollmentId}) and exam results (/infos/planningSession/dia/{cardId}/noteExamens) are verified."
        )
    }
}
