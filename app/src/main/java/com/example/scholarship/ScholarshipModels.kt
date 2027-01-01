package com.example.scholarship

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Calendar

enum class BadgeTone(val lightFgHex: Long, val lightBgHex: Long, val darkFgHex: Long, val darkBgHex: Long) {
    STUDENT_EMERALD(0xFF1E7A50, 0xFFE3F5EC, 0xFF6ED4A0, 0xFF143526),
    INCOME_AMBER(0xFFB86A1F, 0xFFFBEFE2, 0xFFF6B975, 0xFF3A2816),
    TAX_TEAL(0xFF166E78, 0xFFE0F2F4, 0xFF6DD4DE, 0xFF133036),
    SOCIAL_BLUE(0xFF1D5FA8, 0xFFE5EFFB, 0xFF86BDF5, 0xFF152942),
    LEGAL_PURPLE(0xFF6B47A6, 0xFFEFE9F8, 0xFFC5B1F5, 0xFF2B1F42),
    ALERT_RED(0xFFB42318, 0xFFFEECEB, 0xFFF88C84, 0xFF3C1A1B)
}

enum class StudentType(val code: String, val labelAr: String, val subtitleAr: String) {
    NEW("new", "طالب جديد (بكالوريا جديدة)", "أول تسجيل جامعي وطلب منحة جديدة"),
    RETURNING("returning", "طالب قديم (تجديد / ماستر 1-2)", "تجديد المنحة أو التسجيل في الماستر"),
    TRANSFER("transfer", "تحويل جامعي لولاية أخرى", "تحويل ملف المنحة بعد تغيير الجامعة"),
    APPEAL("appeal", "طعن إلكتروني (Recours)", "تصحيح أو إعادة دراسة طلب مرفوض");

    companion object {
        fun fromCode(code: String?): StudentType = entries.firstOrNull { it.code == code } ?: NEW
    }
}

enum class BacMode(val code: String, val labelAr: String) {
    REGULAR("regular", "نظامي (متمدرس)"),
    FREE("free", "مترشح حر");

    companion object {
        fun fromCode(code: String?): BacMode = entries.firstOrNull { it.code == code } ?: REGULAR
    }
}

enum class ParentsStatus(
    val code: String,
    val labelAr: String,
    val isFatherAlive: Boolean,
    val isMotherAlive: Boolean
) {
    BOTH_ALIVE("both_alive", "على قيد الحياة ومتزوجان", true, true),
    DIVORCED("divorced", "مطلّقان", true, true),
    FATHER_DECEASED("father_deceased", "الأب متوفى", false, true),
    MOTHER_DECEASED("mother_deceased", "الأم متوفاة", true, false),
    BOTH_DECEASED("both_deceased", "الوالدان كلاهما متوفيان", false, false);

    companion object {
        fun fromCode(code: String?): ParentsStatus = entries.firstOrNull { it.code == code } ?: BOTH_ALIVE
    }
}

enum class Custodian(val code: String, val labelAr: String) {
    MOTHER("mother", "الأم الحاضنة"),
    FATHER("father", "الأب الحاضن");

    companion object {
        fun fromCode(code: String?): Custodian = entries.firstOrNull { it.code == code } ?: MOTHER
    }
}

enum class JobType(val code: String, val labelAr: String, val subtitleAr: String, val tone: BadgeTone) {
    SALARIED("salaried", "أجير / موظف", "كشف الراتب السنوي", BadgeTone.INCOME_AMBER),
    MERCHANT("merchant", "تاجر / حرفي / مهنة حرة", "تصريح C20 + مستخرج الجداول", BadgeTone.TAX_TEAL),
    RETIRED("retired", "متقاعد", "كشف المعاش السنوي CNR", BadgeTone.SOCIAL_BLUE),
    UNEMPLOYED("unemployed", "عاطل / ماكثة بالبيت", "شهادة عدم العمل بالحاسوب", BadgeTone.STUDENT_EMERALD),
    MESRS("mesrs", "عامل بالتعليم العالي", "شهادة عمل MESRS / ONOU", BadgeTone.LEGAL_PURPLE),
    FARMER("farmer", "فلاح", "بطاقة الفلاح + C20 + الجداول", BadgeTone.TAX_TEAL),
    ABROAD("abroad", "مقيم / عامل بالخارج", "تصريح الدخل القنصلي", BadgeTone.SOCIAL_BLUE),
    STUDENT("student", "طالب(ة) جامعي(ة) أيضاً", "شهادة التسجيل الجامعي", BadgeTone.STUDENT_EMERALD);

    companion object {
        val parentJobs: List<JobType> = listOf(SALARIED, MERCHANT, RETIRED, UNEMPLOYED, MESRS, FARMER, ABROAD)
        val spouseJobs: List<JobType> = listOf(STUDENT) + parentJobs
        fun fromCode(code: String?): JobType = entries.firstOrNull { it.code == code } ?: UNEMPLOYED
    }
}

enum class PdfSizePreset(
    val code: String,
    val labelAr: String,
    val maxBytes: Long,
    val ladder: List<Pair<Int, Int>>
) {
    ONE_MB(
        code = "1mb",
        labelAr = "1 MB (موصى به)",
        maxBytes = (0.95 * 1024 * 1024).toLong(),
        ladder = listOf(1240 to 74, 1080 to 62, 940 to 52, 820 to 42, 720 to 34, 620 to 28)
    ),
    TWO_MB(
        code = "2mb",
        labelAr = "2 MB (دقة أعلى)",
        maxBytes = (1.92 * 1024 * 1024).toLong(),
        ladder = listOf(1480 to 82, 1280 to 72, 1120 to 60, 960 to 50, 820 to 40, 700 to 32)
    );

    companion object {
        fun fromCode(code: String?): PdfSizePreset = entries.firstOrNull { it.code == code } ?: ONE_MB
    }
}

enum class ScholarshipStage(val code: String) {
    WIZARD("wizard"),
    BUILDER("builder"),
    DONE("done"),
    FAQ("faq"),
    GUIDE("guide");

