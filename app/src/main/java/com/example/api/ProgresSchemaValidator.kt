package com.example.api

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.math.BigDecimal

/**
 * Runtime schema validator and parser for all PROGRES API responses.
 *
 * Rules Enforced:
 * 1. Strict runtime validation of JSON structure, record identity keys, and primitive field types.
 *    If a field has an invalid type (e.g. string where number/int expected) or a required identity/label
 *    key is missing on a core record, throws SchemaValidationException with the exact field name.
 * 2. When a single optional/display field (like `nss`, `lieuNaissanceArabe`, `photo`, `planningSessionIntitule`,
 *    or any grade/coefficient/credit) is null or missing on the real PROGRES server, returns "—" (for text)
 *    or `null` (for VerbatimNumber) for that field ONLY — never blanking the screen or defaulting a grade to 0.
 * 3. Sanitizes all server text (strips HTML tags and control characters).
 */
object ProgresSchemaValidator {

    const val MISSING_DASH = "—"
    private val HTML_TAG_REGEX = Regex("<[^>]*>")
    private val CONTROL_CHAR_REGEX = Regex("[\\u0000-\\u0008\\u000B\\u000C\\u000E-\\u001F\\u007F]")

    fun sanitizeServerText(input: String): String {
        return input
            .replace(HTML_TAG_REGEX, "")
            .replace(CONTROL_CHAR_REGEX, "")
            .trim()
    }

    private fun requireString(obj: JSONObject, key: String, schemaName: String): String {
        if (!obj.has(key) || obj.isNull(key)) {
            throw SchemaValidationException(schemaName, "Missing required string field '$key'")
        }
        val raw = obj.opt(key)
        if (raw !is String) {
            throw SchemaValidationException(schemaName, "Field '$key' must be a String, got ${raw?.javaClass?.simpleName}")
        }
        return sanitizeServerText(raw)
    }

    private fun stringOrDash(obj: JSONObject, key: String, schemaName: String): String {
        val v = optStringOrNull(obj, key, schemaName)
        return if (v.isNullOrBlank()) MISSING_DASH else v
    }

    private fun optStringOrNull(obj: JSONObject, key: String, schemaName: String): String? {
        if (!obj.has(key) || obj.isNull(key)) return null
        val raw = obj.opt(key)
        if (raw !is String) {
            throw SchemaValidationException(schemaName, "Field '$key' must be a String or null, got ${raw?.javaClass?.simpleName}")
        }
        return sanitizeServerText(raw)
    }

    private fun requireInt(obj: JSONObject, key: String, schemaName: String): Int {
        if (!obj.has(key) || obj.isNull(key)) {
            throw SchemaValidationException(schemaName, "Missing required integer field '$key'")
        }
        return parseCheckedInt(obj.opt(key), key, schemaName)
    }

    private fun optIntOrNull(obj: JSONObject, key: String, schemaName: String): Int? {
        if (!obj.has(key) || obj.isNull(key)) return null
        return parseCheckedInt(obj.opt(key), key, schemaName)
    }

    private fun parseCheckedInt(raw: Any?, key: String, schemaName: String): Int {
        return when (raw) {
            is Int -> raw
            is Long -> raw.toInt()
            is Number -> {
                val d = raw.toDouble()
                if (d % 1.0 != 0.0) {
                    throw SchemaValidationException(schemaName, "Field '$key' must be an integer, got $raw")
                }
                raw.toInt()
            }
            else -> throw SchemaValidationException(schemaName, "Field '$key' must be an integer, got ${raw?.javaClass?.simpleName}")
        }
    }

    private fun optBooleanOrNull(obj: JSONObject, key: String, schemaName: String): Boolean? {
        if (!obj.has(key) || obj.isNull(key)) return null
        val raw = obj.opt(key)
        if (raw !is Boolean) {
            throw SchemaValidationException(schemaName, "Field '$key' must be a Boolean or null, got ${raw?.javaClass?.simpleName}")
        }
        return raw
    }

    private fun extractVerbatimNumber(raw: Any, key: String, schemaName: String): VerbatimNumber {
        if (raw !is Number) {
            throw SchemaValidationException(schemaName, "Field '$key' must be a Number, got ${raw.javaClass.simpleName}")
        }
        val doubleVal = raw.toDouble()
        if (doubleVal.isNaN() || doubleVal.isInfinite()) {
            throw SchemaValidationException(schemaName, "Field '$key' is NaN or Infinite")
        }
        val verbatimText = when (raw) {
            is Int, is Long -> raw.toString()
            is BigDecimal -> raw.toPlainString()
            else -> {
                val str = raw.toString()
                if (str.endsWith(".0") && raw is Int) str.removeSuffix(".0") else str
            }
        }
        return VerbatimNumber(rawText = verbatimText, numericValue = doubleVal)
    }

    private fun optNumberOrNull(obj: JSONObject, key: String, schemaName: String): VerbatimNumber? {
        if (!obj.has(key) || obj.isNull(key)) return null
        return extractVerbatimNumber(obj.get(key), key, schemaName)
    }

