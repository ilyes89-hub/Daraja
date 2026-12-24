package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

enum class AppThemeMode(val code: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromCode(code: String?): AppThemeMode = when (code?.lowercase()) {
            "light" -> LIGHT
            "dark" -> DARK
            else -> SYSTEM
        }
    }
}

enum class DarajaAccentPalette(
    val code: String,
    val labelAr: String,
    val labelFr: String,
    val labelEn: String,
    val lightPrimary: Color,
    val lightDeep: Color,
    val lightHighlight: Color,
    val lightSoft: Color,
    val lightBgBase: Color,
    val lightBgTint: Color,
    val darkPrimary: Color,
    val darkBgBase: Color,
    val darkBgTint: Color,
    val darkSurface: Color,
    val darkSurface2: Color
) {
    EMERALD(
        code = "emerald",
        labelAr = "أخضر درجة",
        labelFr = "Émeraude Daraja",
        labelEn = "Daraja Emerald",
        lightPrimary = Color(0xFF2E7D52),
        lightDeep = Color(0xFF1B6B4A),
        lightHighlight = Color(0xFF3D9665),
        lightSoft = Color(0xFFE6F2EB),
        lightBgBase = Color(0xFFF6FBF7),
        lightBgTint = Color(0xFFECF5EE),
        darkPrimary = Color(0xFF6FD49B),
        darkBgBase = Color(0xFF0D1410),
        darkBgTint = Color(0xFF131E18),
        darkSurface = Color(0xFF16221C),
        darkSurface2 = Color(0xFF1D2D25)
    ),
    OCEAN(
        code = "ocean",
        labelAr = "أزرق بحري",
        labelFr = "Bleu océan",
        labelEn = "Ocean Blue",
        lightPrimary = Color(0xFF1D5F8A),
        lightDeep = Color(0xFF134160),
        lightHighlight = Color(0xFF2C7FB5),
        lightSoft = Color(0xFFE3F0F8),
        lightBgBase = Color(0xFFF5F9FC),
        lightBgTint = Color(0xFFEAF2F8),
        darkPrimary = Color(0xFF72C2F0),
        darkBgBase = Color(0xFF0C1217),
        darkBgTint = Color(0xFF111B23),
        darkSurface = Color(0xFF152029),
        darkSurface2 = Color(0xFF1C2A36)
    ),
    INDIGO(
        code = "indigo",
        labelAr = "بنفسجي ملكي",
        labelFr = "Indigo royal",
        labelEn = "Royal Indigo",
        lightPrimary = Color(0xFF4F468C),
        lightDeep = Color(0xFF373068),
        lightHighlight = Color(0xFF685EB0),
        lightSoft = Color(0xFFECEAF8),
        lightBgBase = Color(0xFFF7F6FC),
        lightBgTint = Color(0xFFEFEDF8),
        darkPrimary = Color(0xFFA9A1F0),
        darkBgBase = Color(0xFF100E1A),
        darkBgTint = Color(0xFF161425),
        darkSurface = Color(0xFF1B182C),
        darkSurface2 = Color(0xFF242038)
    ),
    TERRACOTTA(
        code = "terracotta",
        labelAr = "نحاسي دافئ",
        labelFr = "Terre cuite",
        labelEn = "Warm Terracotta",
        lightPrimary = Color(0xFFB45F32),
        lightDeep = Color(0xFF8A4520),
        lightHighlight = Color(0xFFD07A4B),
        lightSoft = Color(0xFFFAECE4),
        lightBgBase = Color(0xFFFCF8F5),
        lightBgTint = Color(0xFFF6EEE8),
        darkPrimary = Color(0xFFF0A47B),
        darkBgBase = Color(0xFF16100C),
        darkBgTint = Color(0xFF1F1611),
        darkSurface = Color(0xFF241B15),
        darkSurface2 = Color(0xFF2E221B)
    ),
    TEAL(
        code = "teal",
        labelAr = "تركواز هادئ",
        labelFr = "Sarcelle douce",
        labelEn = "Calm Teal",
        lightPrimary = Color(0xFF1A7A72),
        lightDeep = Color(0xFF115550),
        lightHighlight = Color(0xFF289990),
        lightSoft = Color(0xFFE2F3F1),
        lightBgBase = Color(0xFFF4FAF9),
        lightBgTint = Color(0xFFE8F4F2),
        darkPrimary = Color(0xFF6ED4CA),
        darkBgBase = Color(0xFF0B1413),
        darkBgTint = Color(0xFF111E1D),
        darkSurface = Color(0xFF152422),
        darkSurface2 = Color(0xFF1C2F2C)
    ),
    SLATE(
        code = "slate",
        labelAr = "كحلي أنيق",
        labelFr = "Ardoise élégante",
        labelEn = "Refined Slate",
        lightPrimary = Color(0xFF334E68),
        lightDeep = Color(0xFF243B53),
        lightHighlight = Color(0xFF486581),
        lightSoft = Color(0xFFE6ECF2),
        lightBgBase = Color(0xFFF5F7FA),
        lightBgTint = Color(0xFFEBEEF3),
        darkPrimary = Color(0xFF9FB3C8),
        darkBgBase = Color(0xFF0E1318),
        darkBgTint = Color(0xFF141B22),
        darkSurface = Color(0xFF18212A),
        darkSurface2 = Color(0xFF202B36)
    );

    companion object {
        fun fromCode(code: String?): DarajaAccentPalette =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: EMERALD
    }
}

