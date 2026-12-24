package com.example

import com.example.api.EstimatedAverageCalculator
import com.example.api.MealReservation
import com.example.api.NotConfiguredError
import com.example.api.ProgresEndpoints
import com.example.api.ProgresSchemaValidator
import com.example.api.SchemaValidationException
import com.example.i18n.AlgeriaWilayas
import com.example.meals.DayMealPlan
import com.example.meals.MealAutoBookConfig
import com.example.meals.MealAutoBookExecutor
import com.example.meals.MealAutoBookLogEntry
import com.example.meals.MealAutoBookPlanner
import com.example.network.NetworkFailureCategory
import java.util.Calendar
import java.util.TimeZone
import com.example.network.NetworkTechnicalDetails
import com.example.network.ProgresApiClient
import com.example.network.ProgresResult
import com.example.network.RequestSigner
import com.example.network.WebetuCrypto
import com.example.notifications.GradeChangeKind
import com.example.notifications.GradeDiffEngine
import com.example.ui.components.QrCodeGenerator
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
    fun `unverified endpoints throw typed NotConfiguredError while exam schedule is configured`() {
        assertNull(ProgresEndpoints.transcriptPdfDownload)
        assertEquals(
            "/infos/Examens/123/niveau/45/examens",
            ProgresEndpoints.examSchedule(123, 45)
        )

        try {
            ProgresEndpoints.requireTranscriptPdfEndpoint()
            fail("Expected NotConfiguredError for transcriptPdfDownload")
        } catch (e: NotConfiguredError) {
            assertEquals("transcriptPdfDownload", e.featureName)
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

    @Test
    fun `allowed hosts accept mesrs and onou subdomains and reject untrusted domains`() {
        assertTrue(ProgresEndpoints.isAllowedHost("progres.mesrs.dz"))
        assertTrue(ProgresEndpoints.isAllowedHost("api-webetu.mesrs.dz"))
        assertTrue(ProgresEndpoints.isAllowedHost("quittance.mesrs.dz"))
        assertTrue(ProgresEndpoints.isAllowedHost("gs-api.onou.dz"))
        assertTrue(ProgresEndpoints.isAllowedHost("mybus.mesrs.dz"))
        assertTrue(ProgresEndpoints.isAllowedHost("sub.service.onou.dz"))
        assertFalse(ProgresEndpoints.isAllowedHost("evil.example.com"))
        assertFalse(ProgresEndpoints.isAllowedHost("mesrs.dz.attacker.com"))
    }

    @Test
    fun `hmac request signer produces deterministic lowercase 64-char sha256 hex signature`() {
        val headers = RequestSigner.generateHeaders(
            bodyString = """{"hello":"world"}""",
            timestampSeconds = "1700000000",
            nonce = "550e8400-e29b-41d4-a716-446655440000"
        )
        assertEquals("okhttp/4.12.0", headers.userAgent)
        assertEquals("1700000000", headers.timestamp)
        assertEquals(64, headers.signatureHex.length)
        assertTrue(headers.signatureHex.all { it in '0'..'9' || it in 'a'..'f' })

        val same = RequestSigner.computeHmacSha256Hex(
            timestamp = "1700000000",
            nonce = "550e8400-e29b-41d4-a716-446655440000",
            bodyString = """{"hello":"world"}"""
        )
        assertEquals(headers.signatureHex, same)
    }

    @Test
    fun `offline qr code generator builds valid square matrix with finder patterns`() {
        val url = "https://progres.mesrs.dz/checkInscription/550e8400-e29b-41d4-a716-446655440000"
        val matrix = QrCodeGenerator.encode(url)
        val n = matrix.size
        assertTrue(n >= 29)
        assertEquals(n, matrix[0].size)
        // Top-left finder pattern center (3,3) is dark, ring (1,1) is light, border (0,0) is dark
        assertTrue(matrix[0][0])
        assertFalse(matrix[1][1])
        assertTrue(matrix[3][3])
        // Top-right finder pattern border
        assertTrue(matrix[0][n - 1])
        assertTrue(matrix[3][n - 4])
        // Bottom-left finder pattern border
        assertTrue(matrix[n - 1][0])
        assertTrue(matrix[n - 4][3])
    }

    @Test
    fun `algerian wilayas map covers all 58 codes in arabic and french`() {
        assertEquals(58, AlgeriaWilayas.ALL.size)
        assertEquals("الجزائر", AlgeriaWilayas.resolveName("16", isArabic = true))
        assertEquals("Alger", AlgeriaWilayas.resolveName("16", isArabic = false))
        assertEquals("المنيعة", AlgeriaWilayas.resolveName("58", isArabic = true))
        assertEquals("Oran", AlgeriaWilayas.resolveName("31", isArabic = false))
    }

    @Test
    fun `new parsers handle config, exam schedule, onou meals, and mybus payloads`() {
        val config = ProgresSchemaValidator.parseAppConfiguration(
            """{"urlApiOnou":"https://gs-api.onou.dz/api","urlApiTrans":"https://mybus.mesrs.dz/api"}"""
        )
        assertEquals("https://gs-api.onou.dz/api", config.urlApiOnou)
        assertEquals("https://mybus.mesrs.dz/api", config.urlApiTrans)

        val exams = ProgresSchemaValidator.parseExamSchedule(
            """[{"id":7,"mcLibelleFr":"Analyse","mcLibelleAr":"تحليل","dateExamen":"2026-06-01","heureDebut":"08:30","refLieuDesignation":"Amphi A"}]"""
        )
        assertEquals(1, exams.size)
        assertEquals("Amphi A", exams[0].lieu)

        val depots = ProgresSchemaValidator.parseOnouDepots(
            """[{"idDepot":123,"nomDepot":"Resto Central"}]"""
        )
        assertEquals(1, depots.size)
        assertEquals(123, depots[0].idDepot)

        val reservations = ProgresSchemaValidator.parseMealReservations(
            """[{"id":"r1","date_reserve":"2026-06-02","menu_type":2,"idDepot":123,"depot_name":"Resto Central"}]"""
        )
        assertEquals(1, reservations.size)
        assertEquals(2, reservations[0].menuType)

        val busLines = ProgresSchemaValidator.parseBusLines(
            """[{"id":"line-1","name":"Bab Ezzouar - Alger","start":"USTHB","end":"Place du 1er Mai"}]"""
        )
        assertEquals(1, busLines.size)
        assertEquals("line-1", busLines[0].id)

        val starts = ProgresSchemaValidator.parseBusStarts("""["07:30","08:00","09:15"]""")
        assertEquals(3, starts.size)
        assertEquals("07:30", starts[0].time)
    }

    @Test
    fun `webetu crypto produces required headers and matches quitus and throttling constants`() {
        val headers = WebetuCrypto.generateHeaders(
            bodyJson = """{"username":"u","password":"p"}""",
            timestampSeconds = "1730000000",
            nonce = "11111111-2222-3333-4444-555555555555"
        )
        assertEquals("okhttp/4.12.0", headers.userAgent)
        assertEquals("application/json", headers.contentType)
        assertEquals("application/json, text/plain, */*", headers.accept)
        assertEquals(64, headers.signatureHex.length)
        assertEquals("/infos/bac/abc-123/quitus", ProgresEndpoints.studentDischargeWebetu("abc-123"))
        assertEquals(3, ProgresApiClient.MAX_CONCURRENT_REQUESTS)
        assertEquals(120L, ProgresApiClient.MIN_REQUEST_SPACING_MS)
        assertEquals(86_400_000L, ProgresApiClient.CONFIG_CACHE_TTL_MS)
    }

    @Test
    fun `progress plus contracts handle trailing api, nullable onou params, nested payloads, and bus starts`() {
        assertEquals("https://gs-api.onou.dz/api", ProgresEndpoints.ensureTrailingApi("https://gs-api.onou.dz"))
        assertEquals("https://mybus.mesrs.dz/api", ProgresEndpoints.ensureTrailingApi("https://mybus.mesrs.dz/"))
        assertEquals("https://gs-api.onou.dz/api", ProgresEndpoints.ensureTrailingApi("https://gs-api.onou.dz/api/"))

        val depotsNoOptional = ProgresEndpoints.onouDepots("uuid-1", "tok-1", wilaya = null, residence = "  ")
        assertTrue(depotsNoOptional.contains("uuid=uuid-1"))
        assertTrue(depotsNoOptional.contains("token=tok-1"))
        assertFalse(depotsNoOptional.contains("wilaya="))
        assertFalse(depotsNoOptional.contains("residence="))

        val reservationsWithOptional = ProgresEndpoints.onouReservations("uuid-1", "tok-1", wilaya = "16", residence = "99")
        assertTrue(reservationsWithOptional.contains("wilaya=16"))
        assertTrue(reservationsWithOptional.contains("residence=99"))

        assertEquals("16", ProgresSchemaValidator.parseWilayaInscription("16")?.wilayaCode)
        assertEquals("31", ProgresSchemaValidator.parseWilayaInscription("""{"wilayaId":31}""")?.wilayaCode)

        val accommodations = ProgresSchemaValidator.parseAccommodations(
            """[{"id":5,"idResidance":"77","idAnneeAcademique":2026,"idWilaya":16,"denominationFr":"Cite B"}]"""
        )
        assertEquals(1, accommodations.size)
        assertEquals("77", accommodations[0].idResidance)
        assertEquals(2026, accommodations[0].idAnneeAcademique)
        assertEquals("16", accommodations[0].wilayaId)

        val depots = ProgresSchemaValidator.parseOnouDepots(
            """{"data":{"depots":[{"depot_id":"42","nameAR":"المطعم المركزي","nameFR":"Resto Central"}]}}"""
        )
        assertEquals(1, depots.size)
        assertEquals("42", depots[0].idRaw)
        assertEquals(42, depots[0].idDepot)
        assertEquals("المطعم المركزي", depots[0].nameAr)
        assertEquals("Resto Central", depots[0].nameFr)

        val reservations = ProgresSchemaValidator.parseMealReservations(
            """
            {"reservations":[
              {"id":"m1","date":"2026-06-10T12:00:00Z","mealtype_ar":"فطور","depot_ar":"المطعم 1","depot_fr":"Resto 1","candelete":false},
              {"id":"m2","date_reserve":"2026-06-11","mealtype_fr":"déjeuner","restoId":42},
              {"id":"m3","date_reserve":"2026-06-12","mealLabel":"Dîner"}
            ]}
            """.trimIndent()
        )
        assertEquals(3, reservations.size)
        assertEquals(1, reservations[0].menuType)
        assertEquals("2026-06-10", reservations[0].dateReserve)
        assertEquals("المطعم 1", reservations[0].depotNameAr)
        assertEquals("Resto 1", reservations[0].depotNameFr)
        assertFalse(reservations[0].canDelete)
        assertEquals(2, reservations[1].menuType)
        assertEquals(42, reservations[1].idDepot)
        assertEquals(3, reservations[2].menuType)

        val busLines = ProgresSchemaValidator.parseBusLines(
            """{"data":[{"id":7,"name_ar":"الجزائر - باب الزوار","name_fr":"Alger - Bab Ezzouar","stops":["1er Mai","USTHB"]}]}"""
        )
        assertEquals(1, busLines.size)
        assertEquals("L7", busLines[0].code)
        assertEquals("الجزائر - باب الزوار", busLines[0].nameAr)
        assertEquals("Alger - Bab Ezzouar", busLines[0].nameFr)
        assertEquals(listOf("1er Mai", "USTHB"), busLines[0].stops)

        val busStarts = ProgresSchemaValidator.parseBusStarts(
            """{"data":[{"heure_depart":"09:15:00"},{"horaire":"07:30"},{"startTime":"09:15"},{"departure":"08:05"}]}"""
        )
        assertEquals(listOf("07:30", "08:05", "09:15"), busStarts.map { it.time })
    }

    @Test
    fun `onou login payload emits json null for missing residence and redacts error body snippets`() {
        val payloadJson = ProgresApiClient.buildOnouLoginPayload(
            uuid = "uuid-ext",
            wilaya = "25",
            residence = null,
            progresToken = "progres-secret-token"
        )
        assertTrue(payloadJson.contains(""""uuid":"uuid-ext""""))
        assertTrue(payloadJson.contains(""""wilaya":"25""""))
        assertTrue(payloadJson.contains(""""residence":null"""))
        assertTrue(payloadJson.contains(""""token":"progres-secret-token""""))

        val rawErr = """{"error":"Unauthorized","token":"superSecretValue","detail":"Bearer abc.def.ghi eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIxIn0.sig ${"x".repeat(140)}"}"""
        val snippet = ProgresApiClient.redactAndTruncateBodySnippet(rawErr, maxLen = 120)
        assertTrue(snippet.length <= 120)
        assertFalse(snippet.contains("superSecretValue"))
        assertFalse(snippet.contains("eyJhbGciOiJIUzI1NiJ9"))
        assertFalse(snippet.contains("abc.def.ghi"))
        assertTrue(snippet.contains("[REDACTED]"))
        assertEquals("<empty body>", ProgresApiClient.redactAndTruncateBodySnippet("   \n  "))

        val getHeaders = WebetuCrypto.generateHeaders(
            bodyJson = "",
            timestampSeconds = "1730000001",
            nonce = "22222222-3333-4444-5555-666666666666"
        )
        assertEquals("okhttp/4.12.0", getHeaders.userAgent)
        assertEquals(
            WebetuCrypto.computeHmacSha256Hex("1730000001", "22222222-3333-4444-5555-666666666666", ""),
            getHeaders.signatureHex
        )
    }

    @Test
    fun `weekly meal auto-book planner respects days of week, 24h lead time, deduplication, and grouping`() {
        val defaultCfg = MealAutoBookConfig()
        assertEquals(10, defaultCfg.hour)
        assertEquals(0, defaultCfg.minute)
        assertTrue(Calendar.SUNDAY in defaultCfg.enabledDaysOfWeek)
        assertTrue(Calendar.THURSDAY in defaultCfg.enabledDaysOfWeek)
        assertFalse(Calendar.FRIDAY in defaultCfg.enabledDaysOfWeek)
        assertFalse(Calendar.SATURDAY in defaultCfg.enabledDaysOfWeek)

        val roundTrip = MealAutoBookConfig.fromJson(defaultCfg.copy(enabled = true, defaultDepotId = 77, lastAutoBookDate = "2026-05-03").toJson())
        assertTrue(roundTrip.enabled)
        assertEquals(77, roundTrip.defaultDepotId)
        assertEquals("2026-05-03", roundTrip.lastAutoBookDate)

        // Anchor: Wednesday 2026-05-06 10:00 GMT+1
        // offset 1 = Thursday 2026-05-07 (Breakfast 07:00 is +21h -> SKIPPED <24h; Lunch 12:00 is +26h -> OK)
        // offset 2 = Friday 2026-05-08 (DISABLED -> SKIPPED)
        // offset 3 = Saturday 2026-05-09 (DISABLED -> SKIPPED)
        val cal = Calendar.getInstance(TimeZone.getTimeZone("GMT+1")).apply {
            set(2026, Calendar.MAY, 6, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val cfg = MealAutoBookConfig(
            enabled = true,
            defaultDepotId = 55,
            dayPlans = MealAutoBookConfig.WEEK_DAYS_ORDER.associateWith {
                DayMealPlan(menuTypes = setOf(1, 2, 3), depotId = 55)
            }
        )
        val existing = listOf(
            MealReservation(id = "r-existing", dateReserve = "2026-05-07", menuType = 3, idDepot = 55, depotName = "R1", status = null)
        )
        val plan = MealAutoBookPlanner.planUpcomingMeals(cfg, existing, cal.timeInMillis)
        assertEquals("2026-05-06", plan.todayIso)
        assertEquals(2, plan.skippedDisabledDays) // Fri + Sat
        assertEquals(1, plan.skippedLeadTimeCount) // Thu Breakfast 07:00 (+21h < 24h)
        assertEquals(1, plan.skippedExistingCount) // Thu Dinner already booked
        assertEquals(1, plan.totalPlannedMeals) // Thu Lunch only
        assertEquals(1, plan.batches.size)
        assertEquals(2, plan.batches[0].menuType)
        assertEquals(55, plan.batches[0].depotId)
        assertEquals(listOf("2026-05-07"), plan.batches[0].dates)
    }

    @Test
    fun `bus line parser extracts origin, destination, and stop coordinates`() {
        val json = """
            {"data":[{
              "id":"99",
              "code":"U1",
              "name_fr":"USTHB - Alger",
              "origin_lat":36.7123,
              "origin_lng":3.1804,
              "destination":{"name_fr":"1er Mai","lat":36.7621,"lng":3.0589},
              "stops":[{"name_fr":"Bab Ezzouar","lat":36.726,"lng":3.183}]
            }]}
        """.trimIndent()
        val lines = ProgresSchemaValidator.parseBusLines(json)
        assertEquals(1, lines.size)
        assertEquals(36.7123, lines[0].originLat!!, 0.0001)
        assertEquals(3.1804, lines[0].originLng!!, 0.0001)
        assertEquals(36.7621, lines[0].destLat!!, 0.0001)
        assertEquals(3.0589, lines[0].destLng!!, 0.0001)
        assertEquals(1, lines[0].stopCoords.size)
        assertEquals(36.726, lines[0].stopCoords[0].lat!!, 0.0001)
    }

    @Test
    fun `auto-book log round-trip, retry classification, and localized summaries work accurately`() {
        val baseCal = Calendar.getInstance(TimeZone.getTimeZone("GMT+1")).apply {
            set(2026, Calendar.MAY, 10, 10, 5, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val ts = baseCal.timeInMillis
        assertEquals("2026-05-10 10:05", MealAutoBookPlanner.formatTimestampAlgeria(ts))

        var cfg = MealAutoBookConfig(enabled = true, retryDateIso = "2026-05-10", retryCountToday = 2)
        assertEquals(2, cfg.retriesUsedForDate("2026-05-10"))
        assertEquals(0, cfg.retriesUsedForDate("2026-05-11"))
        for (i in 1..15) {
            cfg = cfg.withLogEntry(
                MealAutoBookLogEntry(
                    timestampMs = ts + i * 1000L,
                    trigger = MealAutoBookExecutor.TRIGGER_AUTO,
                    status = MealAutoBookExecutor.STATUS_BOOKED,
                    message = "run-$i"
                )
            )
        }
        val restored = MealAutoBookConfig.fromJson(cfg.toJson())
        assertEquals("2026-05-10", restored.retryDateIso)
        assertEquals(2, restored.retryCountToday)
        assertEquals(MealAutoBookConfig.MAX_LOG_ENTRIES, restored.runLog.size)
        assertEquals("run-15", restored.runLog.first().message)

        val dummyDetails = NetworkTechnicalDetails(
            category = NetworkFailureCategory.DNS_OR_NO_INTERNET,
            host = "gs-api.onou.dz",
            endpointPath = "/api/reservemeal",
            httpMethod = "POST",
            diagnosticSummary = "UnknownHostException"
        )
        assertTrue(MealAutoBookExecutor.isRetryableFailure(ProgresResult.Failure.DnsOrNoInternet(dummyDetails)))
        assertTrue(MealAutoBookExecutor.isRetryableFailure(ProgresResult.Failure.Timeout(dummyDetails)))
        assertTrue(MealAutoBookExecutor.isRetryableFailure(ProgresResult.Failure.HttpStatusError(503, "Service Unavailable", dummyDetails)))
        assertTrue(MealAutoBookExecutor.isRetryableFailure(ProgresResult.Failure.HttpStatusError(429, "Too Many Requests", dummyDetails)))
        assertFalse(MealAutoBookExecutor.isRetryableFailure(ProgresResult.Failure.HttpStatusError(401, "Unauthorized", dummyDetails)))
        assertFalse(MealAutoBookExecutor.isRetryableFailure(ProgresResult.Failure.HttpStatusError(400, "Bad Request", dummyDetails)))
        assertFalse(MealAutoBookExecutor.isRetryableFailure(ProgresResult.Failure.SessionExpired(401, "Unauthorized", dummyDetails)))

        assertTrue(MealAutoBookExecutor.formatBookedSummary("ar", 1, "2026-05-11", 0).contains("تم حجز وجبة واحدة بنجاح"))
        assertTrue(MealAutoBookExecutor.formatBookedSummary("ar", 2, "2026-05-11", 0).contains("تم حجز وجبتين بنجاح"))
        assertTrue(MealAutoBookExecutor.formatBookedSummary("ar", 3, "2026-05-11", 0).contains("تم حجز 3 وجبات بنجاح"))
        assertTrue(MealAutoBookExecutor.formatBookedSummary("ar", 11, "2026-05-11", 0).contains("تم حجز 11 وجبة بنجاح"))
        assertTrue(MealAutoBookExecutor.formatBookedSummary("en", 3, "2026-05-11", 0).contains("Booked 3 meal(s) successfully"))
    }
}
