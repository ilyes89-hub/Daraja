package com.example.scholarship

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

enum class UniversityStatus(val code: String, val labelAr: String, val subtitleAr: String) {
    NEW_BAC(
        code = "new_bac",
        labelAr = "طالب جديد (بكالوريا جديدة)",
        subtitleAr = "أول تسجيل جامعي وطلب منحة جديدة"
    ),
    RETURNING(
        code = "returning",
        labelAr = "طالب قديم (تجديد / ماستر 1)",
        subtitleAr = "تجديد المنحة أو التسجيل في الماستر"
    ),
    TRANSFER(
        code = "transfer",
        labelAr = "تحويل جامعي لولاية أخرى",
        subtitleAr = "طلب تحويل ملف المنحة بعد الانتقال"
    ),
    RECOURS(
        code = "recours",
        labelAr = "طعن إلكتروني (Recours)",
        subtitleAr = "إعادة دراسة طلب مرفوض عبر منحتي"
    );

    companion object {
        fun fromCode(code: String?): UniversityStatus =
            entries.firstOrNull { it.code == code } ?: NEW_BAC
    }
}

enum class BacType(val code: String, val labelAr: String) {
    REGULAR("regular", "نظامي (متمدرس)"),
    FREE_CANDIDATE("free", "مترشح حر");

    companion object {
        fun fromCode(code: String?): BacType =
            entries.firstOrNull { it.code == code } ?: REGULAR
    }
}

enum class MaritalStatus(val code: String, val labelAr: String) {
    SINGLE("single", "أعزب / عزباء"),
    MARRIED("married", "متزوج / متزوجة");

    companion object {
        fun fromCode(code: String?): MaritalStatus =
            entries.firstOrNull { it.code == code } ?: SINGLE
    }
}

enum class ParentsStatus(
    val code: String,
    val labelAr: String,
    val isFatherAlive: Boolean,
    val isMotherAlive: Boolean
) {
    BOTH_ALIVE_MARRIED("both_married", "على قيد الحياة ومتزوجان", true, true),
    DIVORCED("divorced", "مطلقان", true, true),
    FATHER_DECEASED("father_deceased", "الأب متوفى", false, true),
    MOTHER_DECEASED("mother_deceased", "الأم متوفاة", true, false),
    BOTH_DECEASED("both_deceased", "الوالدان كلاهما متوفيان", false, false);

    companion object {
        fun fromCode(code: String?): ParentsStatus =
            entries.firstOrNull { it.code == code } ?: BOTH_ALIVE_MARRIED
    }
}

enum class ParentProfession(
    val code: String,
    val labelAr: String,
    val subtitleAr: String
) {
    SALARIED(
        code = "salaried",
        labelAr = "أجير / موظف",
        subtitleAr = "كشف الراتب السنوي"
    ),
    MERCHANT_CRAFT(
        code = "merchant",
        labelAr = "تاجر / حرفي / مهنة حرة",
        subtitleAr = "تصريح C20 + مستخرج الجداول"
    ),
    RETIRED(
        code = "retired",
        labelAr = "متقاعد",
        subtitleAr = "كشف المعاش السنوي CNR"
    ),
    UNEMPLOYED(
        code = "unemployed",
        labelAr = "عاطل / ماكثة بالبيت",
        subtitleAr = "شهادة عدم العمل بالحاسوب"
    ),
    HIGHER_ED_STAFF(
        code = "higher_ed",
        labelAr = "عامل بالتعليم العالي",
        subtitleAr = "شهادة عمل ONOU / MESRS"
    ),
    FARMER(
        code = "farmer",
        labelAr = "فلاح",
        subtitleAr = "بطاقة الفلاح + C20 + الجداول"
    ),
    ABROAD_RESIDENT(
        code = "abroad",
        labelAr = "مقيم / عامل بالخارج",
        subtitleAr = "تصريح الدخل القنصلي"
    );

    companion object {
        fun fromCode(code: String?): ParentProfession =
            entries.firstOrNull { it.code == code } ?: SALARIED
    }
}