@Immutable
data class DarajaPalette(
    val isDark: Boolean,
    val green: Color,
    val greenDark: Color,
    val greenLight: Color,
    val greenSoft: Color,
    val greenGlow: Color,
    val deepGreenStart: Color,
    val deepGreenEnd: Color,
    val bgBase: Color,
    val bgTint: Color,
    val bgGradientColors: List<Color>,
    val surface: Color,
    val surface2: Color,
    val ink: Color,
    val muted: Color,
    val border: Color,
    val danger: Color,
    val dangerSoft: Color,
    val validatedFg: Color,
    val validatedBg: Color,
    val pendingFg: Color,
    val pendingBg: Color,
    val unknownFg: Color,
    val unknownBg: Color,
    val coursFg: Color,
    val coursBg: Color,
    val tdFg: Color,
    val tdBg: Color,
    val tpFg: Color,
    val tpBg: Color,
    val emeraldFg: Color,
    val emeraldBg: Color,
    val skyFg: Color,
    val skyBg: Color,
    val purpleFg: Color,
    val purpleBg: Color,
    val amberFg: Color,
    val amberBg: Color,
    val roseFg: Color,
    val roseBg: Color,
    val navBg: Color,
    val navBorder: Color,
    val navInnerRing: Color,
    val navIndicator: Color,
    val pillStart: Color,
    val pillEnd: Color,
    val pillBorder: Color,
    val pillActiveTint: Color,
    val pillPressedTint: Color,
    val navSheenStart: Color
) {
    val bgBrush: Brush
        get() = Brush.verticalGradient(colors = bgGradientColors)

    val brandGradientBrush: Brush
        get() = Brush.linearGradient(colors = listOf(deepGreenStart, deepGreenEnd))

    val logoGradientBrush: Brush
        get() = Brush.linearGradient(colors = listOf(deepGreenStart, deepGreenEnd))

    val cardHeroBrush: Brush
        get() = Brush.linearGradient(colors = listOf(green, deepGreenEnd))

    val liquidPillBrush: Brush
        get() = Brush.linearGradient(colors = listOf(pillStart, pillEnd))
}