    companion object {
        fun fromCode(code: String?): ScholarshipStage = when (code?.lowercase()) {
            "builder", "checklist" -> BUILDER
            "done", "ready" -> DONE
            "faq" -> FAQ
            "guide" -> GUIDE
            else -> WIZARD
        }
    }
}

data class ScholarshipWizardState(
    val studentType: StudentType = StudentType.NEW,
    val bacMode: BacMode = BacMode.REGULAR,
    val priorUniReg: Boolean = false,
    val over28: Boolean = false,
    val over28UserTouched: Boolean = false,
    val married: Boolean = false,
    val hasIncomeOrAnem: Boolean = false,
    val bornAbroad: Boolean = false,
    val spouseJob: JobType = JobType.UNEMPLOYED,
    val parentsStatus: ParentsStatus = ParentsStatus.BOTH_ALIVE,
    val custodian: Custodian = Custodian.MOTHER,
    val fatherJob: JobType = JobType.SALARIED,
    val motherJob: JobType = JobType.UNEMPLOYED,
    val pdfPreset: PdfSizePreset = PdfSizePreset.ONE_MB,
    val enhanceScan: Boolean = true,
    val currentStep: Int = 1,
    val stage: ScholarshipStage = ScholarshipStage.WIZARD
) {
    val totalSteps: Int
        get() = if (married || parentsStatus == ParentsStatus.BOTH_DECEASED) 3 else 4

    fun toJson(): String = JSONObject().apply {
        put("studentType", studentType.code)
        put("bacMode", bacMode.code)
        put("priorUniReg", priorUniReg)
        put("over28", over28)
        put("over28UserTouched", over28UserTouched)
        put("married", married)
        put("hasIncomeOrAnem", hasIncomeOrAnem)
        put("bornAbroad", bornAbroad)
        put("spouseJob", spouseJob.code)
        put("parentsStatus", parentsStatus.code)
        put("custodian", custodian.code)
        put("fatherJob", fatherJob.code)
        put("motherJob", motherJob.code)
        put("pdfPreset", pdfPreset.code)
        put("enhanceScan", enhanceScan)
        put("currentStep", currentStep.coerceIn(1, 4))
        put("stage", stage.code)
    }.toString()

    companion object {
        fun fromJson(raw: String?): ScholarshipWizardState {
            if (raw.isNullOrBlank()) return ScholarshipWizardState()
            return runCatching {
                val obj = JSONObject(raw)
                ScholarshipWizardState(
                    studentType = StudentType.fromCode(obj.optString("studentType")),
                    bacMode = BacMode.fromCode(obj.optString("bacMode")),
                    priorUniReg = obj.optBoolean("priorUniReg", false),
                    over28 = obj.optBoolean("over28", false),
                    over28UserTouched = obj.optBoolean("over28UserTouched", false),
                    married = obj.optBoolean("married", false),
                    hasIncomeOrAnem = obj.optBoolean("hasIncomeOrAnem", false),
                    bornAbroad = obj.optBoolean("bornAbroad", false),
                    spouseJob = JobType.fromCode(obj.optString("spouseJob", JobType.UNEMPLOYED.code)),
                    parentsStatus = ParentsStatus.fromCode(obj.optString("parentsStatus")),
                    custodian = Custodian.fromCode(obj.optString("custodian")),
                    fatherJob = JobType.fromCode(obj.optString("fatherJob", JobType.SALARIED.code)),
                    motherJob = JobType.fromCode(obj.optString("motherJob", JobType.UNEMPLOYED.code)),
                    pdfPreset = PdfSizePreset.fromCode(obj.optString("pdfPreset")),
                    enhanceScan = obj.optBoolean("enhanceScan", true),
                    currentStep = obj.optInt("currentStep", 1).coerceIn(1, 4),
                    stage = ScholarshipStage.fromCode(obj.optString("stage"))
                )
            }.getOrDefault(ScholarshipWizardState())
        }
    }
}

data class DocSourceHelp(
    val labelAr: String,
    val descriptionAr: String,
    val url: String? = null,
    val urlLabelAr: String? = null
)

data class DocItemSpec(
    val id: String,
    val titleAr: String,
    val subtitleAr: String,
    val required: Boolean,
    val tone: BadgeTone,
    val sourceHelp: DocSourceHelp
)

/**
 * Each bundle maps 1-to-1 to a single exported PDF file uploaded to one Eminha portal slot.
 */
data class DocPdfBundle(
    val id: String,
    val pdfFileName: String,
    val portalSlotLabel: String,
    val titleAr: String,
    val tone: BadgeTone,
    val required: Boolean,
    val items: List<DocItemSpec>
)

data class ScholarshipAlert(
    val titleAr: String,
    val bodyAr: String,
    val isDanger: Boolean
)

data class CapturedPage(
    val path: String,
    val enhanced: Boolean = false
) {
    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("path", path)
        put("enhanced", enhanced)
    }

    companion object {
        fun fromJsonObject(obj: JSONObject): CapturedPage = CapturedPage(
            path = obj.optString("path"),
            enhanced = obj.optBoolean("enhanced", false)
        )
    }
}

data class GeneratedScholarshipPdf(
    val bundleId: String,
    val titleAr: String,
    val slotLabelFr: String,
    val pdfFileName: String,
    val pageCount: Int,
    val fileSizeBytes: Long,
    val internalFilePath: String,
    val displayPath: String,
    val createdAtMs: Long,
    val exceededTarget: Boolean = false
) {
    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("bundleId", bundleId)
        put("titleAr", titleAr)
        put("slotLabelFr", slotLabelFr)
        put("pdfFileName", pdfFileName)
        put("pageCount", pageCount)
        put("fileSizeBytes", fileSizeBytes)
        put("internalFilePath", internalFilePath)
        put("displayPath", displayPath)
        put("createdAtMs", createdAtMs)
        put("exceededTarget", exceededTarget)
    }

    companion object {
        fun fromJsonObject(obj: JSONObject): GeneratedScholarshipPdf = GeneratedScholarshipPdf(
            bundleId = obj.optString("bundleId"),
            titleAr = obj.optString("titleAr"),
            slotLabelFr = obj.optString("slotLabelFr"),
            pdfFileName = obj.optString("pdfFileName"),
            pageCount = obj.optInt("pageCount", 1).coerceAtLeast(1),
            fileSizeBytes = obj.optLong("fileSizeBytes", 0L),
            internalFilePath = obj.optString("internalFilePath"),
            displayPath = obj.optString("displayPath"),
            createdAtMs = obj.optLong("createdAtMs", 0L),
            exceededTarget = obj.optBoolean("exceededTarget", false)
        )
    }
}