enum class ScholarshipStage(val code: String) {
    WIZARD("wizard"),
    CHECKLIST("checklist"),
    READY("ready");

    companion object {
        fun fromCode(code: String?): ScholarshipStage =
            entries.firstOrNull { it.code == code } ?: WIZARD
    }
}

data class ScholarshipWizardState(
    val universityStatus: UniversityStatus = UniversityStatus.NEW_BAC,
    val bacType: BacType = BacType.REGULAR,
    val maritalStatus: MaritalStatus = MaritalStatus.SINGLE,
    val over28Years: Boolean = false,
    val hasSalaryOrAnem: Boolean = false,
    val bornAbroadOrParent: Boolean = false,
    val parentsStatus: ParentsStatus = ParentsStatus.BOTH_ALIVE_MARRIED,
    val fatherProfession: ParentProfession = ParentProfession.SALARIED,
    val motherProfession: ParentProfession = ParentProfession.UNEMPLOYED,
    val currentStep: Int = 1, // 1..4
    val stage: ScholarshipStage = ScholarshipStage.WIZARD
) {
    fun toJson(): String = JSONObject().apply {
        put("universityStatus", universityStatus.code)
        put("bacType", bacType.code)
        put("maritalStatus", maritalStatus.code)
        put("over28Years", over28Years)
        put("hasSalaryOrAnem", hasSalaryOrAnem)
        put("bornAbroadOrParent", bornAbroadOrParent)
        put("parentsStatus", parentsStatus.code)
        put("fatherProfession", fatherProfession.code)
        put("motherProfession", motherProfession.code)
        put("currentStep", currentStep.coerceIn(1, 4))
        put("stage", stage.code)
    }.toString()

    companion object {
        fun fromJson(raw: String?): ScholarshipWizardState {
            if (raw.isNullOrBlank()) return ScholarshipWizardState()
            return runCatching {
                val obj = JSONObject(raw)
                ScholarshipWizardState(
                    universityStatus = UniversityStatus.fromCode(obj.optString("universityStatus")),
                    bacType = BacType.fromCode(obj.optString("bacType")),
                    maritalStatus = MaritalStatus.fromCode(obj.optString("maritalStatus")),
                    over28Years = obj.optBoolean("over28Years", false),
                    hasSalaryOrAnem = obj.optBoolean("hasSalaryOrAnem", false),
                    bornAbroadOrParent = obj.optBoolean("bornAbroadOrParent", false),
                    parentsStatus = ParentsStatus.fromCode(obj.optString("parentsStatus")),
                    fatherProfession = ParentProfession.fromCode(obj.optString("fatherProfession")),
                    motherProfession = ParentProfession.fromCode(
                        obj.optString("motherProfession", ParentProfession.UNEMPLOYED.code)
                    ),
                    currentStep = obj.optInt("currentStep", 1).coerceIn(1, 4),
                    stage = ScholarshipStage.fromCode(obj.optString("stage"))
                )
            }.getOrDefault(ScholarshipWizardState())
        }
    }
}

data class ScholarshipDocumentSlot(
    val id: String,
    val titleAr: String,
    val subtitleAr: String,
    val slotLabelFr: String,
    val pdfFileName: String
)

data class GeneratedScholarshipPdf(
    val slotId: String,
    val titleAr: String,
    val slotLabelFr: String,
    val pdfFileName: String,
    val pageCount: Int,
    val fileSizeBytes: Long,
    val internalFilePath: String,
    val displayPath: String,
    val createdAtMs: Long
) {
    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("slotId", slotId)
        put("titleAr", titleAr)
        put("slotLabelFr", slotLabelFr)
        put("pdfFileName", pdfFileName)
        put("pageCount", pageCount)
        put("fileSizeBytes", fileSizeBytes)
        put("internalFilePath", internalFilePath)
        put("displayPath", displayPath)
        put("createdAtMs", createdAtMs)
    }

    companion object {
        fun fromJsonObject(obj: JSONObject): GeneratedScholarshipPdf = GeneratedScholarshipPdf(
            slotId = obj.optString("slotId"),
            titleAr = obj.optString("titleAr"),
            slotLabelFr = obj.optString("slotLabelFr"),
            pdfFileName = obj.optString("pdfFileName"),
            pageCount = obj.optInt("pageCount", 1).coerceAtLeast(1),
            fileSizeBytes = obj.optLong("fileSizeBytes", 0L),
            internalFilePath = obj.optString("internalFilePath"),
            displayPath = obj.optString("displayPath"),
            createdAtMs = obj.optLong("createdAtMs", 0L)
        )
    }
}