    private fun parseJsonObject(rawJson: String, schemaName: String): JSONObject {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) {
            throw SchemaValidationException(schemaName, "Empty response body")
        }
        try {
            return JSONObject(trimmed)
        } catch (e: JSONException) {
            throw SchemaValidationException(schemaName, "Expected JSON object")
        }
    }

    private fun parseJsonArray(rawJson: String, schemaName: String): JSONArray {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty() || trimmed == "null") {
            return JSONArray()
        }
        try {
            return JSONArray(trimmed)
        } catch (e: JSONException) {
            throw SchemaValidationException(schemaName, "Expected JSON array")
        }
    }

    // 1. AuthResponse
    fun parseAuthResponse(rawJson: String): AuthResponse {
        val schema = "AuthResponse"
        val obj = parseJsonObject(rawJson, schema)
        val uuid = requireString(obj, "uuid", schema)
        val token = requireString(obj, "token", schema)
        if (uuid.isBlank() || token.isBlank()) {
            throw SchemaValidationException(schema, "Empty uuid or token in authentication response")
        }
        return AuthResponse(
            userName = optStringOrNull(obj, "userName", schema) ?: MISSING_DASH,
            uuid = uuid,
            userId = optIntOrNull(obj, "userId", schema),
            idIndividu = optIntOrNull(obj, "idIndividu", schema),
            etablissementId = optIntOrNull(obj, "etablissementId", schema),
            token = token,
            expirationDate = optStringOrNull(obj, "expirationDate", schema)
        )
    }

    // 2. StudentBasicInfo
    fun parseStudentBasicInfo(rawJson: String): StudentBasicInfo {
        val schema = "StudentBasicInfo"
        val obj = parseJsonObject(rawJson, schema)
        val id = optIntOrNull(obj, "id", schema) ?: 0
        if (!obj.has("nomLatin") && !obj.has("nomArabe") && !obj.has("id")) {
            throw SchemaValidationException(schema, "Missing identity fields on StudentBasicInfo")
        }
        return StudentBasicInfo(
            dateNaissance = stringOrDash(obj, "dateNaissance", schema),
            id = id,
            lieuNaissance = stringOrDash(obj, "lieuNaissance", schema),
            lieuNaissanceArabe = stringOrDash(obj, "lieuNaissanceArabe", schema),
            nomArabe = stringOrDash(obj, "nomArabe", schema),
            nomLatin = stringOrDash(obj, "nomLatin", schema),
            nss = stringOrDash(obj, "nss", schema),
            prenomArabe = stringOrDash(obj, "prenomArabe", schema),
            prenomLatin = stringOrDash(obj, "prenomLatin", schema)
        )
    }

    // 3. AcademicYear
    fun parseAcademicYear(rawJson: String): AcademicYear {
        val schema = "AcademicYear"
        val obj = parseJsonObject(rawJson, schema)
        return AcademicYear(
            id = requireInt(obj, "id", schema),
            code = stringOrDash(obj, "code", schema)
        )
    }

    // 4. StudentDetailedInfo
    fun parseStudentDetailedInfo(rawJson: String): StudentDetailedInfo {
        val schema = "StudentDetailedInfo"
        val obj = parseJsonObject(rawJson, schema)
        val id = optIntOrNull(obj, "id", schema) ?: 0
        return StudentDetailedInfo(
            anneeAcademiqueCode = stringOrDash(obj, "anneeAcademiqueCode", schema),
            anneeAcademiqueId = optIntOrNull(obj, "anneeAcademiqueId", schema) ?: 0,
            id = id,
            individuNomArabe = stringOrDash(obj, "individuNomArabe", schema),
            individuNomLatin = stringOrDash(obj, "individuNomLatin", schema),
            individuPrenomArabe = stringOrDash(obj, "individuPrenomArabe", schema),
            individuPrenomLatin = stringOrDash(obj, "individuPrenomLatin", schema),
            niveauId = optIntOrNull(obj, "niveauId", schema) ?: 0,
            niveauLibelleLongAr = stringOrDash(obj, "niveauLibelleLongAr", schema),
            niveauLibelleLongLt = stringOrDash(obj, "niveauLibelleLongLt", schema),
            numeroInscription = stringOrDash(obj, "numeroInscription", schema),
            ouvertureOffreFormationId = optIntOrNull(obj, "ouvertureOffreFormationId", schema) ?: 0,
            photo = optStringOrNull(obj, "photo", schema),
            refLibelleCycle = stringOrDash(obj, "refLibelleCycle", schema),
            refLibelleCycleAr = stringOrDash(obj, "refLibelleCycleAr", schema),
            situationId = optIntOrNull(obj, "situationId", schema) ?: 0,
            transportPaye = optBooleanOrNull(obj, "transportPaye", schema)
        )
    }

    // 5. AcademicPeriod List
    fun parseAcademicPeriods(rawJson: String): List<AcademicPeriod> {
        val schema = "AcademicPeriod"
        val arr = parseJsonArray(rawJson, schema)
        val result = mutableListOf<AcademicPeriod>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i)
                ?: throw SchemaValidationException(schema, "Item at index $i is not an object")
            result.add(
                AcademicPeriod(
                    code = stringOrDash(obj, "code", schema),
                    id = requireInt(obj, "id", schema),
                    libelleLongAr = stringOrDash(obj, "libelleLongAr", schema),
                    libelleLongArCycle = stringOrDash(obj, "libelleLongArCycle", schema),
                    libelleLongArNiveau = stringOrDash(obj, "libelleLongArNiveau", schema),
                    libelleLongFrCycle = stringOrDash(obj, "libelleLongFrCycle", schema),
                    libelleLongFrNiveau = stringOrDash(obj, "libelleLongFrNiveau", schema),
                    libelleLongLt = stringOrDash(obj, "libelleLongLt", schema),
                    rang = optIntOrNull(obj, "rang", schema) ?: (i + 1)
                )
            )
        }
        return result
    }

    // 6. Enrollment List
    fun parseEnrollments(rawJson: String): List<Enrollment> {
        val schema = "Enrollment"
        val arr = parseJsonArray(rawJson, schema)
        val result = mutableListOf<Enrollment>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i)
                ?: throw SchemaValidationException(schema, "Item at index $i is not an object")
            result.add(
                Enrollment(
                    anneeAcademiqueCode = stringOrDash(obj, "anneeAcademiqueCode", schema),
                    anneeAcademiqueId = requireInt(obj, "anneeAcademiqueId", schema),
                    id = requireInt(obj, "id", schema),
                    llEtablissementArabe = optStringOrNull(obj, "llEtablissementArabe", schema),
                    llEtablissementLatin = optStringOrNull(obj, "llEtablissementLatin", schema),
                    niveauId = optIntOrNull(obj, "niveauId", schema) ?: 0,
                    niveauLibelleLongAr = optStringOrNull(obj, "niveauLibelleLongAr", schema),
                    niveauLibelleLongLt = optStringOrNull(obj, "niveauLibelleLongLt", schema),
                    numeroInscription = optStringOrNull(obj, "numeroInscription", schema),
                    ofLlDomaine = optStringOrNull(obj, "ofLlDomaine", schema),
                    ofLlDomaineArabe = optStringOrNull(obj, "ofLlDomaineArabe", schema),
                    ofLlFiliere = optStringOrNull(obj, "ofLlFiliere", schema),
                    ofLlFiliereArabe = optStringOrNull(obj, "ofLlFiliereArabe", schema),
                    ofLlSpecialite = optStringOrNull(obj, "ofLlSpecialite", schema),
                    ofLlSpecialiteArabe = optStringOrNull(obj, "ofLlSpecialiteArabe", schema),
                    ouvertureOffreFormationId = optIntOrNull(obj, "ouvertureOffreFormationId", schema) ?: 0,
                    refLibelleCycle = optStringOrNull(obj, "refLibelleCycle", schema),
                    refLibelleCycleAr = optStringOrNull(obj, "refLibelleCycleAr", schema),
                    situationId = optIntOrNull(obj, "situationId", schema) ?: 0
                )
            )
        }
        return result
    }

    // 7. ExamResult List
    fun parseExamResults(rawJson: String): List<ExamResult> {
        val schema = "ExamResult"
        val arr = parseJsonArray(rawJson, schema)
        val result = mutableListOf<ExamResult>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i)
                ?: throw SchemaValidationException(schema, "Item at index $i is not an object")
            val id = requireInt(obj, "id", schema)
            val labelFr = optStringOrNull(obj, "mcLibelleFr", schema)
            val labelAr = optStringOrNull(obj, "mcLibelleAr", schema)
            if (labelFr == null && labelAr == null) {
                throw SchemaValidationException(schema, "Missing subject label ('mcLibelleFr' / 'mcLibelleAr') on item $id")
            }
            result.add(
                ExamResult(
                    autorisationDemandeRecours = optBooleanOrNull(obj, "autorisationDemandeRecours", schema) ?: false,
                    dateDebutDepotRecours = optStringOrNull(obj, "dateDebutDepotRecours", schema),
                    dateLimiteDepotRecours = optStringOrNull(obj, "dateLimiteDepotRecours", schema),
                    id = id,
                    idPeriode = optIntOrNull(obj, "idPeriode", schema) ?: 0,
                    idDia = optIntOrNull(obj, "id_dia", schema) ?: 0,
                    mcLibelleAr = labelAr ?: labelFr ?: MISSING_DASH,
                    mcLibelleFr = labelFr ?: labelAr ?: MISSING_DASH,
                    noteExamen = optNumberOrNull(obj, "noteExamen", schema),
                    planningSessionId = optIntOrNull(obj, "planningSessionId", schema) ?: 0,
                    planningSessionIntitule = stringOrDash(obj, "planningSessionIntitule", schema),
                    rattachementMcCoefficient = optNumberOrNull(obj, "rattachementMcCoefficient", schema),
                    rattachementMcId = optIntOrNull(obj, "rattachementMcId", schema) ?: 0,
                    recoursAccorde = optBooleanOrNull(obj, "recoursAccorde", schema),
                    recoursDemande = optBooleanOrNull(obj, "recoursDemande", schema)
                )
            )
        }
        return result
    }

    // 8. ContinuousAssessment List
    fun parseContinuousAssessments(rawJson: String): List<ContinuousAssessment> {
        val schema = "ContinuousAssessment"
        val arr = parseJsonArray(rawJson, schema)
        val result = mutableListOf<ContinuousAssessment>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i)
                ?: throw SchemaValidationException(schema, "Item at index $i is not an object")
            val id = requireInt(obj, "id", schema)
            val labelFr = optStringOrNull(obj, "rattachementMcMcLibelleFr", schema)
            val labelAr = optStringOrNull(obj, "rattachementMcMcLibelleAr", schema)
            if (labelFr == null && labelAr == null) {
                throw SchemaValidationException(schema, "Missing subject label on ContinuousAssessment $id")
            }
            result.add(
                ContinuousAssessment(
                    absent = optBooleanOrNull(obj, "absent", schema),
                    apCode = stringOrDash(obj, "apCode", schema),
                    autorisationDemandeRecours = optBooleanOrNull(obj, "autorisationDemandeRecours", schema) ?: false,
                    id = id,
                    idDia = optIntOrNull(obj, "id_dia", schema) ?: 0,
                    llPeriode = stringOrDash(obj, "llPeriode", schema),
                    llPeriodeAr = stringOrDash(obj, "llPeriodeAr", schema),
                    note = optNumberOrNull(obj, "note", schema),
                    observation = optStringOrNull(obj, "observation", schema),
                    rattachementMcMcLibelleAr = labelAr ?: labelFr ?: MISSING_DASH,
                    rattachementMcMcLibelleFr = labelFr ?: labelAr ?: MISSING_DASH,
                    recoursAccorde = optBooleanOrNull(obj, "recoursAccorde", schema),
                    recoursDemande = optBooleanOrNull(obj, "recoursDemande", schema)
                )
            )
        }
        return result
    }

    // 9. AcademicTranscript List
    fun parseAcademicTranscripts(rawJson: String): List<AcademicTranscript> {
        val schema = "AcademicTranscript"
        val arr = parseJsonArray(rawJson, schema)
        val result = mutableListOf<AcademicTranscript>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i)
                ?: throw SchemaValidationException(schema, "Item at index $i is not an object")
            val uesArr = obj.optJSONArray("bilanUes") ?: JSONArray()
            val units = mutableListOf<TranscriptUnit>()
            for (j in 0 until uesArr.length()) {
                val ueObj = uesArr.optJSONObject(j)
                    ?: throw SchemaValidationException("TranscriptUnit", "UE at index $j is not an object")
                val mcsArr = ueObj.optJSONArray("bilanMcs") ?: JSONArray()
                val modules = mutableListOf<TranscriptModuleComponent>()
                for (k in 0 until mcsArr.length()) {
                    val mcObj = mcsArr.optJSONObject(k)
                        ?: throw SchemaValidationException("TranscriptModuleComponent", "MC at index $k is not an object")
                    modules.add(
                        TranscriptModuleComponent(
                            coefficient = optNumberOrNull(mcObj, "coefficient", "TranscriptModuleComponent"),
                            creditObtenu = optNumberOrNull(mcObj, "creditObtenu", "TranscriptModuleComponent"),
                            idBilanUe = optIntOrNull(mcObj, "id_bilan_ue", "TranscriptModuleComponent") ?: 0,
                            mcLibelleAr = stringOrDash(mcObj, "mcLibelleAr", "TranscriptModuleComponent"),
                            mcLibelleFr = stringOrDash(mcObj, "mcLibelleFr", "TranscriptModuleComponent"),
                            moyenneGenerale = optNumberOrNull(mcObj, "moyenneGenerale", "TranscriptModuleComponent")
                        )
                    )
                }
                units.add(
                    TranscriptUnit(
                        moyenne = optNumberOrNull(ueObj, "moyenne", "TranscriptUnit"),
                        credit = optNumberOrNull(ueObj, "credit", "TranscriptUnit"),
                        creditAcquis = optNumberOrNull(ueObj, "creditAcquis", "TranscriptUnit"),
                        idBilanSession = optIntOrNull(ueObj, "id_bilan_session", "TranscriptUnit") ?: 0,
                        ueLibelleAr = stringOrDash(ueObj, "ueLibelleAr", "TranscriptUnit"),
                        ueLibelleFr = stringOrDash(ueObj, "ueLibelleFr", "TranscriptUnit"),
                        ueNatureLcAr = stringOrDash(ueObj, "ueNatureLcAr", "TranscriptUnit"),
                        ueNatureLcFr = stringOrDash(ueObj, "ueNatureLcFr", "TranscriptUnit"),
                        bilanMcs = modules
                    )
                )
            }
            result.add(
                AcademicTranscript(
                    moyenne = optNumberOrNull(obj, "moyenne", schema),
                    moyenneSemestre = optNumberOrNull(obj, "moyenneSemestre", schema),
                    moyenneSn = optNumberOrNull(obj, "moyenneSn", schema),
                    creditAcquis = optNumberOrNull(obj, "creditAcquis", schema),
                    id = optIntOrNull(obj, "id", schema) ?: i,
                    niveauLibelleLongAr = stringOrDash(obj, "niveauLibelleLongAr", schema),
                    niveauLibelleLongLt = stringOrDash(obj, "niveauLibelleLongLt", schema),
                    periodeLibelleAr = stringOrDash(obj, "periodeLibelleAr", schema),
                    periodeLibelleFr = stringOrDash(obj, "periodeLibelleFr", schema),
                    bilanUes = units
                )
            )
        }
        return result
    }

    // 10. AnnualTranscriptSummary
    fun parseAnnualTranscriptSummaries(rawJson: String): List<AnnualTranscriptSummary> {
        val schema = "AnnualTranscriptSummary"
        val arr = parseJsonArray(rawJson, schema)
        val result = mutableListOf<AnnualTranscriptSummary>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i)
                ?: throw SchemaValidationException(schema, "Item at index $i is not an object")
            result.add(
                AnnualTranscriptSummary(
                    creditAcquis = optNumberOrNull(obj, "creditAcquis", schema),
                    moyenne = optNumberOrNull(obj, "moyenne", schema),
                    typeDecisionLibelleAr = optStringOrNull(obj, "typeDecisionLibelleAr", schema),
                    typeDecisionLibelleFr = optStringOrNull(obj, "typeDecisionLibelleFr", schema)
                )
            )
        }
        return result
    }

    // 11. CourseCoefficient List
    fun parseCourseCoefficients(rawJson: String): List<CourseCoefficient> {
        val schema = "CourseCoefficient"
        val arr = parseJsonArray(rawJson, schema)
        val result = mutableListOf<CourseCoefficient>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i)
                ?: throw SchemaValidationException(schema, "Item at index $i is not an object")
            result.add(
                CourseCoefficient(
                    coefficientControleContinu = optNumberOrNull(obj, "coefficientControleContinu", schema),
                    coefficientControleIntermediaire = optNumberOrNull(obj, "coefficientControleIntermediaire", schema),
                    coefficientExamen = optNumberOrNull(obj, "coefficientExamen", schema),
                    mcLibelleAr = stringOrDash(obj, "mcLibelleAr", schema),
                    mcLibelleFr = stringOrDash(obj, "mcLibelleFr", schema),
                    periodeLibelleAr = stringOrDash(obj, "periodeLibelleAr", schema),
                    periodeLibelleFr = stringOrDash(obj, "periodeLibelleFr", schema)
                )
            )
        }
        return result
    }

    // 12. StudentGroup List
    fun parseStudentGroups(rawJson: String): List<StudentGroup> {
        val schema = "StudentGroup"
        val arr = parseJsonArray(rawJson, schema)
        val result = mutableListOf<StudentGroup>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i)
                ?: throw SchemaValidationException(schema, "Item at index $i is not an object")
            result.add(
                StudentGroup(
                    id = optIntOrNull(obj, "id", schema) ?: i,
                    nomGroupePedagogique = stringOrDash(obj, "nomGroupePedagogique", schema),
                    nomSection = stringOrDash(obj, "nomSection", schema),
                    periodeId = optIntOrNull(obj, "periodeId", schema) ?: 0,
                    periodeLibelleLongLt = stringOrDash(obj, "periodeLibelleLongLt", schema)
                )
            )
        }
        return result
    }

    // 13. CourseSession List
    fun parseCourseSessions(rawJson: String): List<CourseSession> {
        val schema = "CourseSession"
        val arr = parseJsonArray(rawJson, schema)
        val result = mutableListOf<CourseSession>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i)
                ?: throw SchemaValidationException(schema, "Item at index $i is not an object")
            result.add(
                CourseSession(
                    ap = stringOrDash(obj, "ap", schema),
                    groupe = stringOrDash(obj, "groupe", schema),
                    id = optIntOrNull(obj, "id", schema) ?: i,
                    jourId = optIntOrNull(obj, "jourId", schema) ?: 1,
                    jourLibelleAr = stringOrDash(obj, "jourLibelleAr", schema),
                    jourLibelleFr = stringOrDash(obj, "jourLibelleFr", schema),
                    matiere = stringOrDash(obj, "matiere", schema),
                    matiereAr = stringOrDash(obj, "matiereAr", schema),
                    nomEnseignantArabe = optStringOrNull(obj, "nomEnseignantArabe", schema),
                    nomEnseignantLatin = optStringOrNull(obj, "nomEnseignantLatin", schema),
                    periodeId = optIntOrNull(obj, "periodeId", schema) ?: 0,
                    plageHoraireHeureDebut = stringOrDash(obj, "plageHoraireHeureDebut", schema),
                    plageHoraireHeureFin = stringOrDash(obj, "plageHoraireHeureFin", schema),
                    plageHoraireLibelleFr = stringOrDash(obj, "plageHoraireLibelleFr", schema),
                    prenomEnseignantArabe = optStringOrNull(obj, "prenomEnseignantArabe", schema),
                    prenomEnseignantLatin = optStringOrNull(obj, "prenomEnseignantLatin", schema),
                    refLieuDesignation = optStringOrNull(obj, "refLieuDesignation", schema)
                )
            )
        }
        return result
    }

    // 14. AcademicYearDebt List
    fun parseAcademicYearDebts(rawJson: String): List<AcademicYearDebt> {
        val schema = "AcademicYearDebt"
        val arr = parseJsonArray(rawJson, schema)
        val result = mutableListOf<AcademicYearDebt>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i)
                ?: throw SchemaValidationException(schema, "Item at index $i is not an object")
            val detteArr = obj.optJSONArray("dette") ?: JSONArray()
            val courses = mutableListOf<DebtCourse>()
            for (j in 0 until detteArr.length()) {
                val dObj = detteArr.optJSONObject(j)
                    ?: throw SchemaValidationException("DebtCourse", "Item at index $j is not an object")
                courses.add(
                    DebtCourse(
                        mcFr = stringOrDash(dObj, "mcFr", "DebtCourse"),
                        mcAr = stringOrDash(dObj, "mcAr", "DebtCourse"),
                        nfr = stringOrDash(dObj, "nfr", "DebtCourse"),
                        nar = stringOrDash(dObj, "nar", "DebtCourse"),
                        pfr = stringOrDash(dObj, "pfr", "DebtCourse"),
                        par = stringOrDash(dObj, "par", "DebtCourse"),
                        m = optNumberOrNull(dObj, "m", "DebtCourse"),
                        md = optNumberOrNull(dObj, "md", "DebtCourse"),
                        cc = optNumberOrNull(dObj, "cc", "DebtCourse"),
                        ccd = optNumberOrNull(dObj, "ccd", "DebtCourse"),
                        ex = optNumberOrNull(dObj, "ex", "DebtCourse"),
                        exd = optNumberOrNull(dObj, "exd", "DebtCourse")
                    )
                )
            }
            result.add(
                AcademicYearDebt(
                    annee = stringOrDash(obj, "annee", schema),
                    idAnneeAcademique = optIntOrNull(obj, "id_annee_academique", schema) ?: 0,
                    rang = optIntOrNull(obj, "rang", schema) ?: i,
                    dette = courses
                )
            )
        }
        return result.sortedByDescending { it.idAnneeAcademique }
    }

    // 15. StudentDischarge List
    fun parseStudentDischarges(rawJson: String): List<StudentDischarge> {
        val schema = "StudentDischarge"
        val arr = parseJsonArray(rawJson, schema)
        val result = mutableListOf<StudentDischarge>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i)
                ?: throw SchemaValidationException(schema, "Item at index $i is not an object")
            result.add(
                StudentDischarge(
                    sitDep = coerceDischargeBool(obj, "sitDep", schema),
                    sitBf = coerceDischargeBool(obj, "sitBf", schema),
                    sitBc = coerceDischargeBool(obj, "sitBc", schema),
                    sitRu = coerceDischargeBool(obj, "sitRu", schema),
                    sitBrs = coerceDischargeBool(obj, "sitBrs", schema)
                )
            )
        }
        return result
    }

    private fun coerceDischargeBool(obj: JSONObject, key: String, schemaName: String): Boolean {
        if (!obj.has(key) || obj.isNull(key)) return false
        return when (val v = obj.opt(key)) {
            is Boolean -> v
            is Int -> v == 1
            is Long -> v == 1L
            is String -> v.equals("true", ignoreCase = true) || v == "1"
            else -> throw SchemaValidationException(schemaName, "Invalid boolean-like field '$key'")
        }
    }

    private fun flexibleString(obj: JSONObject, vararg keys: String): String? {
        for (k in keys) {
            if (obj.has(k) && !obj.isNull(k)) {
                val raw = obj.opt(k)?.toString() ?: continue
                val clean = sanitizeServerText(raw)
                if (clean.isNotBlank() && clean != "null") return clean
            }
        }
        return null
    }

    private fun flexibleInt(obj: JSONObject, vararg keys: String): Int? {
        for (k in keys) {
            if (obj.has(k) && !obj.isNull(k)) {
                val raw = obj.opt(k)
                when (raw) {
                    is Int -> return raw
                    is Long -> return raw.toInt()
                    is Number -> return raw.toInt()
                    is String -> raw.trim().toIntOrNull()?.let { return it }
                }
            }
        }
        return null
    }

    private fun flexibleBool(obj: JSONObject, vararg keys: String): Boolean? {
        for (k in keys) {
            if (obj.has(k) && !obj.isNull(k)) {
                when (val raw = obj.opt(k)) {
                    is Boolean -> return raw
                    is Int -> return raw == 1
                    is Long -> return raw == 1L
                    is String -> {
                        val lower = raw.trim().lowercase()
                        if (lower in listOf("true", "1", "yes", "oui", "accepte", "acceptée", "accorde", "accordé", "valide", "validé")) return true
                        if (lower in listOf("false", "0", "no", "non", "refuse", "refusé", "rejete", "rejeté")) return false
                    }
                }
            }
        }
        return null
    }

    private fun extractArrayFromFlexibleRoot(rawJson: String): JSONArray {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty() || trimmed == "null") return JSONArray()
        if (trimmed.startsWith("[")) return JSONArray(trimmed)
        if (trimmed.startsWith("{")) {
            val obj = JSONObject(trimmed)
            for (k in listOf("data", "items", "result", "results", "lines", "starts", "reservations", "depots", "list", "content")) {
                val arr = obj.optJSONArray(k)
                if (arr != null) return arr
            }
            return JSONArray().put(obj)
        }
        return JSONArray()
    }

    private fun extractNestedArray(rawJson: String, vararg paths: String): JSONArray {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty() || trimmed == "null") return JSONArray()
        if (trimmed.startsWith("[")) return JSONArray(trimmed)
        if (!trimmed.startsWith("{")) return JSONArray()
        val root = JSONObject(trimmed)
        for (path in paths) {
            val parts = path.split(".")
            var current: Any? = root
            for (idx in parts.indices) {
                val key = parts[idx]
                if (current is JSONObject) {
                    current = current.opt(key)
                } else {
                    current = null
                    break
                }
            }
            if (current is JSONArray) return current
        }
        return JSONArray()
    }

    // 16. AppConfiguration (/infos/configuration)
    fun parseAppConfiguration(rawJson: String): AppConfiguration {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty() || !trimmed.startsWith("{")) {
            return AppConfiguration(
                urlApiOnou = ProgresEndpoints.DEFAULT_ONOU_BASE_URL,
                urlApiTrans = ProgresEndpoints.DEFAULT_BUS_BASE_URL
            )
        }
        val obj = JSONObject(trimmed)
        val onouRaw = flexibleString(obj, "urlApiOnou", "url_api_onou", "apiOnou")
        val transRaw = flexibleString(obj, "urlApiTrans", "url_api_trans", "apiTrans", "urlApiBus")
        val onou = onouRaw?.takeIf { it.startsWith("https://") }
            ?.let { ProgresEndpoints.ensureTrailingApi(it) }
            ?: ProgresEndpoints.DEFAULT_ONOU_BASE_URL
        val trans = transRaw?.takeIf { it.startsWith("https://") }
            ?.let { ProgresEndpoints.ensureTrailingApi(it) }
            ?: ProgresEndpoints.DEFAULT_BUS_BASE_URL
        return AppConfiguration(urlApiOnou = onou, urlApiTrans = trans)
    }

    // 17. WilayaInscription (/infos/wilayaInscription/{diaId})
    // Supports plain number/string (e.g. 16 or "16") OR object {id, wilayaId, refCodeWilaya, code}
    fun parseWilayaInscription(rawJson: String): WilayaInscription? {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty() || trimmed == "null") return null
        if (!trimmed.startsWith("{") && !trimmed.startsWith("[")) {
            val clean = sanitizeServerText(trimmed.trim('"'))
            if (clean.isBlank() || clean == "null") return null
            return WilayaInscription(
                wilayaCode = clean,
                wilayaLabelFr = null,
                wilayaLabelAr = null
            )
        }
        val obj = if (trimmed.startsWith("[")) {
            val arr = JSONArray(trimmed)
            if (arr.length() == 0) return null
            val first = arr.opt(0)
            if (first is Number || first is String) {
                val clean = sanitizeServerText(first.toString())
                return if (clean.isBlank()) null else WilayaInscription(clean, null, null)
            }
            arr.optJSONObject(0) ?: return null
        } else {
            JSONObject(trimmed)
        }
        val code = flexibleString(
            obj,
            "id", "wilayaId", "refCodeWilaya", "code", "wilayaCode", "codeWilaya", "idWilaya", "wilaya"
        ) ?: return null
        return WilayaInscription(
            wilayaCode = code,
            wilayaLabelFr = flexibleString(obj, "wilayaLibelleLongLt", "llWilayaLt", "libelleFr", "wilayaFr", "nomFr"),
            wilayaLabelAr = flexibleString(obj, "wilayaLibelleLongAr", "llWilayaAr", "libelleAr", "wilayaAr", "nomAr")
        )
    }

    // 18. AccommodationInfo List (/infos/bac/{uuid}/demandesHebregement)
    fun parseAccommodations(rawJson: String): List<AccommodationInfo> {
        val arr = extractArrayFromFlexibleRoot(rawJson)
        val list = mutableListOf<AccommodationInfo>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val situationText = flexibleString(obj, "situationLibelleFr", "decisionLibelleFr", "etat", "statut")
            val acceptedFlag = flexibleBool(obj, "accepte", "accorde", "valide", "isAccepted", "decision")
                ?: situationText?.let { s ->
                    val l = s.lowercase()
                    when {
                        l.contains("accept") || l.contains("accord") || l.contains("valid") || l.contains("heberg") -> true
                        l.contains("refus") || l.contains("rejet") -> false
                        else -> null
                    }
                }
            val idRes = flexibleString(obj, "idResidance", "idResidence", "codeResidence", "residence", "resCode", "refCodeResidence")
            val idWil = flexibleString(obj, "idWilaya", "wilayaId", "wilayaCode", "codeWilaya", "wilaya")
            list.add(
                AccommodationInfo(
                    id = flexibleInt(obj, "id", "idDemande"),
                    douLabelFr = flexibleString(obj, "llDou", "douLibelleFr", "dou", "refLibelleDou", "llEtablissementDou"),
                    douLabelAr = flexibleString(obj, "llDouAr", "douLibelleAr", "refLibelleDouAr"),
                    residenceCode = idRes,
                    residenceLabelFr = flexibleString(obj, "llResidence", "residenceLibelleFr", "nomResidence", "refLibelleResidence", "libelleResidence"),
                    residenceLabelAr = flexibleString(obj, "llResidenceAr", "residenceLibelleAr", "nomResidenceAr"),
                    pavillon = flexibleString(obj, "pavillon", "numPavillon", "bloc", "libellePavillon", "batiment"),
                    chambre = flexibleString(obj, "chambre", "numChambre", "numeroChambre", "room"),
                    wilayaCode = idWil,
                    wilayaLabelFr = flexibleString(obj, "llWilaya", "wilayaLibelleFr", "wilayaFr"),
                    wilayaLabelAr = flexibleString(obj, "llWilayaAr", "wilayaLibelleAr", "wilayaAr"),
                    anneeAcademiqueCode = flexibleString(obj, "anneeAcademiqueCode", "annee", "anneeAcademique"),
                    accepted = acceptedFlag,
                    idResidance = idRes,
                    idAnneeAcademique = flexibleInt(obj, "idAnneeAcademique", "anneeAcademiqueId", "id_annee_academique"),
                    wilayaId = idWil
                )
            )
        }
        return list
    }

    // 19. TransportStatus (/infos/demandeTransport/{uuid}/{diaId})
    fun parseTransportStatusList(rawJson: String): List<TransportStatus> {
        val arr = extractArrayFromFlexibleRoot(rawJson)
        val list = mutableListOf<TransportStatus>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            list.add(
                TransportStatus(
                    id = flexibleInt(obj, "id", "idDemande"),
                    paid = flexibleBool(obj, "transportPaye", "paye", "isPaid", "quitusPaye"),
                    accepted = flexibleBool(obj, "accepte", "accorde", "valide", "isAccepted", "demandeValide"),
                    anneeAcademiqueCode = flexibleString(obj, "anneeAcademiqueCode", "annee", "anneeAcademique"),
                    refLibelleFr = flexibleString(obj, "libelleFr", "refLibelleFr", "situationLibelleFr", "llTransport", "destination"),
                    refLibelleAr = flexibleString(obj, "libelleAr", "refLibelleAr", "situationLibelleAr", "llTransportAr"),
                    wilayaLabelFr = flexibleString(obj, "llWilaya", "wilayaLibelleFr", "wilayaFr"),
                    wilayaLabelAr = flexibleString(obj, "llWilayaAr", "wilayaLibelleAr", "wilayaAr")
                )
            )
        }
        return list
    }

    // 20. ExamScheduleItem List (/infos/Examens/{ouvertureOffreFormationId}/niveau/{niveauId}/examens)
    fun parseExamSchedule(rawJson: String): List<ExamScheduleItem> {
        val arr = extractArrayFromFlexibleRoot(rawJson)
        val list = mutableListOf<ExamScheduleItem>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val mcFr = flexibleString(obj, "mcLibelleFr", "libelleFr", "matiere", "mc", "refLibelleMc") ?: MISSING_DASH
            val mcAr = flexibleString(obj, "mcLibelleAr", "libelleAr", "matiereAr", "refLibelleMcAr") ?: mcFr
            list.add(
                ExamScheduleItem(
                    id = flexibleInt(obj, "id", "examenId", "idExamen") ?: i,
                    mcLibelleFr = mcFr,
                    mcLibelleAr = mcAr,
                    dateExamen = flexibleString(obj, "dateExamen", "date", "datePrevue", "jour"),
                    heureDebut = flexibleString(obj, "heureDebut", "plageHoraireHeureDebut", "heure", "startTime"),
                    heureFin = flexibleString(obj, "heureFin", "plageHoraireHeureFin", "endTime"),
                    lieu = flexibleString(obj, "refLieuDesignation", "lieu", "salle", "amphi", "room"),
                    groupe = flexibleString(obj, "groupe", "nomGroupe", "groupePedagogique"),
                    section = flexibleString(obj, "section", "nomSection"),
                    periodeLibelleFr = flexibleString(obj, "periodeLibelleFr", "libellePeriode", "periode", "llPeriode"),
                    periodeLibelleAr = flexibleString(obj, "periodeLibelleAr", "libellePeriodeAr", "llPeriodeAr"),
                    sessionLabel = flexibleString(obj, "planningSessionIntitule", "session", "typeSession", "intitule")
                )
            )
        }
        return list
    }

    // 21. ONOU Login Token (resp.token OR resp.data.token)
    fun parseOnouLoginToken(rawJson: String): String? {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) return null
        if (!trimmed.startsWith("{")) {
            return trimmed.trim('"').takeIf { it.length > 8 }
        }
        val obj = JSONObject(trimmed)
        flexibleString(obj, "token", "access_token", "accessToken", "onouToken", "jwt")?.let { return it }
        val dataObj = obj.optJSONObject("data")
        if (dataObj != null) {
            return flexibleString(dataObj, "token", "access_token", "accessToken", "onouToken", "jwt")
        }
        return null
    }

    // 22. ONOU Depots / Restaurants ({onouBase}/getdepotres)
    // Extracts from: root array, resp.depots, resp.data.depots, resp.data, or resp.restaurants
    fun parseOnouDepots(rawJson: String): List<OnouDepot> {
        val arr = extractNestedArray(rawJson, "depots", "data.depots", "data", "restaurants")
        val list = mutableListOf<OnouDepot>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val rawId = flexibleString(obj, "id", "idDepot", "depot_id", "code") ?: continue
            val idInt = rawId.toIntOrNull()
                ?: flexibleInt(obj, "id", "idDepot", "depot_id")
                ?: continue
            if (idInt <= 0) continue
            val nameAr = flexibleString(obj, "nameAR", "nameAr", "nomAr", "depot_ar", "libelleAr", "designationAr")
            val nameFr = flexibleString(obj, "nameFR", "nameFr", "nomFr", "depot_fr", "nom", "libelle", "designation", "name")
            val display = nameFr ?: nameAr ?: "Restaurant #$rawId"
            list.add(
                OnouDepot(
                    idDepot = idInt,
                    name = display,
                    code = flexibleString(obj, "code", "codeDepot", "code_depot"),
                    idRaw = rawId,
                    nameAr = nameAr,
                    nameFr = nameFr
                )
            )
        }
        return list
    }

    private fun resolveMealTypeFromText(vararg texts: String?): Int? {
        for (t in texts) {
            if (t.isNullOrBlank()) continue
            val l = t.lowercase()
            when {
                l.contains("petit") || l.contains("فطور") -> return 1
                l.contains("déjeuner") || l.contains("dejeuner") || l.contains("غداء") -> return 2
                l.contains("dîner") || l.contains("diner") || l.contains("عشاء") -> return 3
            }
        }
        return null
    }

    // 23. ONOU Meal Reservations ({onouBase}/meal-reservations/student)
    // Extracts from: root array, resp.data, resp.data.reservations, or resp.reservations
    fun parseMealReservations(rawJson: String): List<MealReservation> {
        val arr = extractNestedArray(rawJson, "data", "data.reservations", "reservations")
        val list = mutableListOf<MealReservation>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val id = flexibleString(obj, "id") ?: continue
            val date = flexibleString(obj, "date_reserve", "date") ?: continue
            val menuType = flexibleInt(obj, "menu_type", "mealId", "type_repas")
                ?: resolveMealTypeFromText(
                    flexibleString(obj, "mealtype_fr"),
                    flexibleString(obj, "mealtype_ar"),
                    flexibleString(obj, "mealLabel")
                )
                ?: 2
            val depotAr = flexibleString(obj, "depot_ar")
            val depotFr = flexibleString(obj, "depot_fr")
            val fallbackDepot = flexibleString(obj, "restoName", "depot_name")
            val canDeleteFlag = flexibleBool(obj, "candelete", "canDelete", "can_delete") ?: true
            list.add(
                MealReservation(
                    id = id,
                    dateReserve = date.take(10),
                    menuType = menuType,
                    idDepot = flexibleInt(obj, "idDepot", "restoId", "depot_id"),
                    depotName = depotAr ?: depotFr ?: fallbackDepot,
                    status = flexibleString(obj, "status", "etat", "statut"),
                    depotNameAr = depotAr ?: fallbackDepot,
                    depotNameFr = depotFr ?: fallbackDepot,
                    canDelete = canDeleteFlag
                )
            )
        }
        return list.sortedWith(compareBy({ it.dateReserve }, { it.menuType }))
    }

    private fun flexibleDouble(obj: JSONObject?, vararg keys: String): Double? {
        if (obj == null) return null
        for (k in keys) {
            if (obj.has(k) && !obj.isNull(k)) {
                val raw = obj.opt(k)
                val parsed = when (raw) {
                    is Number -> raw.toDouble()
                    is String -> raw.trim().replace(",", ".").toDoubleOrNull()
                    else -> null
                }
                if (parsed != null && parsed.isFinite() && parsed != 0.0) return parsed
            }
        }
        return null
    }

    private fun extractCoordsPair(obj: JSONObject?): Pair<Double?, Double?> {
        if (obj == null) return null to null
        val lat = flexibleDouble(obj, "lat", "latitude", "y")
        val lng = flexibleDouble(obj, "lng", "lon", "longitude", "x")
        return lat to lng
    }

    // 24. MyBus Search Lines ({busBase}/searchlines/{query})
    fun parseBusLines(rawJson: String): List<BusLine> {
        val arr = extractNestedArray(rawJson, "data")
        val list = mutableListOf<BusLine>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val id = flexibleString(obj, "id", "line_id", "lineId", "_id") ?: continue
            val originObj = obj.optJSONObject("origin") ?: obj.optJSONObject("start") ?: obj.optJSONObject("depart")
            val destObj = obj.optJSONObject("destination") ?: obj.optJSONObject("end") ?: obj.optJSONObject("arrivee")
            val origin = flexibleString(obj, "origin", "start", "startStation", "depart", "from", "origine")
                ?: originObj?.let { flexibleString(it, "name_ar", "name_fr", "name", "libelle", "nom") }
            val destination = flexibleString(obj, "destination", "end", "endStation", "arrivee", "to")
                ?: destObj?.let { flexibleString(it, "name_ar", "name_fr", "name", "libelle", "nom") }
            val nameAr = flexibleString(obj, "name_ar", "nameAr", "nom_ar", "libelle_ar")
            val nameFr = flexibleString(obj, "name_fr", "nameFr", "nom_fr", "libelle_fr")
            val combinedStations = if (!origin.isNullOrBlank() && !destination.isNullOrBlank()) "$origin - $destination" else null
            val displayName = nameFr ?: nameAr ?: flexibleString(obj, "name", "nom", "libelle", "title") ?: combinedStations ?: "Line $id"
            val code = flexibleString(obj, "code", "num", "number", "lineCode") ?: "L$id"

            val (nestedOriginLat, nestedOriginLng) = extractCoordsPair(originObj)
            val (nestedDestLat, nestedDestLng) = extractCoordsPair(destObj)
            val (rootLat, rootLng) = extractCoordsPair(obj)

            val originLat = flexibleDouble(obj, "origin_lat", "originLat", "start_lat", "startLat", "lat_depart", "depart_lat")
                ?: nestedOriginLat ?: rootLat
            val originLng = flexibleDouble(obj, "origin_lng", "originLng", "start_lng", "startLng", "lng_depart", "depart_lng", "origin_lon", "start_lon")
                ?: nestedOriginLng ?: rootLng
            val destLat = flexibleDouble(obj, "dest_lat", "destLat", "destination_lat", "end_lat", "endLat", "lat_arrivee", "arrivee_lat")
                ?: nestedDestLat
            val destLng = flexibleDouble(obj, "dest_lng", "destLng", "destination_lng", "end_lng", "endLng", "lng_arrivee", "arrivee_lng", "dest_lon", "end_lon")
                ?: nestedDestLng

            val stopsList = mutableListOf<String>()
            val stopCoordsList = mutableListOf<BusStopCoord>()
            val stopsArr = obj.optJSONArray("stops") ?: obj.optJSONArray("arrets")
            if (stopsArr != null) {
                for (sIdx in 0 until stopsArr.length()) {
                    val stopItem = stopsArr.opt(sIdx)
                    when (stopItem) {
                        is String -> sanitizeServerText(stopItem).takeIf { it.isNotBlank() }?.let {
                            stopsList.add(it)
                            stopCoordsList.add(BusStopCoord(name = it))
                        }
                        is JSONObject -> {
                            val sName = flexibleString(stopItem, "name_ar", "name_fr", "name", "libelle", "nom", "station")
                            val (sLat, sLng) = extractCoordsPair(stopItem)
                            if (sName != null) {
                                stopsList.add(sName)
                                stopCoordsList.add(BusStopCoord(name = sName, lat = sLat, lng = sLng))
                            } else if (sLat != null && sLng != null) {
                                stopCoordsList.add(BusStopCoord(name = "Stop ${sIdx + 1}", lat = sLat, lng = sLng))
                            }
                        }
                    }
                }
            }

            list.add(
                BusLine(
                    id = id,
                    name = displayName,
                    startStation = origin,
                    endStation = destination,
                    code = code,
                    nameAr = nameAr ?: combinedStations,
                    nameFr = nameFr ?: combinedStations,
                    stops = stopsList,
                    originLat = originLat,
                    originLng = originLng,
                    destLat = destLat,
                    destLng = destLng,
                    stopCoords = stopCoordsList
                )
            )
        }
        return list
    }

    private val HH_MM_REGEX = Regex("\\b([01]?\\d|2[0-3]):([0-5]\\d)\\b")

    // 25. MyBus Departure Times ({busBase}/starts/{lineId}?page=1)
    // Extracts HH:mm times from strings or objects using exact keys, deduplicated & sorted ascending.
    fun parseBusStarts(rawJson: String): List<BusStartTime> {
        val arr = extractNestedArray(rawJson, "data")
        val seen = linkedSetOf<String>()
        val results = mutableListOf<BusStartTime>()
        for (i in 0 until arr.length()) {
            val item = arr.opt(i) ?: continue
            val rawTime: String?
            val direction: String?
            val id: String?
            if (item is String) {
                rawTime = sanitizeServerText(item)
                direction = null
                id = null
            } else if (item is JSONObject) {
                rawTime = flexibleString(
                    item,
                    "time", "start_time", "startTime", "heure", "heure_depart", "heureDepart", "depart", "departure", "horaire", "hour"
                )
                direction = flexibleString(item, "direction", "sens", "destination", "station", "route")
                id = flexibleString(item, "id", "_id")
            } else {
                continue
            }
            if (rawTime.isNullOrBlank()) continue
            val match = HH_MM_REGEX.find(rawTime) ?: continue
            val normalized = "${match.groupValues[1].padStart(2, '0')}:${match.groupValues[2]}"
            if (seen.add(normalized)) {
                results.add(BusStartTime(id = id, time = normalized, direction = direction))
            }
        }
        return results.sortedBy { it.time }
    }

    // 25b. Optional MyBus Live Vehicle Positions ({busBase}/buses/{lineId})
    // Strictly returns only real, finite, Algeria-bounded coordinates — never fabricates data.
    fun parseLiveBusPositions(rawJson: String, defaultLineId: String): List<LiveBusPosition> = runCatching {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) return@runCatching emptyList()
        val arr = when {
            trimmed.startsWith("[") -> JSONArray(trimmed)
            else -> {
                val root = JSONObject(trimmed)
                root.optJSONArray("buses")
                    ?: root.optJSONArray("vehicles")
                    ?: root.optJSONArray("positions")
                    ?: root.optJSONArray("live")
                    ?: root.optJSONArray("data")
                    ?: JSONArray()
            }
        }
        val list = mutableListOf<LiveBusPosition>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val (lat, lng) = extractCoordsPair(obj)
            if (lat == null || lng == null || !lat.isFinite() || !lng.isFinite()) continue
            // Reject (0,0) or coordinates outside Algeria bounds
            if (lat !in 18.5..38.0 || lng !in -9.0..12.5) continue
            val busId = flexibleString(obj, "id", "bus_id", "busId", "vehicle_id", "matricule", "_id")
                ?: "${defaultLineId}_$i"
            val lineId = flexibleString(obj, "line_id", "lineId") ?: defaultLineId
            val label = flexibleString(obj, "name", "label", "matricule", "code", "driver", "bus_number")
            val updatedAt = flexibleString(obj, "updated_at", "updatedAt", "timestamp", "time", "date")
            list.add(
                LiveBusPosition(
                    busId = busId,
                    lineId = lineId,
                    lat = lat,
                    lng = lng,
                    label = label,
                    updatedAt = updatedAt
                )
            )
        }
        list
    }.getOrDefault(emptyList())

    // 26. Student Absences (/infos/bac/{uuid}/dias/{diaId}/absences)
    fun parseAbsenceRecords(rawJson: String): List<AbsenceRecord> {
        return parseAbsencesOrExclusions(rawJson = rawJson, isExclusionFeed = false)
    }

    // 27. Student Exclusions (/infos/dias/{diaId}/exclusions)
    fun parseExclusionRecords(rawJson: String): List<AbsenceRecord> {
        return parseAbsencesOrExclusions(rawJson = rawJson, isExclusionFeed = true)
    }

    private fun parseAbsencesOrExclusions(
        rawJson: String,
        isExclusionFeed: Boolean
    ): List<AbsenceRecord> = runCatching {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty() || trimmed == "null" || trimmed == "[]") return emptyList()
        val arr = extractNestedArray(
            trimmed,
            "data", "absences", "exclusions", "items", "result", "results", "list", "content", "records"
        )
        val out = mutableListOf<AbsenceRecord>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue

            val moduleFr = flexibleString(
                obj,
                "mcLibelleFr", "matiereLibelleFr", "llMatiere", "llMc", "matiere",
                "mc", "libelleFr", "moduleFr", "module", "designation", "refLibelleMc",
                "intitule", "nomMatiere", "element"
            )
            val moduleAr = flexibleString(
                obj,
                "mcLibelleAr", "matiereLibelleAr", "llMatiereAr", "llMcAr", "matiereAr",
                "libelleAr", "moduleAr", "designationAr", "refLibelleMcAr", "nomMatiereAr"
            )
            val resolvedFr = moduleFr ?: moduleAr ?: "—"
            val resolvedAr = moduleAr ?: moduleFr ?: "—"

            val rawSessionType = flexibleString(
                obj,
                "typeSeance", "ap", "typeAp", "codeAp", "seanceType",
                "libelleAp", "apLibelleFr", "typeCours", "nature", "type", "codeTypeAp"
            )

            val rawDate = flexibleString(
                obj,
                "dateAbsence", "dateSeance", "date", "jour", "dateJour", "dateDebut", "createdAt"
            )?.take(10)

            val startTime = flexibleString(
                obj,
                "heureDebut", "plageHoraireHeureDebut", "heure", "plageHoraire", "horaire", "creneau", "time"
            )
            val endTime = flexibleString(obj, "heureFin", "plageHoraireHeureFin", "endTime")
            val combinedTime = when {
                !startTime.isNullOrBlank() && !endTime.isNullOrBlank() && !startTime.contains("-") -> {
                    "${startTime.take(5)} - ${endTime.take(5)}"
                }
                !startTime.isNullOrBlank() -> startTime
                else -> null
            }

            val statusText = listOfNotNull(
                flexibleString(obj, "statut", "etat", "situation", "decision", "statutExclusion", "typeAbsence"),
                flexibleString(obj, "decisionLibelleFr", "decisionLibelleAr", "situationLibelleFr", "situationLibelleAr")
            ).joinToString(" ").lowercase()

            val explicitJustified = flexibleBool(
                obj,
                "justifie", "justifiee", "estJustifie", "estJustifiee",
                "isJustified", "justified", "absenceJustifiee", "motifValide", "justif"
            )
            val justified = explicitJustified ?: when {
                statusText.contains("non justif") || statusText.contains("injustif") ||
                    statusText.contains("غير مبر") || statusText.contains("غير مبرّ") -> false
                statusText.contains("justif") || statusText.contains("مبرر") || statusText.contains("مبرّر") -> true
                else -> false
            }

            val reason = flexibleString(
                obj,
                "motif", "raison", "justification", "observation", "remarque",
                "commentaire", "motifAbsence", "motifJustification", "libelleMotif", "note"
            )

            val explicitExcluded = flexibleBool(
                obj,
                "exclu", "estExclu", "isExcluded", "isEliminated", "elimine", "exclusion", "exclue"
            )
            val explicitWarning = flexibleBool(
                obj,
                "avertissement", "alerte", "isWarning", "warning", "miseEnDemeure"
            )

            val standing = when {
                isExclusionFeed || explicitExcluded == true -> AbsenceStanding.EXCLUDED
                statusText.contains("exclu") || statusText.contains("elimin") || statusText.contains("élimin") ||
                    statusText.contains("اقص") || statusText.contains("إقص") || statusText.contains("مقص") -> AbsenceStanding.EXCLUDED
                explicitWarning == true || statusText.contains("avert") || statusText.contains("alert") ||
                    statusText.contains("إنذار") || statusText.contains("انذار") || statusText.contains("تحذير") -> AbsenceStanding.WARNING
                else -> AbsenceStanding.NORMAL
            }

            val exclusionNote = flexibleString(
                obj,
                "motifExclusion", "remarqueExclusion", "decisionLibelleAr", "decisionLibelleFr", "decision"
            )

            val countHint = flexibleInt(
                obj,
                "nombreAbsence", "nbAbsence", "nbAbsences", "totalAbsences", "nombre", "nbAbs", "count"
            )?.takeIf { it > 0 && rawDate.isNullOrBlank() && !isExclusionFeed } ?: 1

            val id = flexibleString(obj, "id", "idAbsence", "absenceId", "id_absence", "idExclusion")
                ?: "${if (isExclusionFeed) "exc" else "abs"}_${resolvedFr.hashCode()}_${rawDate ?: i}_$i"

            out.add(
                AbsenceRecord(
                    id = id,
                    moduleNameFr = resolvedFr,
                    moduleNameAr = resolvedAr,
                    sessionType = rawSessionType,
                    date = rawDate,
                    time = combinedTime,
                    justified = justified,
                    reason = reason,
                    standing = standing,
                    exclusionNote = exclusionNote,
                    countWeight = countHint,
                    isExclusionOnly = isExclusionFeed && rawDate.isNullOrBlank()
                )
            )
        }
        out
    }.getOrDefault(emptyList())
}