fun buildDarajaPalette(
    isDark: Boolean,
    accent: DarajaAccentPalette = DarajaAccentPalette.EMERALD
): DarajaPalette {
    if (accent == DarajaAccentPalette.EMERALD) {
        return if (isDark) DarkDarajaPalette else LightDarajaPalette
    }
    return if (isDark) {
        DarkDarajaPalette.copy(
            green = accent.darkPrimary,
            greenDark = accent.lightPrimary,
            greenLight = accent.darkPrimary,
            greenSoft = accent.lightPrimary.copy(alpha = 0.26f),
            greenGlow = accent.darkPrimary.copy(alpha = 0.26f),
            deepGreenStart = accent.lightPrimary,
            deepGreenEnd = accent.lightDeep,
            bgBase = accent.darkBgBase,
            bgTint = accent.darkBgTint,
            bgGradientColors = listOf(accent.darkBgBase, accent.darkBgTint),
            surface = accent.darkSurface.copy(alpha = 0.84f),
            surface2 = accent.darkSurface2.copy(alpha = 0.84f),
            border = accent.darkPrimary.copy(alpha = 0.16f),
            navBg = accent.darkBgBase.copy(alpha = 0.68f),
            navBorder = accent.darkPrimary.copy(alpha = 0.24f),
            navInnerRing = accent.darkPrimary.copy(alpha = 0.12f),
            navIndicator = accent.lightPrimary.copy(alpha = 0.36f),
            pillStart = accent.lightPrimary.copy(alpha = 0.38f),
            pillEnd = accent.lightDeep.copy(alpha = 0.48f),
            pillBorder = accent.darkPrimary.copy(alpha = 0.42f),
            pillActiveTint = accent.darkPrimary,
            pillPressedTint = accent.darkPrimary,
            navSheenStart = accent.darkPrimary.copy(alpha = 0.16f)
        )
    } else {
        LightDarajaPalette.copy(
            green = accent.lightPrimary,
            greenDark = accent.lightDeep,
            greenLight = accent.lightHighlight,
            greenSoft = accent.lightSoft,
            greenGlow = accent.lightPrimary.copy(alpha = 0.22f),
            deepGreenStart = accent.lightDeep,
            deepGreenEnd = accent.lightDeep.copy(
                red = (accent.lightDeep.red * 0.78f).coerceIn(0f, 1f),
                green = (accent.lightDeep.green * 0.78f).coerceIn(0f, 1f),
                blue = (accent.lightDeep.blue * 0.78f).coerceIn(0f, 1f)
            ),
            bgBase = accent.lightBgBase,
            bgTint = accent.lightBgTint,
            bgGradientColors = listOf(accent.lightBgBase, accent.lightBgTint),
            surface = Color.White.copy(alpha = 0.82f),
            surface2 = accent.lightBgTint.copy(alpha = 0.78f),
            border = accent.lightPrimary.copy(alpha = 0.13f),
            navBg = Color.White.copy(alpha = 0.60f),
            navBorder = Color.White.copy(alpha = 0.82f),
            navInnerRing = accent.lightPrimary.copy(alpha = 0.14f),
            navIndicator = accent.lightSoft.copy(alpha = 0.86f),
            pillStart = Color.White.copy(alpha = 0.90f),
            pillEnd = accent.lightSoft.copy(alpha = 0.82f),
            pillBorder = accent.lightPrimary.copy(alpha = 0.24f),
            pillActiveTint = accent.lightDeep,
            pillPressedTint = accent.lightDeep,
            navSheenStart = Color.White.copy(alpha = 0.34f)
        )
    }
}