/**
 * Deterministic Algerian Eminha (`progres.mesrs.dz/eminha`) document checklist rules engine.
 */
object ScholarshipDocumentEngine {
    const val EMINHA_URL = "https://progres.mesrs.dz/eminha"
    const val EXPORT_FOLDER_DISPLAY = "Documents/Daraja/Dossier_Bourse"

    fun buildRequiredSlots(state: ScholarshipWizardState): List<ScholarshipDocumentSlot> {
        val slots = mutableListOf<ScholarshipDocumentSlot>()

        // 1. Core postal check (always needed for receiving scholarship payments)
        slots.add(
            ScholarshipDocumentSlot(
                id = "cheque_ccp",
                titleAr = "صك بريدي مشطوب (CCP)",
                subtitleAr = "صورة واضحة لصك الحساب البريدي الجاري الخاص بالطالب",
                slotLabelFr = "Chèque barré (CCP)",
                pdfFileName = "Cheque_barre_CCP.pdf"
            )
        )

        // 2. Father's income / status document (only if Father is alive)
        if (state.parentsStatus.isFatherAlive) {
            slots.add(fatherIncomeSlot(state.fatherProfession))
        }

        // 3. Mother's income / status document (only if Mother is alive)
        if (state.parentsStatus.isMotherAlive) {
            slots.add(motherIncomeSlot(state.motherProfession))
        }

        // 4. Deceased parent certificates
        if (state.parentsStatus == ParentsStatus.FATHER_DECEASED ||
            state.parentsStatus == ParentsStatus.BOTH_DECEASED
        ) {
            slots.add(
                ScholarshipDocumentSlot(
                    id = "deces_pere",
                    titleAr = "شهادة وفاة الأب",
                    subtitleAr = "مستخرج رسمي حديث لشهادة وفاة الأب",
                    slotLabelFr = "Acte de décès du père",
                    pdfFileName = "Acte_de_deces_pere.pdf"
                )
            )
        }
        if (state.parentsStatus == ParentsStatus.MOTHER_DECEASED ||
            state.parentsStatus == ParentsStatus.BOTH_DECEASED
        ) {
            slots.add(
                ScholarshipDocumentSlot(
                    id = "deces_mere",
                    titleAr = "شهادة وفاة الأم",
                    subtitleAr = "مستخرج رسمي حديث لشهادة وفاة الأم",
                    slotLabelFr = "Acte de décès de la mère",
                    pdfFileName = "Acte_de_deces_mere.pdf"
                )
            )
        }

        // 5. Divorce judgment
        if (state.parentsStatus == ParentsStatus.DIVORCED) {
            slots.add(
                ScholarshipDocumentSlot(
                    id = "jugement_divorce",
                    titleAr = "حكم الطلاق",
                    subtitleAr = "نسخة رسمية من حكم الطلاق أو قرار الحضانة",
                    slotLabelFr = "Jugement de divorce",
                    pdfFileName = "Jugement_de_divorce.pdf"
                )
            )
        }

        // 6. Marriage certificate if married
        if (state.maritalStatus == MaritalStatus.MARRIED) {
            slots.add(
                ScholarshipDocumentSlot(
                    id = "acte_mariage",
                    titleAr = "شهادة الزواج",
                    subtitleAr = "عقد الزواج أو الدفتر العائلي لإثبات الحالة الاجتماعية",
                    slotLabelFr = "Acte de mariage",
                    pdfFileName = "Acte_de_mariage.pdf"
                )
            )
        }

        // 7. Transfer certificate
        if (state.universityStatus == UniversityStatus.TRANSFER) {
            slots.add(
                ScholarshipDocumentSlot(
                    id = "transfert",
                    titleAr = "شهادة التحويل الجامعي",
                    subtitleAr = "مقرر التحويل الرسمي أو شهادة التسجيل بالجامعة المستقبلة",
                    slotLabelFr = "Attestation de transfert",
                    pdfFileName = "Attestation_de_transfert.pdf"
                )
            )
        }

        // 8. Recours / appeal supporting letter
        if (state.universityStatus == UniversityStatus.RECOURS) {
            slots.add(
                ScholarshipDocumentSlot(
                    id = "recours",
                    titleAr = "رسالة ووثائق الطعن",
                    subtitleAr = "طلب طعن خطي مبرر مرفق بأي وثيقة تدعم إعادة الدراسة",
                    slotLabelFr = "Justificatif de recours",
                    pdfFileName = "Justificatif_de_recours.pdf"
                )
            )
        }

        // 9. Multi-page "Autre document" slot collecting conditional student documents cleanly
        val autreReasons = mutableListOf<String>()
        if (state.bacType == BacType.FREE_CANDIDATE) {
            autreReasons += "شهادة عدم العمل للطالب (مترشح حر)"
        }
        if (state.hasSalaryOrAnem) {
            autreReasons += "كشف الراتب أو شهادة منحة البطالة (ANEM)"
        }
        if (state.over28Years) {
            autreReasons += "مبرر السن (فوق 28 سنة)"
        }
        if (state.bornAbroadOrParent) {
            autreReasons += "شهادة الميلاد S12 أو وثيقة الميلاد بالخارج"
        }

        if (autreReasons.isNotEmpty()) {
            slots.add(
                ScholarshipDocumentSlot(
                    id = "autre_document",
                    titleAr = "وثائق إضافية (ملف متعدد الصفحات)",
                    subtitleAr = "اجمع في هذا الملف: ${autreReasons.joinToString(" + ")}",
                    slotLabelFr = "Autre document",
                    pdfFileName = "Autre_document.pdf"
                )
            )
        }

        return slots
    }