/**
 * Exact Eminha Scholarship rules engine extracted verbatim from `bourse-pdf.js`.
 */
object ScholarshipDocumentEngine {
    const val MAX_PAGES_PER_ITEM = 10
    const val MAX_TOTAL_PAGES = 45
    const val EMINHA_URL = "https://progres.mesrs.dz/eminha"
    const val EXPORT_FOLDER_DISPLAY = "Documents/Daraja/Dossier_Bourse"

    fun extraDocsBundle(): DocPdfBundle = DocPdfBundle(
        id = "extra_docs",
        pdfFileName = "Documents_supplementaires.pdf",
        portalSlotLabel = "Autre document (supplémentaire)",
        titleAr = "وثائق إضافية أو داعمة",
        tone = BadgeTone.SOCIAL_BLUE,
        required = false,
        items = listOf(
            DocItemSpec(
                id = "extra_docs_item",
                titleAr = "وثائق إضافية أو تكميلية",
                subtitleAr = "اختياري — أي وثيقة داعمة طلبها منك مكتب المنح أو الطعون",
                required = false,
                tone = BadgeTone.SOCIAL_BLUE,
                sourceHelp = DocSourceHelp(
                    labelAr = "اختياري حسب حالتك",
                    descriptionAr = "استخدم هذا الملف إذا طلب منك موقع منحتي أو مصلحة المنح أي وثيقة إضافية غير مذكورة في القائمة الأساسية."
                )
            )
        )
    )

    fun isStudentOver28(birthDateRaw: String?): Boolean? {
        if (birthDateRaw.isNullOrBlank()) return null
        val match = Regex("(\\d{4})[-/](\\d{1,2})[-/](\\d{1,2})").find(birthDateRaw)
            ?: Regex("(\\d{1,2})[-/](\\d{1,2})[-/](\\d{4})").find(birthDateRaw)?.let { m ->
                val y = m.groupValues[3].toIntOrNull() ?: return null
                val mo = m.groupValues[2].toIntOrNull() ?: return null
                val d = m.groupValues[1].toIntOrNull() ?: return null
                return computeOver28(y, mo, d)
            }
            ?: return null
        val y = match.groupValues[1].toIntOrNull() ?: return null
        val mo = match.groupValues[2].toIntOrNull() ?: return null
        val d = match.groupValues[3].toIntOrNull() ?: return null
        return computeOver28(y, mo, d)
    }

    private fun computeOver28(year: Int, month: Int, day: Int): Boolean {
        if (year !in 1950..2020) return false
        val now = Calendar.getInstance()
        var age = now.get(Calendar.YEAR) - year
        val curMonth = now.get(Calendar.MONTH) + 1
        val curDay = now.get(Calendar.DAY_OF_MONTH)
        if (curMonth < month || (curMonth == month && curDay < day)) age--
        return age > 28
    }

    fun buildAlerts(state: ScholarshipWizardState): List<ScholarshipAlert> = buildList {
        if (state.hasIncomeOrAnem) {
            add(
                ScholarshipAlert(
                    titleAr = "تنبيه: تعارض مع العمل أو منحة البطالة",
                    bodyAr = "يُمنع الجمع بين المنحة ومنصب عمل (CNAS/CASNOS) أو منحة البطالة (ANEM).",
                    isDanger = true
                )
            )
        }
        if (state.over28) {
            add(
                ScholarshipAlert(
                    titleAr = "السن فوق 28 سنة",
                    bodyAr = "تمت إضافة شهادة عدم العمل وعدم الانتساب للطالب ضمن ملفك.",
                    isDanger = false
                )
            )
        }
    }

