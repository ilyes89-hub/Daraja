package com.example.api

import java.net.URLEncoder

/**
 * Typed error thrown when an endpoint or server feature is not configured.
 */
class NotConfiguredError(
    val featureName: String,
    override val message: String = "Endpoint for '$featureName' is not configured."
) : Exception(message)

/**
 * Official PROGRES / WebEtu (MESRS), ONOU, and MyBus endpoints.
 */
object ProgresEndpoints {
    const val PROGRES_BASE_URL = "https://progres.mesrs.dz/api"
    const val WEBETU_API_BASE_URL = "https://api-webetu.mesrs.dz/api"
    const val QUITTANCE_BASE_URL = "https://quittance.mesrs.dz/api"
    const val DEFAULT_ONOU_BASE_URL = "https://gs-api.onou.dz/api"
    const val DEFAULT_BUS_BASE_URL = "https://mybus.mesrs.dz/api"

    const val WEBETU_CONFIGURATION_URL = "$WEBETU_API_BASE_URL/infos/configuration"

    const val CHECK_INSCRIPTION_URL_PREFIX = "https://progres.mesrs.dz/checkInscription/"
    const val CHECK_HEBERGEMENT_URL_PREFIX = "https://progres.mesrs.dz/checkHebergement/"
    const val CHECK_TRANSPORT_URL_PREFIX = "https://progres.mesrs.dz/checkTransport/"

    val ALLOWED_HOSTS = setOf(
        "progres.mesrs.dz",
        "api-webetu.mesrs.dz",
        "quittance.mesrs.dz",
        "gs-api.onou.dz",
        "mybus.mesrs.dz"
    )

    fun isAllowedHost(host: String): Boolean {
        val normalized = host.lowercase()
        return normalized in ALLOWED_HOSTS ||
            normalized == "mesrs.dz" ||
            normalized == "onou.dz" ||
            normalized.endsWith(".mesrs.dz") ||
            normalized.endsWith(".onou.dz")
    }

    private fun encodeSegment(segment: String): String =
        URLEncoder.encode(segment, Charsets.UTF_8.name()).replace("+", "%20")

    private fun encodeQuery(value: String): String =
        URLEncoder.encode(value, Charsets.UTF_8.name()).replace("+", "%20")

    /**
     * Exact headers for PROGRES / WebEtu:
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

    /**
     * Headers for ONOU endpoints:
     * - Content-Type: application/json
     * - authorization: Bearer <token>
     */
    fun buildOnouHeaders(bearerToken: String? = null): Map<String, String> {
        val headers = mutableMapOf("Content-Type" to "application/json")
        if (!bearerToken.isNullOrBlank()) {
            headers["authorization"] = if (bearerToken.startsWith("Bearer ", ignoreCase = true)) {
                bearerToken
            } else {
                "Bearer $bearerToken"
            }
        }
        return headers
    }

    // --- Authentication & Configuration ---

    // POST /authentication/v1/
    fun login(): String = "/authentication/v1/"

    // GET https://api-webetu.mesrs.dz/api/infos/configuration
    fun appConfiguration(): String = "/infos/configuration"

    // --- Student Profile & Enrollments ---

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

    // --- Digital Card Support (Wilaya, Accommodation, Transport) ---

    // GET /infos/wilayaInscription/{diaId}
    fun wilayaInscription(diaId: Int): String = "/infos/wilayaInscription/$diaId"

    // GET /infos/bac/{uuid}/demandesHebregement
    fun accommodationRequests(uuid: String): String =
        "/infos/bac/${encodeSegment(uuid)}/demandesHebregement"

    // GET /infos/demandeTransport/{uuid}/{diaId}
    fun transportStatus(uuid: String, diaId: Int): String =
        "/infos/demandeTransport/${encodeSegment(uuid)}/$diaId"

    // --- Academics, Grades, Appeals & Schedules ---

    // GET /infos/niveau/$niveauId/periodes
    fun academicPeriods(niveauId: Int): String = "/infos/niveau/$niveauId/periodes"

    // GET /infos/planningSession/dia/$cardId/noteExamens
    fun examResults(cardId: Int): String = "/infos/planningSession/dia/$cardId/noteExamens"

    // GET /infos/controleContinue/dia/$cardId/notesCC
    fun continuousAssessments(cardId: Int): String =
        "/infos/controleContinue/dia/$cardId/notesCC"

