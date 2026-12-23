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
        val onou = onouRaw?.trimEnd('/')?.takeIf { it.startsWith("https://") }
            ?: ProgresEndpoints.DEFAULT_ONOU_BASE_URL
        val trans = transRaw?.trimEnd('/')?.takeIf { it.startsWith("https://") }
            ?: ProgresEndpoints.DEFAULT_BUS_BASE_URL
        return AppConfiguration(urlApiOnou = onou, urlApiTrans = trans)
    }

    // 17. WilayaInscription (/infos/wilayaInscription/{diaId})
    fun parseWilayaInscription(rawJson: String): WilayaInscription? {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty() || trimmed == "null") return null
        val obj = if (trimmed.startsWith("[")) {
            val arr = JSONArray(trimmed)
            if (arr.length() == 0) return null
            arr.optJSONObject(0) ?: return null
        } else {
            JSONObject(trimmed)
        }
        val code = flexibleString(obj, "wilayaCode", "codeWilaya", "code", "wilaya", "idWilaya", "id")
            ?: return null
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
            list.add(
                AccommodationInfo(
                    id = flexibleInt(obj, "id", "idDemande"),
                    douLabelFr = flexibleString(obj, "llDou", "douLibelleFr", "dou", "refLibelleDou", "llEtablissementDou"),
                    douLabelAr = flexibleString(obj, "llDouAr", "douLibelleAr", "refLibelleDouAr"),
                    residenceCode = flexibleString(obj, "codeResidence", "idResidence", "residence", "resCode", "refCodeResidence"),
                    residenceLabelFr = flexibleString(obj, "llResidence", "residenceLibelleFr", "nomResidence", "refLibelleResidence", "libelleResidence"),
                    residenceLabelAr = flexibleString(obj, "llResidenceAr", "residenceLibelleAr", "nomResidenceAr"),
                    pavillon = flexibleString(obj, "pavillon", "numPavillon", "bloc", "libellePavillon", "batiment"),
                    chambre = flexibleString(obj, "chambre", "numChambre", "numeroChambre", "room"),
                    wilayaCode = flexibleString(obj, "wilayaCode", "codeWilaya", "wilaya", "idWilaya"),
                    wilayaLabelFr = flexibleString(obj, "llWilaya", "wilayaLibelleFr", "wilayaFr"),
                    wilayaLabelAr = flexibleString(obj, "llWilayaAr", "wilayaLibelleAr", "wilayaAr"),
                    anneeAcademiqueCode = flexibleString(obj, "anneeAcademiqueCode", "annee", "anneeAcademique"),
                    accepted = acceptedFlag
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

    // 21. ONOU Login Token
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
    fun parseOnouDepots(rawJson: String): List<OnouDepot> {
        val arr = extractArrayFromFlexibleRoot(rawJson)
        val list = mutableListOf<OnouDepot>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val id = flexibleInt(obj, "idDepot", "id_depot", "id", "depot_id", "depotId") ?: continue
            val name = flexibleString(obj, "nomDepot", "nom_depot", "name", "libelle", "designation", "restaurant", "depot_name")
                ?: "Restaurant #$id"
            list.add(
                OnouDepot(
                    idDepot = id,
                    name = name,
                    code = flexibleString(obj, "code", "codeDepot", "code_depot")
                )
            )
        }
        return list
    }

    // 23. ONOU Meal Reservations ({onouBase}/meal-reservations/student)
    fun parseMealReservations(rawJson: String): List<MealReservation> {
        val arr = extractArrayFromFlexibleRoot(rawJson)
        val list = mutableListOf<MealReservation>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val id = flexibleString(obj, "id", "reservation_id", "idReservation", "id_reservation") ?: continue
            val date = flexibleString(obj, "date_reserve", "dateReserve", "date", "reservation_date") ?: MISSING_DASH
            val menuType = flexibleInt(obj, "menu_type", "menuType", "type", "meal_type") ?: 2
            list.add(
                MealReservation(
                    id = id,
                    dateReserve = date.take(10),
                    menuType = menuType,
                    idDepot = flexibleInt(obj, "idDepot", "id_depot", "depot_id", "depotId"),
                    depotName = flexibleString(obj, "depot_name", "depotName", "nomDepot", "nom_depot", "restaurant", "libelle"),
                    status = flexibleString(obj, "status", "etat", "statut")
                )
            )
        }
        return list.sortedWith(compareBy({ it.dateReserve }, { it.menuType }))
    }

    // 24. MyBus Search Lines ({busBase}/searchlines/{query})
    fun parseBusLines(rawJson: String): List<BusLine> {
        val arr = extractArrayFromFlexibleRoot(rawJson)
        val list = mutableListOf<BusLine>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val id = flexibleString(obj, "id", "line_id", "lineId", "_id") ?: continue
            val name = flexibleString(obj, "name", "nom", "libelle", "title", "line_name", "description")
                ?: "Line $id"
            list.add(
                BusLine(
                    id = id,
                    name = name,
                    startStation = flexibleString(obj, "start", "startStation", "depart", "from", "origine", "origin"),
                    endStation = flexibleString(obj, "end", "endStation", "arrivee", "to", "destination"),
                    code = flexibleString(obj, "code", "num", "number", "lineCode")
                )
            )
        }
        return list
    }

    // 25. MyBus Departure Times ({busBase}/starts/{lineId}?page=1)
    fun parseBusStarts(rawJson: String): List<BusStartTime> {
        val arr = extractArrayFromFlexibleRoot(rawJson)
        val list = mutableListOf<BusStartTime>()
        for (i in 0 until arr.length()) {
            val item = arr.opt(i) ?: continue
            if (item is String) {
                val clean = sanitizeServerText(item)
                if (clean.isNotBlank()) {
                    list.add(BusStartTime(id = null, time = clean, direction = null))
                }
            } else if (item is JSONObject) {
                val timeStr = flexibleString(
                    item,
                    "start_time", "startTime", "time", "heure", "depart", "departure", "hour", "time_start"
                ) ?: continue
                list.add(
                    BusStartTime(
                        id = flexibleString(item, "id", "_id"),
                        time = timeStr,
                        direction = flexibleString(item, "direction", "sens", "destination", "station", "route")
                    )
                )
            }
        }
        return list.sortedBy { it.time }
    }
}