    private fun fatherIncomeSlot(profession: ParentProfession): ScholarshipDocumentSlot = when (profession) {
        ParentProfession.SALARIED -> ScholarshipDocumentSlot(
            id = "income_pere",
            titleAr = "كشف الراتب السنوي للأب",
            subtitleAr = "كشف مداخيل آخر سنة أو شهادة عمل + كشف الأجر السنوي",
            slotLabelFr = "Fiche de paie annuelle du père",
            pdfFileName = "Fiche_de_paie_annuelle_du_pere.pdf"
        )
        ParentProfession.MERCHANT_CRAFT -> ScholarshipDocumentSlot(
            id = "income_pere",
            titleAr = "تصريح C20 + مستخرج الجداول للأب",
            subtitleAr = "التصريح الجبائي السنوي C20 ومستخرج الجداول من مديرية الضرائب",
            slotLabelFr = "Extrait de rôle / C20 du père",
            pdfFileName = "Extrait_de_role_C20_pere.pdf"
        )
        ParentProfession.RETIRED -> ScholarshipDocumentSlot(
            id = "income_pere",
            titleAr = "كشف المعاش السنوي للأب (CNR)",
            subtitleAr = "شهادة المعاش السنوية المستخرجة من الصندوق الوطني للتقاعد",
            slotLabelFr = "Attestation de pension CNR du père",
            pdfFileName = "Pension_CNR_pere.pdf"
        )
        ParentProfession.UNEMPLOYED -> ScholarshipDocumentSlot(
            id = "income_pere",
            titleAr = "شهادة عدم العمل للأب",
            subtitleAr = "شهادة عدم الانتساب أو عدم العمل مستخرجة بالحاسوب",
            slotLabelFr = "Attestation de non-activité du père",
            pdfFileName = "Attestation_non_activite_du_pere.pdf"
        )
        ParentProfession.HIGHER_ED_STAFF -> ScholarshipDocumentSlot(
            id = "income_pere",
            titleAr = "شهادة عمل للأب (ONOU / MESRS)",
            subtitleAr = "شهادة عمل سارية المفعول من قطاع التعليم العالي أو الخدمات الجامعية",
            slotLabelFr = "Attestation de travail MESRS / ONOU (père)",
            pdfFileName = "Attestation_travail_MESRS_ONOU_pere.pdf"
        )
        ParentProfession.FARMER -> ScholarshipDocumentSlot(
            id = "income_pere",
            titleAr = "ملف الفلاح للأب (بطاقة + C20 + جداول)",
            subtitleAr = "بطاقة الفلاح مرفقة بتصريح C20 ومستخرج الجداول في ملف واحد",
            slotLabelFr = "Carte fellah + C20 (père)",
            pdfFileName = "Carte_fellah_C20_pere.pdf"
        )
        ParentProfession.ABROAD_RESIDENT -> ScholarshipDocumentSlot(
            id = "income_pere",
            titleAr = "تصريح الدخل القنصلي للأب",
            subtitleAr = "وثيقة إثبات المداخيل الصادرة أو المصادق عليها من القنصلية",
            slotLabelFr = "Déclaration consulaire des revenus (père)",
            pdfFileName = "Declaration_revenu_consulaire_pere.pdf"
        )
    }