    // POST /infos/{noteCC|noteExamens}/dia/{diaId}/{mcId}/recours/{motif}
    fun gradeAppeal(category: String, diaId: Int, mcId: Int, motif: String): String {
        val safeCategory = if (category == "noteCC") "noteCC" else "noteExamens"
        return "/infos/$safeCategory/dia/$diaId/$mcId/recours/${encodeSegment(motif)}"
    }

    // GET /infos/Examens/{ouvertureOffreFormationId}/niveau/{niveauId}/examens
    fun examSchedule(ouvertureOffreFormationId: Int, niveauId: Int): String =
        "/infos/Examens/$ouvertureOffreFormationId/niveau/$niveauId/examens"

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

    // GET /infos/bac/$uuid/dias/$diaId/absences
    fun studentAbsences(uuid: String, diaId: Int): String =
        "/infos/bac/${encodeSegment(uuid)}/dias/$diaId/absences"

    // GET /infos/dias/$diaId/exclusions
    fun studentExclusions(diaId: Int): String =
        "/infos/dias/$diaId/exclusions"

    // GET /infos/dettes/$uuid
    fun studentDebts(uuid: String): String = "/infos/dettes/${encodeSegment(uuid)}"

    // GET {webetuBase}/infos/bac/$uuid/quitus (primary)
    fun studentDischargeWebetu(uuid: String): String =
        "/infos/bac/${encodeSegment(uuid)}/quitus"

    // GET https://quittance.mesrs.dz/api/$uuid/qitus (fallback)
    fun studentDischarge(uuid: String): String = "/${encodeSegment(uuid)}/qitus"

    // --- ONOU Meals & Reservations ---

    fun ensureTrailingApi(rawUrl: String): String {
        val clean = rawUrl.trim().trimEnd('/')
        return if (clean.endsWith("/api", ignoreCase = true)) clean else "$clean/api"
    }

    private fun buildOnouQueryParams(
        uuid: String,
        token: String,
        wilaya: String?,
        residence: String?
    ): String = buildString {
        append("uuid=").append(encodeQuery(uuid))
        append("&token=").append(encodeQuery(token))
        if (!wilaya.isNullOrBlank()) {
            append("&wilaya=").append(encodeQuery(wilaya))
        }
        if (!residence.isNullOrBlank()) {
            append("&residence=").append(encodeQuery(residence))
        }
    }

    // POST {onouBase}/loginpwebetu
    fun onouLogin(): String = "/loginpwebetu"

    // GET {onouBase}/getdepotres?uuid=&token=[&wilaya=&residence=]
    fun onouDepots(uuid: String, token: String, wilaya: String?, residence: String?): String =
        "/getdepotres?${buildOnouQueryParams(uuid, token, wilaya, residence)}"

    // GET {onouBase}/meal-reservations/student?uuid=&token=[&wilaya=&residence=]
    fun onouReservations(uuid: String, token: String, wilaya: String?, residence: String?): String =
        "/meal-reservations/student?${buildOnouQueryParams(uuid, token, wilaya, residence)}"

    // POST {onouBase}/reservemeal
    fun onouReserveMeal(): String = "/reservemeal"

    // DELETE {onouBase}/reservemeal/{id}
    fun onouCancelMeal(reservationId: String): String =
        "/reservemeal/${encodeSegment(reservationId)}"

    // --- MyBus University Transport (unsigned) ---

    // GET {busBase}/searchlines/{query}
    fun busSearchLines(query: String): String = "/searchlines/${encodeSegment(query)}"

    // GET {busBase}/starts/{lineId}?page=1
    fun busStarts(lineId: String, page: Int = 1): String =
        "/starts/${encodeSegment(lineId)}?page=$page"

    // GET {busBase}/buses/{lineId} (optional live vehicle positions feed; empty if none active)
    fun busLivePositions(lineId: String): String =
        "/buses/${encodeSegment(lineId)}"

    // --- QR Code Verification URLs ---

    fun inscriptionQrUrl(uuid: String): String = "$CHECK_INSCRIPTION_URL_PREFIX${encodeSegment(uuid)}"
    fun hebergementQrUrl(uuid: String): String = "$CHECK_HEBERGEMENT_URL_PREFIX${encodeSegment(uuid)}"
    fun transportQrUrl(uuid: String): String = "$CHECK_TRANSPORT_URL_PREFIX${encodeSegment(uuid)}"

    // --- Still unverified ---

    val transcriptPdfDownload: String? = null

    @Throws(NotConfiguredError::class)
    fun requireTranscriptPdfEndpoint(): String {
        throw NotConfiguredError(
            featureName = "transcriptPdfDownload",
            message = "Official PDF transcript download endpoint is not configured; only JSON transcript bilans are available."
        )
    }
}