val LightDarajaPalette = DarajaPalette(
    isDark = false,
    green = Color(0xFF2E7D52),
    greenDark = Color(0xFF1F5A3A),
    greenLight = Color(0xFF3D9665),
    greenSoft = Color(0xFFE6F2EB),
    greenGlow = Color(0xFF2E7D52).copy(alpha = 0.22f),
    deepGreenStart = Color(0xFF1B6B4A),
    deepGreenEnd = Color(0xFF114831),
    bgBase = Color(0xFFF6FBF7),
    bgTint = Color(0xFFECF5EE),
    bgGradientColors = listOf(
        Color(0xFFF6FBF7),
        Color(0xFFECF5EE)
    ),
    surface = Color(0xFFFFFFFF).copy(alpha = 0.78f),
    surface2 = Color(0xFFECF5EE).copy(alpha = 0.72f),
    ink = Color(0xFF14221A),
    muted = Color(0xFF3C5447),
    border = Color(0xFF2E7D52).copy(alpha = 0.10f),
    danger = Color(0xFFBE123C),
    dangerSoft = Color(0xFFF43F5E).copy(alpha = 0.12f),
    validatedFg = Color(0xFF047857),
    validatedBg = Color(0xFF10B981).copy(alpha = 0.12f),
    pendingFg = Color(0xFFB45309),
    pendingBg = Color(0xFFF59E0B).copy(alpha = 0.12f),
    unknownFg = Color(0xFF4E6659),
    unknownBg = Color(0xFF4E6659).copy(alpha = 0.10f),
    coursFg = Color(0xFF047857),
    coursBg = Color(0xFF10B981).copy(alpha = 0.12f),
    tdFg = Color(0xFF0369A1),
    tdBg = Color(0xFF0EA5E9).copy(alpha = 0.12f),
    tpFg = Color(0xFF7E22CE),
    tpBg = Color(0xFFA855F7).copy(alpha = 0.12f),
    emeraldFg = Color(0xFF047857),
    emeraldBg = Color(0xFF10B981).copy(alpha = 0.12f),
    skyFg = Color(0xFF0369A1),
    skyBg = Color(0xFF0EA5E9).copy(alpha = 0.12f),
    purpleFg = Color(0xFF7E22CE),
    purpleBg = Color(0xFFA855F7).copy(alpha = 0.12f),
    amberFg = Color(0xFFB45309),
    amberBg = Color(0xFFF59E0B).copy(alpha = 0.12f),
    roseFg = Color(0xFFBE123C),
    roseBg = Color(0xFFF43F5E).copy(alpha = 0.12f),
    navBg = Color(0xFFFFFFFF).copy(alpha = 0.56f),
    navBorder = Color(0xFFFFFFFF).copy(alpha = 0.78f),
    navInnerRing = Color(0xFF2E7D52).copy(alpha = 0.12f),
    navIndicator = Color(0xFFE0F4E8).copy(alpha = 0.78f),
    pillStart = Color(0xFFFFFFFF).copy(alpha = 0.88f),
    pillEnd = Color(0xFFE0F4E8).copy(alpha = 0.78f),
    pillBorder = Color(0xFF2E7D52).copy(alpha = 0.22f),
    pillActiveTint = Color(0xFF1B6B4A),
    pillPressedTint = Color(0xFF1B6B4A),
    navSheenStart = Color(0xFFFFFFFF).copy(alpha = 0.32f)
)