    private fun motherIncomeSlot(profession: ParentProfession): ScholarshipDocumentSlot = when (profession) {
        ParentProfession.SALARIED -> ScholarshipDocumentSlot(
            id = "income_mere",
            titleAr = "كشف الراتب السنوي للأم",
            subtitleAr = "كشف مداخيل آخر سنة أو شهادة عمل + كشف الأجر السنوي",
            slotLabelFr = "Fiche de paie annuelle de la mère",
            pdfFileName = "Fiche_de_paie_annuelle_de_la_mere.pdf"
        )
        ParentProfession.MERCHANT_CRAFT -> ScholarshipDocumentSlot(
            id = "income_mere",
            titleAr = "تصريح C20 + مستخرج الجداول للأم",
            subtitleAr = "التصريح الجبائي السنوي C20 ومستخرج الجداول من مديرية الضرائب",
            slotLabelFr = "Extrait de rôle / C20 de la mère",
            pdfFileName = "Extrait_de_role_C20_mere.pdf"
        )
        ParentProfession.RETIRED -> ScholarshipDocumentSlot(
            id = "income_mere",
            titleAr = "كشف المعاش السنوي للأم (CNR)",
            subtitleAr = "شهادة المعاش السنوية المستخرجة من الصندوق الوطني للتقاعد",
            slotLabelFr = "Attestation de pension CNR de la mère",
            pdfFileName = "Pension_CNR_mere.pdf"
        )
        ParentProfession.UNEMPLOYED -> ScholarshipDocumentSlot(
            id = "income_mere",
            titleAr = "شهادة عدم العمل للأم (ماكثة بالبيت)",
            subtitleAr = "شهادة عدم الانتساب أو عدم العمل مستخرجة بالحاسوب",
            slotLabelFr = "Attestation de non-activité de la mère",
            pdfFileName = "Attestation_non_activite_de_la_mere.pdf"
        )
        ParentProfession.HIGHER_ED_STAFF -> ScholarshipDocumentSlot(
            id = "income_mere",
            titleAr = "شهادة عمل للأم (ONOU / MESRS)",
            subtitleAr = "شهادة عمل سارية المفعول من قطاع التعليم العالي أو الخدمات الجامعية",
            slotLabelFr = "Attestation de travail MESRS / ONOU (mère)",
            pdfFileName = "Attestation_travail_MESRS_ONOU_mere.pdf"
        )
        ParentProfession.FARMER -> ScholarshipDocumentSlot(
            id = "income_mere",
            titleAr = "ملف الفلاحة للأم (بطاقة + C20 + جداول)",
            subtitleAr = "بطاقة الفلاح مرفقة بتصريح C20 ومستخرج الجداول في ملف واحد",
            slotLabelFr = "Carte fellah + C20 (mère)",
            pdfFileName = "Carte_fellah_C20_mere.pdf"
        )
        ParentProfession.ABROAD_RESIDENT -> ScholarshipDocumentSlot(
            id = "income_mere",
            titleAr = "تصريح الدخل القنصلي للأم",
            subtitleAr = "وثيقة إثبات المداخيل الصادرة أو المصادق عليها من القنصلية",
            slotLabelFr = "Déclaration consulaire des revenus (mère)",
            pdfFileName = "Declaration_revenu_consulaire_mere.pdf"
        )
    }
}