    fun buildBundles(state: ScholarshipWizardState): List<DocPdfBundle> {
        val bundles = mutableListOf<DocPdfBundle>()

        // A. Base Student Bundle (merged into ONE PDF)
        val baseItems = mutableListOf<DocItemSpec>()
        when (state.studentType) {
            StudentType.NEW -> {
                baseItems += itemCcp(required = true)
                baseItems += itemEnrolCert(required = true)
                baseItems += itemBacNotes(required = true)
                if (state.bacMode == BacMode.FREE) {
                    baseItems += itemCnasFree()
                    baseItems += itemCasnosFree()
                    if (state.priorUniReg) {
                        baseItems += DocItemSpec(
                            id = "bourse_stop",
                            titleAr = "شهادة توقيف المنحة السابقة",
                            subtitleAr = "إثبات عدم الاستفادة حالياً من منحة تسجيل جامعي سابق",
                            required = true,
                            tone = BadgeTone.LEGAL_PURPLE,
                            sourceHelp = DocSourceHelp(
                                labelAr = "مديرية الخدمات الجامعية (DOU)",
                                descriptionAr = "تُستخرج من مصلحة المنح بالجامعة أو مديرية الخدمات الجامعية السابقة."
                            )
                        )
                    }
                    baseItems += DocItemSpec(
                        id = "free_honor",
                        titleAr = "تصريح شرفي بعدم العمل",
                        subtitleAr = "اختياري — يُدعم به ملف المترشح الحر عند الطلب",
                        required = false,
                        tone = BadgeTone.STUDENT_EMERALD,
                        sourceHelp = DocSourceHelp(
                            labelAr = "البلدية أو نموذج جاهز",
                            descriptionAr = "تصريح شرفي يوقّعه الطالب ويُصادق عليه بالبلدية عند الاقتضاء."
                        )
                    )
                }
            }
            StudentType.RETURNING -> {
                baseItems += itemEnrolCert(required = true)
                baseItems += DocItemSpec(
                    id = "prev_success",
                    titleAr = "كشف نقاط النجاح للسنة الماضية",
                    subtitleAr = "إثبات الانتقال أو النجاح للموسم الجامعي الجديد",
                    required = true,
                    tone = BadgeTone.STUDENT_EMERALD,
                    sourceHelp = DocSourceHelp(
                        labelAr = "تطبيق درجة / إدارة الكلية",
                        descriptionAr = "يمكنك تصديره مباشرة من قسم تسجيلاتي داخل تطبيق درجة أو سحبه من الكلية."
                    )
                )
                baseItems += itemCcp(required = false)
                baseItems += itemBacNotes(required = false)
            }
            StudentType.TRANSFER -> {
                baseItems += itemCcp(required = true)
                baseItems += itemEnrolCert(required = true)
                baseItems += DocItemSpec(
                    id = "transfer_req",
                    titleAr = "مقرر التحويل الجامعي",
                    subtitleAr = "وثيقة الموافقة الرسمية على التحويل لولاية أخرى",
                    required = true,
                    tone = BadgeTone.LEGAL_PURPLE,
                    sourceHelp = DocSourceHelp(
                        labelAr = "إدارة الجامعة / PROGRES",
                        descriptionAr = "تُستخرج من حساب الطالب أو مصلحة البيداغوجيا بالجامعة المستقبلة."
                    )
                )
                baseItems += itemBacNotes(required = false)
            }
            StudentType.APPEAL -> {
                baseItems += DocItemSpec(
                    id = "appeal_reason",
                    titleAr = "الوثيقة المصححة / تبرير الطعن",
                    subtitleAr = "الوثيقة المطلوبة في سبب الرفض (Motif de rejet)",
                    required = true,
                    tone = BadgeTone.ALERT_RED,
                    sourceHelp = DocSourceHelp(
                        labelAr = "راجع سبب الرفض في منحتي",
                        descriptionAr = "اقرأ Motif de rejet في منصة منحتي وأرفق النسخة المصححة الواضحة هنا."
                    )
                )
                baseItems += itemCcp(required = false)
                baseItems += itemBacNotes(required = false)
            }
        }

        if (state.over28) {
            if (baseItems.none { it.id == "cnas_free" }) {
                baseItems += DocItemSpec(
                    id = "student_cnas",
                    titleAr = "شهادة عدم الانتساب CNAS (للطالب)",
                    subtitleAr = "مطلوبة لأن السن فوق 28 سنة",
                    required = true,
                    tone = BadgeTone.SOCIAL_BLUE,
                    sourceHelp = DocSourceHelp(
                        labelAr = "بوابة الهناء CNAS",
                        descriptionAr = "استخرجها إلكترونياً برقم التسجيل عبر منصة الهناء.",
                        url = ScholarshipContentData.URL_CNAS,
                        urlLabelAr = "فتح بوابة الهناء (CNAS)"
                    )
                )
            }
            baseItems += DocItemSpec(
                id = "student_nonwork",
                titleAr = "شهادة عدم العمل للطالب",
                subtitleAr = "مطبوعة بالحاسوب من البلدية (السن فوق 28 سنة)",
                required = true,
                tone = BadgeTone.STUDENT_EMERALD,
                sourceHelp = DocSourceHelp(
                    labelAr = "البلدية",
                    descriptionAr = "تُطلب من مصلحة الحالة المدنية أو الإدارة المحلية بمقر السكن."
                )
            )
        }

        if (state.bornAbroad) {
            baseItems += DocItemSpec(
                id = "nationality",
                titleAr = "شهادة الجنسية / الميلاد S12",
                subtitleAr = "مطلوبة عند الميلاد بالخارج للطالب أو أحد الوالدين",
                required = true,
                tone = BadgeTone.LEGAL_PURPLE,
                sourceHelp = DocSourceHelp(
                    labelAr = "المحكمة / الحالة المدنية",
                    descriptionAr = "تُستخرج من المحكمة (شهادة الجنسية) أو موقع وزارة الداخلية.",
                    url = ScholarshipContentData.URL_ETAT_CIVIL,
                    urlLabelAr = "فتح بوابة الحالة المدنية"
                )
            )
        }

        bundles += if (state.studentType == StudentType.APPEAL) {
            DocPdfBundle(
                id = "base_student",
                pdfFileName = "Document_corrige_Recours.pdf",
                portalSlotLabel = "Document corrigé (Recours E-MINHA)",
                titleAr = "ملف الطعن والتصحيح (مدمج في PDF واحد)",
                tone = BadgeTone.ALERT_RED,
                required = true,
                items = baseItems
            )
        } else {
            DocPdfBundle(
                id = "base_student",
                pdfFileName = "Autre_document.pdf",
                portalSlotLabel = "Autre document",
                titleAr = "الملف الأساسي للطالب (مدمج في PDF واحد)",
                tone = BadgeTone.STUDENT_EMERALD,
                required = true,
                items = baseItems
            )
        }

        // B. Family / Parent / Spouse Documents (each as a SEPARATE PDF)
        when {
            state.married -> {
                bundles += legalDocBundle(
                    id = "acte_mariage",
                    fileName = "Acte_de_mariage.pdf",
                    slotLabel = "Acte de mariage",
                    titleAr = "شهادة الزواج"
                )
                bundles += jobBundlesForRole("spouse", state.spouseJob)
            }
            state.parentsStatus == ParentsStatus.BOTH_DECEASED -> {
                bundles += legalDocBundle(
                    id = "deces_pere",
                    fileName = "Acte_de_deces_du_pere.pdf",
                    slotLabel = "Acte de décès du père",
                    titleAr = "شهادة وفاة الأب"
                )
                bundles += legalDocBundle(
                    id = "deces_mere",
                    fileName = "Acte_de_deces_de_la_mere.pdf",
                    slotLabel = "Acte de décès de la mère",
                    titleAr = "شهادة وفاة الأم"
                )
            }
            state.parentsStatus == ParentsStatus.DIVORCED -> {
                bundles += legalDocBundle(
                    id = "jugement_divorce",
                    fileName = "Copie_de_jugement.pdf",
                    slotLabel = "Copie de jugement",
                    titleAr = "حكم الطلاق"
                )
                if (state.custodian == Custodian.FATHER) {
                    bundles += jobBundlesForRole("father", state.fatherJob)
                } else {
                    bundles += jobBundlesForRole("mother", state.motherJob)
                }
            }
            state.parentsStatus == ParentsStatus.FATHER_DECEASED -> {
                bundles += legalDocBundle(
                    id = "deces_pere",
                    fileName = "Acte_de_deces_du_pere.pdf",
                    slotLabel = "Acte de décès du père",
                    titleAr = "شهادة وفاة الأب"
                )
                bundles += jobBundlesForRole("mother", state.motherJob)
            }
            state.parentsStatus == ParentsStatus.MOTHER_DECEASED -> {
                bundles += legalDocBundle(
                    id = "deces_mere",
                    fileName = "Acte_de_deces_de_la_mere.pdf",
                    slotLabel = "Acte de décès de la mère",
                    titleAr = "شهادة وفاة الأم"
                )
                bundles += jobBundlesForRole("father", state.fatherJob)
            }
            else -> {
                // Special MESRS rule: if EITHER parent is MESRS/ONOU staff, emit ONLY ONE shared attestation
                if (state.fatherJob == JobType.MESRS || state.motherJob == JobType.MESRS) {
                    bundles += DocPdfBundle(
                        id = "mesrs_parent_shared",
                        pdfFileName = "Attestation_de_travail_de_l_un_des_parents.pdf",
                        portalSlotLabel = "Attestation de travail de l'un des parents",
                        titleAr = "شهادة عمل أحد الوالدين (MESRS / ONOU)",
                        tone = BadgeTone.LEGAL_PURPLE,
                        required = true,
                        items = listOf(
                            DocItemSpec(
                                id = "mesrs_shared_item",
                                titleAr = "شهادة عمل قطاع التعليم العالي / الخدمات الجامعية",
                                subtitleAr = "تعفي أبناء القطاع من سقف الدخل ومن بقية وثائق دخل الوالدين",
                                required = true,
                                tone = BadgeTone.LEGAL_PURPLE,
                                sourceHelp = DocSourceHelp(
                                    labelAr = "مصلحة المستخدمين (MESRS / ONOU)",
                                    descriptionAr = "تُستخرج من الجامعة أو الإقامة الجامعية أو الوزارة التي يعمل بها الوالد(ة)."
                                )
                            )
                        )
                    )
                } else {
                    bundles += jobBundlesForRole("father", state.fatherJob)
                    bundles += jobBundlesForRole("mother", state.motherJob)
                }
            }
        }

        return bundles
    }

