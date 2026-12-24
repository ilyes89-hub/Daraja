package com.example.scholarship

import android.content.Context
import android.content.Intent
import android.net.Uri

data class EminhaGuideStep(
    val number: String,
    val titleAr: String,
    val bodyAr: String
)

data class EminhaFaqItem(
    val questionAr: String,
    val answerAr: String
)

/**
 * Verified Algerian HTTPS links allowlist, 9-step E-MINHA upload guide, and key FAQs.
 */
object ScholarshipContentData {
    const val URL_EMINHA = "https://progres.mesrs.dz/eminha"
    const val URL_CCP = "https://ccpnet.poste.dz"
    const val URL_CNAS = "https://elhanaa.cnas.dz/attestation_no_affiliation.xhtml"
    const val URL_CASNOS = "https://damancom.casnos.dz/non-affiliation"
    const val URL_JIBAYATIC = "https://jibayatic.mfdgi.gov.dz"
    const val URL_CNR = "https://cnr.dz"
    const val URL_ETAT_CIVIL = "https://etatcivil.interieur.gov.dz"

    val ALLOWED_OFFICIAL_URLS: Set<String> = setOf(
        URL_EMINHA,
        URL_CCP,
        URL_CNAS,
        URL_CASNOS,
        URL_JIBAYATIC,
        URL_CNR,
        URL_ETAT_CIVIL
    )

    fun openAllowlistedUrl(context: Context, url: String) {
        if (url !in ALLOWED_OFFICIAL_URLS) return
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    val GUIDE_9_STEPS: List<EminhaGuideStep> = listOf(
        EminhaGuideStep(
            "1",
            "تسجيل الدخول",
            "ادخل إلى progres.mesrs.dz/eminha وأدخل سنة البكالوريا + رقم التسجيل + الرقم السري."
        ),
        EminhaGuideStep(
            "2",
            "فتح القائمة الجانبية للمنحة",
            "من القائمة الجانبية اضغط على أيقونة الورقة النقدية الخاصة بالخدمات الجامعية / المنحة."
        ),
        EminhaGuideStep(
            "3",
            "الدخول إلى طلب المنحة",
            "اختر MINHA ثم Demande de bourse لبدء استمارة المنحة أو تجديدها."
        ),
        EminhaGuideStep(
            "4",
            "الحالة الاجتماعية للوالدين",
            "في تبويب Informations حدّد بدقة الوضعية العائلية للوالدين (أو الحالة الزوجية للطالب المتزوج)."
        ),
        EminhaGuideStep(
            "5",
            "وظيفة الوالدين + CCP + الدخل السنوي",
            "اختر وظيفة كل والد، ضع NO/NON على المساعدات، أدخل رقم CCP الشخصي، واكتب الدخل السنوي الصافي المجمّع (0 إذا كان كلاهما عاطلاً)."
        ),
        EminhaGuideStep(
            "6",
            "بيانات التواصل والتعهد",
            "أدخل رقم الهاتف والبريد الإلكتروني ثم أكّد التعهد (نعم ✓). يُملأ الضمان الاجتماعي لأبناء MESRS فقط."
        ),
        EminhaGuideStep(
            "7",
            "رفع ملفات PDF الجاهزة",
            "انتقل إلى تبويب My documents / Mes documents واضغط زر (+) أمام كل خانة وارفع ملف PDF المطابق من Documents/Daraja/Dossier_Bourse."
        ),
        EminhaGuideStep(
            "8",
            "التحقق من الملفات المرفوعة",
            "راجع جدول Récap document déposés للتأكد من ظهور كل ملف في خانته الصحيحة بدون نقص."
        ),
        EminhaGuideStep(
            "9",
            "متابعة النتيجة",
            "تابع حالة الطلب في Application status / État de traitement (مثل Enregistrée أو Demande non traitée حتى دراسة الملف)."
        )
    )

    val FAQ_ITEMS: List<EminhaFaqItem> = listOf(
        EminhaFaqItem(
            "كم تبلغ قيمة المنحة الجامعية؟",
            "قيمة المنحة الجامعية هي 2,000 دج شهرياً، وتُصبّ كل ثلاثة أشهر بمبلغ 6,000 دج مباشرة في الحساب البريدي CCP الخاص بالطالب."
        ),
        EminhaFaqItem(
            "ما هو سقف الدخل السنوي للاستفادة؟",
            "السقف هو 10 أضعاف الأجر الوطني الأدنى المضمون (10× SNMG = 240,000 دج شهرياً = 2,880,000 دج سنوياً). يُعفى الأيتام من الأبوين وأبناء عمال قطاع MESRS/ONOU من شرط السقف."
        ),
        EminhaFaqItem(
            "لماذا يجمع التطبيق بعض الوثائق في Autre_document.pdf؟",
            "لأن منصة منحتي لا توفر خانة مستقلة لكل وثيقة أساسية (مثل CCP وكشف البكالوريا وشهادة التسجيل). لذلك يدمجها التطبيق مرتبة في ملف Autre_document.pdf واحد سهل الرفع."
        ),
        EminhaFaqItem(
            "هل يشترط حساب CCP باسم الطالب نفسه؟",
            "نعم، يجب أن يكون الصك البريدي المشطوب (CCP) باسم الطالب شخصياً؛ ولا تُقبل حسابات الأولياء."
        ),
        EminhaFaqItem(
            "كيف أكتب الدخل السنوي الصافي المجمّع؟",
            "اجمع صافي المداخيل السنوية للوالدين معاً (أو للزوج(ة) للمتزوج). إذا كان كلاهما عاطلاً عن العمل أو لا يملك دخلاً، ضع الرقم 0."
        ),
        EminhaFaqItem(
            "هل يمكن الجمع بين المنحة والعمل أو منحة البطالة؟",
            "لا، يُمنع قانونياً الجمع بين المنحة الجامعية ومنصب عمل مأجور أو نشاط (CNAS / CASNOS) أو منحة البطالة (ANEM)."
        ),
        EminhaFaqItem(
            "ما معنى حالة Demande non traitée؟",
            "تعني أن ملفك مسجّل بنجاح وينتظر دور الدراسة من طرف مصلحة المنح بمديرية الخدمات الجامعية، وليست رفضاً."
        ),
        EminhaFaqItem(
            "ماذا أفعل إذا رُفض طلبي؟ (الطعن Recours)",
            "اقرأ سبب الرفض (Motif de rejet) في موقع منحتي، ثم اختر وضع «طعن إلكتروني» في المساعد لتجهيز ملف Document_corrige_Recours.pdf واضح ورفعه خلال فترة الطعون."
        ),
        EminhaFaqItem(
            "ما قواعد الطلاق والزواج في ملف المنحة؟",
            "في حالة الطلاق يُرفق حكم الطلاق ووثائق دخل الولي الحاضن فقط. وفي حالة الزواج تُرفق شهادة الزواج ووثائق دخل أو دراسة الزوج(ة) بدل الوالدين."
        ),
        EminhaFaqItem(
            "كيف يتم تجديد المنحة للطلبة القدامى؟",
            "لا يحتاج الطلبة القدامى لإعادة كل الملفات بنفس الصرامة، بل يكفي إرفاق شهادة التسجيل للسنة الجديدة وكشف النقاط للنجاح، وتحديث بيانات الدخل إن تغيّرت."
        )
    )
}