val DarkDarajaPalette = DarajaPalette(
    isDark = true,
    green = Color(0xFF6FD49B),
    greenDark = Color(0xFF2E7D52),
    greenLight = Color(0xFF82E6AC),
    greenSoft = Color(0xFF2E7D52).copy(alpha = 0.24f),
    greenGlow = Color(0xFF6FD49B).copy(alpha = 0.24f),
    deepGreenStart = Color(0xFF2E7D52),
    deepGreenEnd = Color(0xFF1B6B4A),
    bgBase = Color(0xFF0D1410),
    bgTint = Color(0xFF131E18),
    bgGradientColors = listOf(
        Color(0xFF0D1410),
        Color(0xFF131E18)
    ),
    surface = Color(0xFF16221C).copy(alpha = 0.80f),
    surface2 = Color(0xFF1D2D25).copy(alpha = 0.80f),
    ink = Color(0xFFECF5EE),
    muted = Color(0xFFA8C2B3),
    border = Color(0xFF5FBE8A).copy(alpha = 0.12f),
    danger = Color(0xFFFDA4AF),
    dangerSoft = Color(0xFFF43F5E).copy(alpha = 0.16f),
    validatedFg = Color(0xFF6EE7B7),
    validatedBg = Color(0xFF10B981).copy(alpha = 0.16f),
    pendingFg = Color(0xFFFCD34D),
    pendingBg = Color(0xFFF59E0B).copy(alpha = 0.16f),
    unknownFg = Color(0xFF8FA899),
    unknownBg = Color(0xFF8FA899).copy(alpha = 0.14f),
    coursFg = Color(0xFF6EE7B7),
    coursBg = Color(0xFF10B981).copy(alpha = 0.16f),
    tdFg = Color(0xFF7DD3FC),
    tdBg = Color(0xFF0EA5E9).copy(alpha = 0.16f),
    tpFg = Color(0xFFD8B4FE),
    tpBg = Color(0xFFA855F7).copy(alpha = 0.16f),
    emeraldFg = Color(0xFF6EE7B7),
    emeraldBg = Color(0xFF10B981).copy(alpha = 0.16f),
    skyFg = Color(0xFF7DD3FC),
    skyBg = Color(0xFF0EA5E9).copy(alpha = 0.16f),
    purpleFg = Color(0xFFD8B4FE),
    purpleBg = Color(0xFFA855F7).copy(alpha = 0.16f),
    amberFg = Color(0xFFFCD34D),
    amberBg = Color(0xFFF59E0B).copy(alpha = 0.16f),
    roseFg = Color(0xFFFDA4AF),
    roseBg = Color(0xFFF43F5E).copy(alpha = 0.16f),
    navBg = Color(0xFF101A15).copy(alpha = 0.62f),
    navBorder = Color(0xFF6FD49B).copy(alpha = 0.22f),
    navInnerRing = Color(0xFF6FD49B).copy(alpha = 0.10f),
    navIndicator = Color(0xFF2E7D52).copy(alpha = 0.34f),
    pillStart = Color(0xFF2E7D52).copy(alpha = 0.34f),
    pillEnd = Color(0xFF183E2A).copy(alpha = 0.42f),
    pillBorder = Color(0xFF6FD49B).copy(alpha = 0.40f),
    pillActiveTint = Color(0xFF82E6AC),
    pillPressedTint = Color(0xFF9CF0BF),
    navSheenStart = Color(0xFF6FD49B).copy(alpha = 0.14f)
)

// Semantic aliases aligned to the Daraja frosted-emerald system
val MatteBackground = Color(0xFFF6FBF7)
val MatteCardSurface = Color(0xFFFFFFFF)
val MatteCardBorder = Color(0xFFD6EAE0)
val MatteHeroSurface = Color(0xFF2E7D52)
val MatteHeroText = Color(0xFFFFFFFF)
val MatteHeroSubtext = Color(0xFFD9F2E4)
val MatteHeroBadgeBg = Color(0xFF1D5236)
val MatteTintedSurface = Color(0xFFECF5EE)

val MatteTextPrimary = Color(0xFF14221A)
val MatteTextMuted = Color(0xFF3C5447)
val MattePrimary = Color(0xFF2E7D52)
val MatteSecondary = Color(0xFFB45309)

val StatusSuccessFg = Color(0xFF047857)
val StatusSuccessBg = Color(0xFFE6F6EF)
val StatusWarningFg = Color(0xFFB45309)
val StatusWarningBg = Color(0xFFFEF3C7)
val StatusErrorFg = Color(0xFFBE123C)
val StatusErrorBg = Color(0xFFFFE4E6)
val StatusInfoFg = Color(0xFF0369A1)
val StatusInfoBg = Color(0xFFE0F2FE)