    private fun jobBundlesForRole(role: String, job: JobType): List<DocPdfBundle> {
        val (suffix, ofLabel, roleAr) = when (role) {
            "father" -> Triple("du_pere", "du père", "الأب")
            "mother" -> Triple("de_la_mere", "de la mère", "الأم")
            else -> Triple("du_conjoint", "du conjoint", "الزوج(ة)")
        }

        return when (job) {
            JobType.SALARIED -> listOf(
                DocPdfBundle(
                    id = "job_${role}_salaried",
                    pdfFileName = "Fiche_de_paie_annuelle_$suffix.pdf",
                    portalSlotLabel = "Fiche de paie annuelle $ofLabel",
                    titleAr = "كشف الراتب السنوي — $roleAr",
                    tone = BadgeTone.INCOME_AMBER,
                    required = true,
                    items = listOf(
                        DocItemSpec(
                            id = "${role}_fiche_paie",
                            titleAr = "كشف الراتب السنوي (Emoluments) $roleAr",
                            subtitleAr = "صادر عن المستخدم أو المؤسسة لآخر 12 شهراً",
                            required = true,
                            tone = BadgeTone.INCOME_AMBER,
                            sourceHelp = DocSourceHelp(
                                labelAr = "مصلحة الأجور والمستخدمين",
                                descriptionAr = "اطلب كشف الراتب السنوي (Relevé des émoluments) وليس الشهري فقط."
                            )
                        )
                    )
                )
            )
            JobType.MERCHANT -> listOf(
                DocPdfBundle(
                    id = "job_${role}_c20",
                    pdfFileName = "Attestation_de_revenus_${suffix}_C20.pdf",
                    portalSlotLabel = "Attestation de revenus $ofLabel (C20)",
                    titleAr = "تصريح المداخيل C20 — $roleAr",
                    tone = BadgeTone.TAX_TEAL,
                    required = true,
                    items = listOf(
                        DocItemSpec(
                            id = "${role}_c20",
                            titleAr = "شهادة المداخيل C20 ($roleAr)",
                            subtitleAr = "آخر سنة مالية مؤشّر عليها من الضرائب",
                            required = true,
                            tone = BadgeTone.TAX_TEAL,
                            sourceHelp = DocSourceHelp(
                                labelAr = "مديرية الضرائب / جبايتك",
                                descriptionAr = "تُستخرج من قباضة الضرائب أو عبر بوابة جبايتك الرقمية.",
                                url = ScholarshipContentData.URL_JIBAYATIC,
                                urlLabelAr = "فتح بوابة جبايتك (DGI)"
                            )
                        )
                    )
                ),
                DocPdfBundle(
                    id = "job_${role}_role",
                    pdfFileName = "Extrait_de_role_$suffix.pdf",
                    portalSlotLabel = "Extrait de rôle $ofLabel",
                    titleAr = "مستخرج الجداول — $roleAr",
                    tone = BadgeTone.TAX_TEAL,
                    required = true,
                    items = listOf(
                        DocItemSpec(
                            id = "${role}_extrait_role",
                            titleAr = "مستخرج الجداول (Extrait de rôle) $roleAr",
                            subtitleAr = "صادر عن قباضة الضرائب",
                            required = true,
                            tone = BadgeTone.TAX_TEAL,
                            sourceHelp = DocSourceHelp(
                                labelAr = "قباضة الضرائب / جبايتك",
                                descriptionAr = "يُستخرج من مصالح الضرائب أو إلكترونياً عبر جبايتك.",
                                url = ScholarshipContentData.URL_JIBAYATIC,
                                urlLabelAr = "فتح بوابة جبايتك (DGI)"
                            )
                        )
                    )
                ),
                DocPdfBundle(
                    id = "job_${role}_rc",
                    pdfFileName = "Registre_commerce_ou_artisan_$suffix.pdf",
                    portalSlotLabel = "Registre de commerce ou carte d'artisan $ofLabel",
                    titleAr = "السجل التجاري / بطاقة الحرفي — $roleAr (اختياري)",
                    tone = BadgeTone.TAX_TEAL,
                    required = false,
                    items = listOf(
                        DocItemSpec(
                            id = "${role}_rc",
                            titleAr = "السجل التجاري أو بطاقة الحرفي ($roleAr)",
                            subtitleAr = "اختياري — يدعم ملف المهن الحرة والتجار",
                            required = false,
                            tone = BadgeTone.TAX_TEAL,
                            sourceHelp = DocSourceHelp(
                                labelAr = "المركز الوطني للسجل التجاري / غرفة الحرف",
                                descriptionAr = "صورة واضحة من السجل التجاري أو بطاقة الحرفي سارية المفعول."
                            )
                        )
                    )
                )
            )
            JobType.RETIRED -> listOf(
                DocPdfBundle(
                    id = "job_${role}_cnr",
                    pdfFileName = "Extrait_releve_revenus_annuel_CNR_$suffix.pdf",
                    portalSlotLabel = "Extrait de relevé de revenus annuel (CNR) $ofLabel",
                    titleAr = "كشف المعاش السنوي CNR — $roleAr",
                    tone = BadgeTone.SOCIAL_BLUE,
                    required = true,
                    items = listOf(
                        DocItemSpec(
                            id = "${role}_cnr",
                            titleAr = "كشف المعاش السنوي (CNR) $roleAr",
                            subtitleAr = "آخر شهادة دخل سنوي للمتقاعد",
                            required = true,
                            tone = BadgeTone.SOCIAL_BLUE,
                            sourceHelp = DocSourceHelp(
                                labelAr = "الصندوق الوطني للتقاعد (CNR / RetraiteDZ)",
                                descriptionAr = "يمكن تحميلها مباشرة عبر موقع CNR أو وكالة التقاعد.",
                                url = ScholarshipContentData.URL_CNR,
                                urlLabelAr = "فتح موقع التقاعد (CNR)"
                            )
                        )
                    )
                )
            )
            JobType.UNEMPLOYED -> listOf(
                DocPdfBundle(
                    id = "job_${role}_nonwork",
                    pdfFileName = "Attestation_non_activite_$suffix.pdf",
                    portalSlotLabel = "Attestation non activité $ofLabel",
                    titleAr = "شهادة عدم العمل — $roleAr",
                    tone = BadgeTone.STUDENT_EMERALD,
                    required = true,
                    items = listOf(
                        DocItemSpec(
                            id = "${role}_nonwork",
                            titleAr = "شهادة عدم العمل مطبوعة بالحاسوب ($roleAr)",
                            subtitleAr = "مطبوعة بالحاسوب من البلدية (تُرفض المكتوبة بخط اليد)",
                            required = true,
                            tone = BadgeTone.STUDENT_EMERALD,
                            sourceHelp = DocSourceHelp(
                                labelAr = "البلدية",
                                descriptionAr = "تأكد أن الشهادة مطبوعة بالحاسوب ومختومة حديثاً."
                            )
                        )
                    )
                ),
                DocPdfBundle(
                    id = "job_${role}_nonaff",
                    pdfFileName = "Attestation_non_affiliation_$suffix.pdf",
                    portalSlotLabel = "Attestation de non-affiliation $ofLabel",
                    titleAr = "شهادة عدم الانتساب — $roleAr (اختياري)",
                    tone = BadgeTone.SOCIAL_BLUE,
                    required = false,
                    items = listOf(
                        DocItemSpec(
                            id = "${role}_nonaff",
                            titleAr = "شهادة عدم الانتساب CNAS/CASNOS ($roleAr)",
                            subtitleAr = "اختياري — تُنصح إضافتها لتعزيز الملف وتفادي الرفض",
                            required = false,
                            tone = BadgeTone.SOCIAL_BLUE,
                            sourceHelp = DocSourceHelp(
                                labelAr = "منصة الهناء CNAS / ضمانكم CASNOS",
                                descriptionAr = "استخرجها إلكترونياً خلال ثوانٍ.",
                                url = ScholarshipContentData.URL_CNAS,
                                urlLabelAr = "فتح بوابة الهناء (CNAS)"
                            )
                        )
                    )
                )
            )
            JobType.MESRS -> {
                val fileName = if (role == "spouse") {
                    "Attestation_de_travail_conjoint_MESRS.pdf"
                } else {
                    "Attestation_de_travail_de_l_un_des_parents.pdf"
                }
                val slotLabel = if (role == "spouse") {
                    "Attestation de travail du conjoint (MESRS / ONOU)"
                } else {
                    "Attestation de travail de l'un des parents"
                }
                listOf(
                    DocPdfBundle(
                        id = "job_${role}_mesrs",
                        pdfFileName = fileName,
                        portalSlotLabel = slotLabel,
                        titleAr = "شهادة عمل MESRS / ONOU — $roleAr",
                        tone = BadgeTone.LEGAL_PURPLE,
                        required = true,
                        items = listOf(
                            DocItemSpec(
                                id = "${role}_mesrs",
                                titleAr = "شهادة عمل بالتعليم العالي ($roleAr)",
                                subtitleAr = "تثبت العمل بقطاع MESRS أو ONOU",
                                required = true,
                                tone = BadgeTone.LEGAL_PURPLE,
                                sourceHelp = DocSourceHelp(
                                    labelAr = "مصلحة المستخدمين بالجامعة / الديوان",
                                    descriptionAr = "اطلب شهادة عمل رسمية حديثة ومختومة."
                                )
                            )
                        )
                    )
                )
            }
            JobType.FARMER -> listOf(
                DocPdfBundle(
                    id = "job_${role}_fellah",
                    pdfFileName = "Attestation_de_revenus_fellah_$suffix.pdf",
                    portalSlotLabel = "Attestation de revenus fellah $ofLabel",
                    titleAr = "ملف الفلاح ($roleAr) — بطاقة + C20",
                    tone = BadgeTone.TAX_TEAL,
                    required = true,
                    items = listOf(
                        DocItemSpec(
                            id = "${role}_farmer_card",
                            titleAr = "بطاقة الفلاح ($roleAr)",
                            subtitleAr = "وجهي البطاقة واضحين",
                            required = true,
                            tone = BadgeTone.TAX_TEAL,
                            sourceHelp = DocSourceHelp(
                                labelAr = "الغرفة الفلاحية",
                                descriptionAr = "صوّر الوجهين الأمامي والخلفي لبطاقة الفلاح."
                            )
                        ),
                        DocItemSpec(
                            id = "${role}_farmer_c20",
                            titleAr = "تصريح المداخيل C20 للفلاح ($roleAr)",
                            subtitleAr = "مستخرج من مديرية الضرائب",
                            required = true,
                            tone = BadgeTone.TAX_TEAL,
                            sourceHelp = DocSourceHelp(
                                labelAr = "مديرية الضرائب / جبايتك",
                                descriptionAr = "تُستخرج من مصالح الضرائب أو بوابة جبايتك.",
                                url = ScholarshipContentData.URL_JIBAYATIC,
                                urlLabelAr = "فتح بوابة جبايتك (DGI)"
                            )
                        )
                    )
                ),
                DocPdfBundle(
                    id = "job_${role}_role",
                    pdfFileName = "Extrait_de_role_$suffix.pdf",
                    portalSlotLabel = "Extrait de rôle $ofLabel",
                    titleAr = "مستخرج الجداول — $roleAr",
                    tone = BadgeTone.TAX_TEAL,
                    required = true,
                    items = listOf(
                        DocItemSpec(
                            id = "${role}_farmer_role",
                            titleAr = "مستخرج الجداول (Extrait de rôle) $roleAr",
                            subtitleAr = "صادر عن قباضة الضرائب",
                            required = true,
                            tone = BadgeTone.TAX_TEAL,
                            sourceHelp = DocSourceHelp(
                                labelAr = "قباضة الضرائب / جبايتك",
                                descriptionAr = "تُستخرج من مصالح الضرائب أو بوابة جبايتك.",
                                url = ScholarshipContentData.URL_JIBAYATIC,
                                urlLabelAr = "فتح بوابة جبايتك (DGI)"
                            )
                        )
                    )
                )
            )
            JobType.ABROAD -> listOf(
                DocPdfBundle(
                    id = "job_${role}_abroad",
                    pdfFileName = "Declaration_revenus_etranger_$suffix.pdf",
                    portalSlotLabel = "Déclaration des revenus à l'étranger $ofLabel",
                    titleAr = "تصريح الدخل بالخارج — $roleAr",
                    tone = BadgeTone.SOCIAL_BLUE,
                    required = true,
                    items = listOf(
                        DocItemSpec(
                            id = "${role}_abroad_rev",
                            titleAr = "تصريح الدخل القنصلي / كشف الأجر بالخارج",
                            subtitleAr = "مطلوب — موثّق أو مترجم عند الحاجة",
                            required = true,
                            tone = BadgeTone.SOCIAL_BLUE,
                            sourceHelp = DocSourceHelp(
                                labelAr = "القنصلية الجزائرية بالخارج",
                                descriptionAr = "صادر أو مصادق عليه من القنصلية بمقر الإقامة."
                            )
                        ),
                        DocItemSpec(
                            id = "${role}_abroad_res",
                            titleAr = "بطاقة الإقامة / القنصلية بالخارج",
                            subtitleAr = "اختياري — تُرفق مع تصريح الدخل في نفس PDF",
                            required = false,
                            tone = BadgeTone.SOCIAL_BLUE,
                            sourceHelp = DocSourceHelp(
                                labelAr = "القنصلية الجزائرية بالخارج",
                                descriptionAr = "صورة من بطاقة التسجيل القنصلي أو الإقامة."
                            )
                        )
                    )
                )
            )
            JobType.STUDENT -> listOf(
                DocPdfBundle(
                    id = "job_spouse_student",
                    pdfFileName = "Certificat_inscription_du_conjoint.pdf",
                    portalSlotLabel = "Certificat d'inscription du conjoint",
                    titleAr = "شهادة التسجيل الجامعي للزوج(ة)",
                    tone = BadgeTone.STUDENT_EMERALD,
                    required = true,
                    items = listOf(
                        DocItemSpec(
                            id = "spouse_student_cert",
                            titleAr = "شهادة مدرسية / تسجيل جامعي للزوج(ة)",
                            subtitleAr = "للموسم الجامعي الحالي",
                            required = true,
                            tone = BadgeTone.STUDENT_EMERALD,
                            sourceHelp = DocSourceHelp(
                                labelAr = "الجامعة / تطبيق درجة",
                                descriptionAr = "تُستخرج من منصة PROGRES أو إدارة الكلية."
                            )
                        )
                    )
                )
            )
        }
    }

