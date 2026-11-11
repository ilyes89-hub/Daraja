package com.example

import com.example.api.EstimatedAverageCalculator
import com.example.api.NotConfiguredError
import com.example.api.ProgresEndpoints
import com.example.api.ProgresSchemaValidator
import com.example.api.SchemaValidationException
import com.example.network.NetworkFailureCategory
import com.example.network.NetworkTechnicalDetails
import com.example.network.ProgresApiClient
import com.example.network.ProgresResult
import com.example.notifications.GradeChangeKind
import com.example.notifications.GradeDiffEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleUnitTest {

    @Test
    fun `parser preserves verbatim numbers and keeps unpublished grades null instead of zero`() {
        val rawExamsJson = """
            [
              {
                "autorisationDemandeRecours": true,
                "dateDebutDepotRecours": "2026-01-20",
                "dateLimiteDepotRecours": "2026-01-23",
                "id": 101,
                "idPeriode": 1,
                "id_dia": 555,
                "mcLibelleAr": "الخوارزميات وهياكل البيانات",
                "mcLibelleFr": "Algorithmique et Structures de Données",
                "noteExamen": 15.75,
                "planningSessionId": 10,
                "planningSessionIntitule": "Session Normale S1",
                "rattachementMcCoefficient": 3,
                "rattachementMcId": 9001,
                "recoursAccorde": null,
                "recoursDemande": false
              },
              {
                "autorisationDemandeRecours": false,
                "dateDebutDepotRecours": null,
                "dateLimiteDepotRecours": null,
                "id": 102,
                "idPeriode": 1,
                "id_dia": 555,
                "mcLibelleAr": "أمن الأنظمة",
                "mcLibelleFr": "Sécurité des Systèmes",
                "noteExamen": null,
                "planningSessionId": 10,
                "planningSessionIntitule": "Session Normale S1",
                "rattachementMcCoefficient": 2,
                "rattachementMcId": 9002,
                "recoursAccorde": null,
                "recoursDemande": null
              }
            ]
        """.trimIndent()

        val parsed = ProgresSchemaValidator.parseExamResults(rawExamsJson)
        assertEquals(2, parsed.size)

        // First exam has exact verbatim string "15.75" and coefficient "3"
        assertEquals("15.75", parsed[0].noteExamen?.rawText)
        assertEquals(15.75, parsed[0].noteExamen?.numericValue ?: -1.0, 0.0001)
        assertEquals("3", parsed[0].rattachementMcCoefficient?.rawText)

        // Second exam is unpublished -> MUST be null, NEVER 0
        assertNull(parsed[1].noteExamen)
    }

    @Test
    fun `missing single optional fields render dash or null for that field only without failing record`() {
        val partialStudentJson = """
            {
              "dateNaissance": "2003-05-14",
              "id": 99,
              "lieuNaissance": null,
              "lieuNaissanceArabe": null,
              "nomArabe": "بن علي",
              "nomLatin": "BENALI",
              "nss": null,
              "prenomArabe": "أمين",
              "prenomLatin": "AMINE"
            }
        """.trimIndent()
        val info = ProgresSchemaValidator.parseStudentBasicInfo(partialStudentJson)
        assertEquals("—", info.lieuNaissance)
        assertEquals("—", info.lieuNaissanceArabe)
        assertEquals("—", info.nss)
        assertEquals("BENALI", info.nomLatin)
    }

    @Test
    fun `parser rejects malformed or mismatched server schema with SchemaValidationException`() {
        // Missing required field 'mcLibelleFr' and wrong type for 'id'
        val invalidJson = """
            [
              {
                "id": "not-an-int",
                "noteExamen": 14.0
              }
            ]
        """.trimIndent()

        try {
            ProgresSchemaValidator.parseExamResults(invalidJson)
            fail("Expected SchemaValidationException to be thrown")
        } catch (e: SchemaValidationException) {
            assertEquals("ExamResult", e.schemaName)
        }
    }

    @Test
    fun `parser sanitizes HTML and script tags from server text fields`() {
        val rawCcJson = """
            [
              {
                "absent": false,
                "apCode": "TP",
                "autorisationDemandeRecours": false,
                "id": 201,
                "id_dia": 555,
                "llPeriode": "Semestre 1",
                "llPeriodeAr": "السداسي الأول",
                "note": 16.5,
                "observation": "<script>alert(1)</script>Bon travail",
                "rattachementMcMcLibelleAr": "شبكات",
                "rattachementMcMcLibelleFr": "<b>Réseaux</b>",
                "recoursAccorde": null,
                "recoursDemande": null
              }
            ]
        """.trimIndent()

        val parsed = ProgresSchemaValidator.parseContinuousAssessments(rawCcJson)
        assertEquals(1, parsed.size)
        assertEquals("alert(1)Bon travail", parsed[0].observation)
        assertEquals("Réseaux", parsed[0].rattachementMcMcLibelleFr)
    }

    @Test
    fun `unverified endpoints throw typed NotConfiguredError`() {
        assertNull(ProgresEndpoints.transcriptPdfDownload)
        assertNull(ProgresEndpoints.examScheduleTimetable)

        try {
            ProgresEndpoints.requireTranscriptPdfEndpoint()
            fail("Expected NotConfiguredError for transcriptPdfDownload")
        } catch (e: NotConfiguredError) {
            assertEquals("transcriptPdfDownload", e.featureName)
        }

        try {
            ProgresEndpoints.requireExamScheduleTimetableEndpoint()
            fail("Expected NotConfiguredError for examScheduleTimetable")
        } catch (e: NotConfiguredError) {
            assertEquals("examScheduleTimetable", e.featureName)
        }
    }

    @Test
    fun `notification diff logic notifies only when a published grade differs from verified cache`() {
        val initialCacheJson = """
            [
              {
                "autorisationDemandeRecours": false,
                "id": 1,
                "idPeriode": 1,
                "id_dia": 10,
                "mcLibelleAr": "رياضيات",
                "mcLibelleFr": "Mathématiques",
                "noteExamen": 12.5,
                "planningSessionId": 1,
                "planningSessionIntitule": "S1",
                "rattachementMcCoefficient": 3,
                "rattachementMcId": 100
              },
              {
                "autorisationDemandeRecours": false,
                "id": 2,
                "idPeriode": 1,
                "id_dia": 10,
                "mcLibelleAr": "فيزياء",
                "mcLibelleFr": "Physique",
                "noteExamen": null,
                "planningSessionId": 1,
                "planningSessionIntitule": "S1",
                "rattachementMcCoefficient": 2,
                "rattachementMcId": 101
              }
            ]
        """.trimIndent()

        val initialExams = ProgresSchemaValidator.parseExamResults(initialCacheJson)

        // Identical response -> 0 notifications
        val noDiffs = GradeDiffEngine.diffExamResults(initialExams, initialExams)
        assertTrue(noDiffs.isEmpty())

        // Updated response: Math updated after appeal (12.5 -> 14.0) and Physics newly published (null -> 16.25)
        val updatedJson = """
            [
              {
                "autorisationDemandeRecours": false,
                "id": 1,
                "idPeriode": 1,
                "id_dia": 10,
                "mcLibelleAr": "رياضيات",
                "mcLibelleFr": "Mathématiques",
                "noteExamen": 14,
                "planningSessionId": 1,
                "planningSessionIntitule": "S1",
                "rattachementMcCoefficient": 3,
                "rattachementMcId": 100
              },
              {
                "autorisationDemandeRecours": false,
                "id": 2,
                "idPeriode": 1,
                "id_dia": 10,
                "mcLibelleAr": "فيزياء",
                "mcLibelleFr": "Physique",
                "noteExamen": 16.25,
                "planningSessionId": 1,
                "planningSessionIntitule": "S1",
                "rattachementMcCoefficient": 2,
                "rattachementMcId": 101
              }
            ]
        """.trimIndent()

        val latestExams = ProgresSchemaValidator.parseExamResults(updatedJson)
        val diffs = GradeDiffEngine.diffExamResults(initialExams, latestExams)
        assertEquals(2, diffs.size)

        assertEquals(GradeChangeKind.EXAM_UPDATED, diffs[0].kind)
        assertEquals("12.5", diffs[0].previousRawValue)
        assertEquals("14", diffs[0].newRawValue)

        assertEquals(GradeChangeKind.EXAM_NEWLY_PUBLISHED, diffs[1].kind)
        assertNull(diffs[1].previousRawValue)
        assertEquals("16.25", diffs[1].newRawValue)
    }

    @Test
    fun `background check schedule respects 30 to 60 min jitter and exponential backoff`() {
        repeat(20) {
            val normalDelay = GradeDiffEngine.computeNextCheckDelayMs(consecutiveServerErrors = 0)
            assertTrue(normalDelay >= 30L * 60L * 1000L)
            assertTrue(normalDelay <= 60L * 60L * 1000L)
        }

        val errorDelay1 = GradeDiffEngine.computeNextCheckDelayMs(consecutiveServerErrors = 1)
        val errorDelay3 = GradeDiffEngine.computeNextCheckDelayMs(consecutiveServerErrors = 3)
        assertTrue(errorDelay1 >= 60L * 60L * 1000L)
        assertTrue(errorDelay3 > errorDelay1)
    }

    @Test
    fun `estimated average calculator uses only official weights and excludes unpublished modules`() {
        val exams = ProgresSchemaValidator.parseExamResults(
            """
            [
              {
                "autorisationDemandeRecours": false,
                "id": 1,
                "idPeriode": 1,
                "id_dia": 10,
                "mcLibelleAr": "مقياس 1",
                "mcLibelleFr": "Module 1",
                "noteExamen": 15.0,
                "planningSessionId": 1,
                "planningSessionIntitule": "S1",
                "rattachementMcCoefficient": 3,
                "rattachementMcId": 100
              },
              {
                "autorisationDemandeRecours": false,
                "id": 2,
                "idPeriode": 1,
                "id_dia": 10,
                "mcLibelleAr": "مقياس 2",
                "mcLibelleFr": "Module 2",
                "noteExamen": null,
                "planningSessionId": 1,
                "planningSessionIntitule": "S1",
                "rattachementMcCoefficient": 2,
                "rattachementMcId": 101
              }
            ]
            """.trimIndent()
        )
        val ccs = ProgresSchemaValidator.parseContinuousAssessments(
            """
            [
              {
                "absent": false,
                "apCode": "TD",
                "autorisationDemandeRecours": false,
                "id": 10,
                "id_dia": 10,
                "llPeriode": "S1",
                "llPeriodeAr": "س1",
                "note": 12.0,
                "observation": null,
                "rattachementMcMcLibelleAr": "مقياس 1",
                "rattachementMcMcLibelleFr": "Module 1"
              }
            ]
            """.trimIndent()
        )
        val coeffs = ProgresSchemaValidator.parseCourseCoefficients(
            """
            [
              {
                "coefficientControleContinu": 0.4,
                "coefficientControleIntermediaire": 0.0,
                "coefficientExamen": 0.6,
                "mcLibelleAr": "مقياس 1",
                "mcLibelleFr": "Module 1",
                "periodeLibelleAr": "س1",
                "periodeLibelleFr": "S1"
              },
              {
                "coefficientControleContinu": 0.4,
                "coefficientControleIntermediaire": 0.0,
                "coefficientExamen": 0.6,
                "mcLibelleAr": "مقياس 2",
                "mcLibelleFr": "Module 2",
                "periodeLibelleAr": "س1",
                "periodeLibelleFr": "S1"
              }
            ]
            """.trimIndent()
        )

        val estimate = EstimatedAverageCalculator.computeEstimate(exams, ccs, coeffs)
        // Module 1: 15.0 * 0.6 + 12.0 * 0.4 = 9.0 + 4.8 = 13.8
        // Module 2 has null exam mark -> excluded (never treated as 0!)
        assertEquals(1, estimate.completeModulesCount)
        assertEquals(2, estimate.totalModulesCount)
        assertEquals(13.8, estimate.estimatedAverage ?: -1.0, 0.001)
    }

    @Test
    fun `network failure classification and technical details redact personal data and expose only host and endpoint path`() {
        val rawPath = "/api/infos/bac/550e8400-e29b-41d4-a716-446655440000/dias/1234567/periode/bilans"
        val sanitizedPath = ProgresApiClient.sanitizeEndpointPath(rawPath)
        assertEquals("/api/infos/bac/{uuid}/dias/{id}/periode/bilans", sanitizedPath)
        assertFalse(sanitizedPath.contains("550e8400"))
        assertFalse(sanitizedPath.contains("1234567"))

        val corsFailure = ProgresResult.Failure.CorsOrPreviewBlocked(
            NetworkTechnicalDetails(
                category = NetworkFailureCategory.CORS_OR_PREVIEW_BLOCKED,
                host = "progres.mesrs.dz",
                endpointPath = "/api/authentication/v1/",
                httpMethod = "POST",
                attemptCount = 2,
                diagnosticSummary = "ConnectException: blocked by preview environment"
            )
        )
        assertTrue(
            corsFailure.toUserFacingMessage().contains(
                "This preview cannot reach the server; it will work in the installed Android app"
            )
        )
        val report = corsFailure.technicalDetails.formatMultiLineReport()
        assertTrue(report.contains("Host: progres.mesrs.dz"))
        assertTrue(report.contains("Endpoint: POST /api/authentication/v1/"))
        assertTrue(report.contains("25s timeout • 2 attempt(s)"))

        val http401 = ProgresResult.Failure.WrongCredentials(
            statusCode = 401,
            statusText = ProgresApiClient.resolveHttpStatusText(401, null),
            technicalDetails = NetworkTechnicalDetails(
                category = NetworkFailureCategory.HTTP_STATUS_CODE,
                host = "progres.mesrs.dz",
                endpointPath = "/api/authentication/v1/",
                httpMethod = "POST",
                httpStatusCode = 401,
                httpStatusText = "Unauthorized",
                attemptCount = 1,
                diagnosticSummary = "HTTP 401 Unauthorized"
            )
        )
        assertTrue(http401.toUserFacingMessage().contains("HTTP 401 Unauthorized"))
    }
}