val BadgeAcademicFg = Color(0xFF047857)
val BadgeAcademicBg = Color(0xFFE6F6EF)
val BadgeMealsFg = Color(0xFFB45309)
val BadgeMealsBg = Color(0xFFFEF3C7)
val BadgeTransportFg = Color(0xFF0369A1)
val BadgeTransportBg = Color(0xFFE0F2FE)
val BadgeExamsFg = Color(0xFF7E22CE)
val BadgeExamsBg = Color(0xFFF3E8FF)
val BadgeCardFg = Color(0xFF1B6B4A)
val BadgeCardBg = Color(0xFFE6F2EB)
val BadgeSettingsFg = Color(0xFF2E7D52)
val BadgeSettingsBg = Color(0xFFE6F2EB)

val MatteDarkBackground = Color(0xFF0D1410)
val MatteDarkSurface = Color(0xFF16221C)
val MatteDarkBorder = Color(0xFF253A30)
val MatteDarkTinted = Color(0xFF131E18)
val MatteDarkHero = Color(0xFF2E7D52)
val MatteDarkTextPrimary = Color(0xFFECF5EE)
val MatteDarkTextMuted = Color(0xFFA8C2B3)
val MatteDarkPrimary = Color(0xFF6FD49B)

// Legacy compatibility aliases
val MintBgTop = MatteBackground
val MintBgMid = MatteTintedSurface
val MintBgEnd = MatteBackground
val MintGlowTopEnd = Color(0xFF6FD49B)
val MintGlowStartMid = Color(0xFFE6F2EB)
val MintTextPrimary = MatteTextPrimary
val MintTextStrong = MatteTextPrimary
val MintTextMuted = MatteTextMuted
val MintTextSubtle = MatteTextMuted
val MintAccent = MattePrimary
val EmeraldDeep = Color(0xFF1B6B4A)
val EmeraldAction = MattePrimary
val SageLight = Color(0xFF6FD49B)
val SageEnd = MatteHeroSurface
val MintIconBg = BadgeAcademicBg
val MintIconFg = BadgeAcademicFg
val MintDivider = MatteCardBorder
val MintRingTrack = Color(0xFF1D5236)
val MintRingText = MatteHeroText
val MintGradeGood = StatusSuccessFg
val MintWarningAmber = MatteSecondary
val MintShadowTint = Color(0xFF2E7D52)
val MintNavShadow = Color(0xFF2E7D52)
val MintNavInactive = MatteTextMuted
val MintNavActiveStart = MattePrimary
val MintNavActiveBorder = MattePrimary
val AuroraDarkBackground = MatteDarkBackground
val AuroraDarkSurface = MatteDarkSurface
val AuroraLightBackground = MatteBackground
val AuroraLightSurface = MatteCardSurface
val AuroraViolet = MattePrimary
val AuroraCyan = MattePrimary
val AuroraMagenta = MatteSecondary

val GradeEmerald = StatusSuccessFg
val GradeCyan = MattePrimary
val GradeAmber = StatusWarningFg
val GradeCoral = StatusErrorFg
val GradeUnpublished = MatteTextMuted

fun gradeColorFor(value: Double?, isDark: Boolean = false): Color {
    if (value == null) return if (isDark) DarkDarajaPalette.unknownFg else LightDarajaPalette.unknownFg
    return if (isDark) {
        if (value >= 10.0) DarkDarajaPalette.emeraldFg else DarkDarajaPalette.amberFg
    } else {
        if (value >= 10.0) LightDarajaPalette.emeraldFg else LightDarajaPalette.amberFg
    }
}

fun gradeBgColorFor(value: Double?, isDark: Boolean = false): Color {
    if (value == null) return if (isDark) DarkDarajaPalette.unknownBg else LightDarajaPalette.unknownBg
    return if (isDark) {
        if (value >= 10.0) DarkDarajaPalette.emeraldBg else DarkDarajaPalette.amberBg
    } else {
        if (value >= 10.0) LightDarajaPalette.emeraldBg else LightDarajaPalette.amberBg
    }
}