    private fun legalDocBundle(
        id: String,
        fileName: String,
        slotLabel: String,
        titleAr: String
    ): DocPdfBundle = DocPdfBundle(
        id = id,
        pdfFileName = fileName,
        portalSlotLabel = slotLabel,
        titleAr = titleAr,
        tone = BadgeTone.LEGAL_PURPLE,
        required = true,
        items = listOf(
            DocItemSpec(
                id = "${id}_item",
                titleAr = titleAr,
                subtitleAr = "نسخة رسمية واضحة وسارية المفعول",
                required = true,
                tone = BadgeTone.LEGAL_PURPLE,
                sourceHelp = DocSourceHelp(
                    labelAr = "بوابة الحالة المدنية / البلدية",
                    descriptionAr = "يمكن استخراج شهادات الزواج والوفاة عبر البوابة الوطنية للحالة المدنية.",
                    url = ScholarshipContentData.URL_ETAT_CIVIL,
                    urlLabelAr = "فتح بوابة الحالة المدنية"
                )
            )
        )
    )

    private fun itemCcp(required: Boolean) = DocItemSpec(
        id = "ccp",
        titleAr = "صك بريدي مشطوب (CCP) باسم الطالب شخصياً",
        subtitleAr = if (required) "إجباري — يجب أن يكون الحساب باسم الطالب نفسه" else "اختياري — يُنصح بإرفاقه",
        required = required,
        tone = BadgeTone.INCOME_AMBER,
        sourceHelp = DocSourceHelp(
            labelAr = "بريد الجزائر (CCPNet)",
            descriptionAr = "صك مشطوب أو كشف الهوية البريدية (RIP) باسم الطالب شخصياً.",
            url = ScholarshipContentData.URL_CCP,
            urlLabelAr = "فتح موقع بريد الجزائر"
        )
    )