/**
 * Local persistence for the Scholarship Assistant wizard answers, captured page image paths,
 * and generated PDF metadata. Uses app-private SharedPreferences & filesDir.
 */
object ScholarshipStore {
    private const val PREFS_NAME = "daraja_scholarship_assistant"
    private const val KEY_WIZARD_STATE = "wizard_state_json"
    private const val KEY_PAGES_MAP = "captured_pages_json"
    private const val KEY_GENERATED_PDFS = "generated_pdfs_json"
    private const val PAGES_DIR = "scholarship_pages"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveWizardState(context: Context, state: ScholarshipWizardState) {
        prefs(context).edit().putString(KEY_WIZARD_STATE, state.toJson()).apply()
    }

    fun loadWizardState(context: Context): ScholarshipWizardState =
        ScholarshipWizardState.fromJson(prefs(context).getString(KEY_WIZARD_STATE, null))

    fun slotPagesDir(context: Context, slotId: String): File =
        File(File(context.applicationContext.filesDir, PAGES_DIR), slotId.replace(Regex("[^a-zA-Z0-9_-]"), "_"))
            .apply { mkdirs() }

    fun savePagesMap(context: Context, pagesBySlot: Map<String, List<String>>) {
        val obj = JSONObject()
        pagesBySlot.forEach { (slotId, paths) ->
            val arr = JSONArray()
            paths.forEach { arr.put(it) }
            obj.put(slotId, arr)
        }
        prefs(context).edit().putString(KEY_PAGES_MAP, obj.toString()).apply()
    }

    fun loadPagesMap(context: Context): Map<String, List<String>> {
        val raw = prefs(context).getString(KEY_PAGES_MAP, null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val result = mutableMapOf<String, List<String>>()
            obj.keys().forEach { key ->
                val arr = obj.optJSONArray(key) ?: return@forEach
                val validPaths = buildList {
                    for (i in 0 until arr.length()) {
                        val p = arr.optString(i)
                        if (p.isNotBlank() && File(p).exists()) add(p)
                    }
                }
                if (validPaths.isNotEmpty()) result[key] = validPaths
            }
            result
        }.getOrDefault(emptyMap())
    }

    fun saveGeneratedPdfs(context: Context, pdfsBySlot: Map<String, GeneratedScholarshipPdf>) {
        val obj = JSONObject()
        pdfsBySlot.forEach { (slotId, pdf) ->
            obj.put(slotId, pdf.toJsonObject())
        }
        prefs(context).edit().putString(KEY_GENERATED_PDFS, obj.toString()).apply()
    }

    fun loadGeneratedPdfs(context: Context): Map<String, GeneratedScholarshipPdf> {
        val raw = prefs(context).getString(KEY_GENERATED_PDFS, null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val result = mutableMapOf<String, GeneratedScholarshipPdf>()
            obj.keys().forEach { key ->
                val itemObj = obj.optJSONObject(key) ?: return@forEach
                val item = GeneratedScholarshipPdf.fromJsonObject(itemObj)
                if (item.internalFilePath.isNotBlank() && File(item.internalFilePath).exists()) {
                    result[key] = item
                }
            }
            result
        }.getOrDefault(emptyMap())
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "0 KB"
        val kb = bytes / 1024.0
        return if (kb >= 1024.0) {
            String.format(java.util.Locale.US, "%.1f MB", kb / 1024.0)
        } else {
            "${kb.toInt().coerceAtLeast(1)} KB"
        }
    }
}
