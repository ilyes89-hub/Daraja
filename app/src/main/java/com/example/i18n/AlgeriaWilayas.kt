package com.example.i18n

/**
 * Complete mapping of Algeria's 58 wilayas (codes 01..58) to Arabic and French names.
 * Used for MyBus auto-suggest and Student/Residence Digital Cards.
 */
data class AlgerianWilaya(
    val code: Int,
    val nameAr: String,
    val nameFr: String
) {
    val paddedCode: String get() = code.toString().padStart(2, '0')
    fun displayName(isArabic: Boolean): String = if (isArabic) nameAr else nameFr
}

object AlgeriaWilayas {
    val ALL: List<AlgerianWilaya> = listOf(
        AlgerianWilaya(1, "أدرار", "Adrar"),
        AlgerianWilaya(2, "الشلف", "Chlef"),
        AlgerianWilaya(3, "الأغواط", "Laghouat"),
        AlgerianWilaya(4, "أم البواقي", "Oum El Bouaghi"),
        AlgerianWilaya(5, "باتنة", "Batna"),
        AlgerianWilaya(6, "بجاية", "Béjaïa"),
        AlgerianWilaya(7, "بسكرة", "Biskra"),
        AlgerianWilaya(8, "بشار", "Béchar"),
        AlgerianWilaya(9, "البليدة", "Blida"),
        AlgerianWilaya(10, "البويرة", "Bouira"),
        AlgerianWilaya(11, "تمنراست", "Tamanrasset"),
        AlgerianWilaya(12, "تبسة", "Tébessa"),
        AlgerianWilaya(13, "تلمسان", "Tlemcen"),
        AlgerianWilaya(14, "تيارت", "Tiaret"),
        AlgerianWilaya(15, "تيزي وزو", "Tizi Ouzou"),
        AlgerianWilaya(16, "الجزائر", "Alger"),
        AlgerianWilaya(17, "الجلفة", "Djelfa"),
        AlgerianWilaya(18, "جيجل", "Jijel"),
        AlgerianWilaya(19, "سطيف", "Sétif"),
        AlgerianWilaya(20, "سعيدة", "Saïda"),
        AlgerianWilaya(21, "سكيكدة", "Skikda"),
        AlgerianWilaya(22, "سيدي بلعباس", "Sidi Bel Abbès"),
        AlgerianWilaya(23, "عنابة", "Annaba"),
        AlgerianWilaya(24, "قالمة", "Guelma"),
        AlgerianWilaya(25, "قسنطينة", "Constantine"),
        AlgerianWilaya(26, "المدية", "Médéa"),
        AlgerianWilaya(27, "مستغانم", "Mostaganem"),
        AlgerianWilaya(28, "المسيلة", "M'Sila"),
        AlgerianWilaya(29, "معسكر", "Mascara"),
        AlgerianWilaya(30, "ورقلة", "Ouargla"),
        AlgerianWilaya(31, "وهران", "Oran"),
        AlgerianWilaya(32, "البيض", "El Bayadh"),
        AlgerianWilaya(33, "إليزي", "Illizi"),
        AlgerianWilaya(34, "برج بوعريريج", "Bordj Bou Arréridj"),
        AlgerianWilaya(35, "بومرداس", "Boumerdès"),
        AlgerianWilaya(36, "الطارف", "El Tarf"),
        AlgerianWilaya(37, "تندوف", "Tindouf"),
        AlgerianWilaya(38, "تيسمسيلت", "Tissemsilt"),
        AlgerianWilaya(39, "الوادي", "El Oued"),
        AlgerianWilaya(40, "خنشلة", "Khenchela"),
        AlgerianWilaya(41, "سوق أهراس", "Souk Ahras"),
        AlgerianWilaya(42, "تيبازة", "Tipaza"),
        AlgerianWilaya(43, "ميلة", "Mila"),
        AlgerianWilaya(44, "عين الدفلى", "Aïn Defla"),
        AlgerianWilaya(45, "النعامة", "Naâma"),
        AlgerianWilaya(46, "عين تموشنت", "Aïn Témouchent"),
        AlgerianWilaya(47, "غرداية", "Ghardaïa"),
        AlgerianWilaya(48, "غليزان", "Relizane"),
        AlgerianWilaya(49, "تيميمون", "Timimoun"),
        AlgerianWilaya(50, "برج باجي مختار", "Bordj Badji Mokhtar"),
        AlgerianWilaya(51, "أولاد جلال", "Ouled Djellal"),
        AlgerianWilaya(52, "بني عباس", "Béni Abbès"),
        AlgerianWilaya(53, "عين صالح", "In Salah"),
        AlgerianWilaya(54, "عين قزام", "In Guezzam"),
        AlgerianWilaya(55, "تقرت", "Touggourt"),
        AlgerianWilaya(56, "جانت", "Djanet"),
        AlgerianWilaya(57, "المغير", "El M'Ghair"),
        AlgerianWilaya(58, "المنيعة", "El Meniaa")
    )

    private val BY_CODE = ALL.associateBy { it.code }

    fun findByCode(code: Int?): AlgerianWilaya? = code?.let { BY_CODE[it] }

    fun findByCodeString(rawCode: String?): AlgerianWilaya? {
        if (rawCode.isNullOrBlank()) return null
        val digits = rawCode.filter { it.isDigit() }.take(2).toIntOrNull()
        return findByCode(digits)
    }

    fun resolveName(rawCode: String?, isArabic: Boolean): String? =
        findByCodeString(rawCode)?.displayName(isArabic)
}