    private fun itemEnrolCert(required: Boolean) = DocItemSpec(
        id = "enrol_cert",
        titleAr = "شهادة التسجيل الجامعي",
        subtitleAr = "للموسم الجامعي الحالي من PROGRES / الجامعة",
        required = required,
        tone = BadgeTone.STUDENT_EMERALD,
        sourceHelp = DocSourceHelp(
            labelAr = "الجامعة / PROGRES",
            descriptionAr = "شهادة التسجيل الممضاة أو النسخة الرقمية من المنصة."
        )
    )

    private fun itemBacNotes(required: Boolean) = DocItemSpec(
        id = "bac_notes",
        titleAr = "كشف نقاط البكالوريا",
        subtitleAr = if (required) "صورة واضحة لكشف نقاط البكالوريا الأصلي" else "اختياري عند التجديد",
        required = required,
        tone = BadgeTone.STUDENT_EMERALD,
        sourceHelp = DocSourceHelp(
            labelAr = "كشف البكالوريا الأصلي",
            descriptionAr = "التقط صورة كاملة ومقروءة لجميع الأرقام والختم."
        )
    )

    private fun itemCnasFree() = DocItemSpec(
        id = "cnas_free",
        titleAr = "شهادة عدم الانتساب CNAS (مترشح حر)",
        subtitleAr = "تثبت عدم وجود عمل مأجور للطالب الحر",
        required = true,
        tone = BadgeTone.SOCIAL_BLUE,
        sourceHelp = DocSourceHelp(
            labelAr = "بوابة الهناء CNAS",
            descriptionAr = "تُستخرج إلكترونياً مباشرة عبر بوابة الهناء.",
            url = ScholarshipContentData.URL_CNAS,
            urlLabelAr = "فتح بوابة الهناء (CNAS)"
        )
    )

    private fun itemCasnosFree() = DocItemSpec(
        id = "casnos_free",
        titleAr = "شهادة عدم الانتساب CASNOS (مترشح حر)",
        subtitleAr = "تثبت عدم وجود نشاط حر أو تجاري للطالب",
        required = true,
        tone = BadgeTone.SOCIAL_BLUE,
        sourceHelp = DocSourceHelp(
            labelAr = "منصة ضمانكم CASNOS",
            descriptionAr = "استخرج شهادة عدم الانتساب عبر الإنترنت مجاناً.",
            url = ScholarshipContentData.URL_CASNOS,
            urlLabelAr = "فتح منصة ضمانكم (CASNOS)"
        )
    )
}

object ScholarshipStore {
    private const val PREFS_NAME = "daraja_scholarship_assistant"
    private const val KEY_WIZARD_STATE = "wizard_state_v2_json"
    private const val KEY_ITEM_PAGES = "item_pages_v2_json"
    private const val KEY_GENERATED_PDFS = "generated_pdfs_v2_json"
    private const val PAGES_DIR = "scholarship_pages_v2"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveWizardState(context: Context, state: ScholarshipWizardState) {
        prefs(context).edit().putString(KEY_WIZARD_STATE, state.toJson()).apply()
    }

    fun loadWizardState(context: Context): ScholarshipWizardState =
        ScholarshipWizardState.fromJson(prefs(context).getString(KEY_WIZARD_STATE, null))

    fun itemPagesDir(context: Context, itemId: String): File =
        File(File(context.applicationContext.filesDir, PAGES_DIR), itemId.replace(Regex("[^a-zA-Z0-9_-]"), "_"))
            .apply { mkdirs() }

    fun saveItemPages(context: Context, pagesByItem: Map<String, List<CapturedPage>>) {
        val obj = JSONObject()
        pagesByItem.forEach { (itemId, pages) ->
            val arr = JSONArray()
            pages.forEach { arr.put(it.toJsonObject()) }
            obj.put(itemId, arr)
        }
        prefs(context).edit().putString(KEY_ITEM_PAGES, obj.toString()).apply()
    }

    fun loadItemPages(context: Context): Map<String, List<CapturedPage>> {
        val raw = prefs(context).getString(KEY_ITEM_PAGES, null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val result = mutableMapOf<String, List<CapturedPage>>()
            obj.keys().forEach { key ->
                val arr = obj.optJSONArray(key) ?: return@forEach
                val valid = buildList {
                    for (i in 0 until arr.length()) {
                        val pageObj = arr.optJSONObject(i) ?: continue
                        val page = CapturedPage.fromJsonObject(pageObj)
                        if (page.path.isNotBlank() && File(page.path).exists()) add(page)
                    }
                }
                if (valid.isNotEmpty()) result[key] = valid
            }
            result
        }.getOrDefault(emptyMap())
    }

    fun saveGeneratedPdfs(context: Context, pdfsByBundle: Map<String, GeneratedScholarshipPdf>) {
        val obj = JSONObject()
        pdfsByBundle.forEach { (id, pdf) -> obj.put(id, pdf.toJsonObject()) }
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

    fun clearAllPagesAndPdfs(context: Context) {
        runCatching {
            File(context.applicationContext.filesDir, PAGES_DIR).deleteRecursively()
        }
        prefs(context).edit()
            .remove(KEY_ITEM_PAGES)
            .remove(KEY_GENERATED_PDFS)
            .apply()
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "0 KB"
        val kb = bytes / 1024.0
        return if (kb >= 1024.0) {
            String.format(java.util.Locale.US, "%.2f MB", kb / 1024.0)
        } else {
            "${kb.toInt().coerceAtLeast(1)} KB"
        }
    }
}
