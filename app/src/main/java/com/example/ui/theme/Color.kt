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
            "system" -> SYSTEM
            "dark" -> DARK
            "light" -> LIGHT
            else -> LIGHT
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
        lightPrimary = Color(0xFF0D5C3D),
        lightDeep = Color(0xFF09442D),
        lightHighlight = Color(0xFF10B981),
        lightSoft = Color(0xFF0D5C3D).copy(alpha = 0.11f),
        lightBgBase = Color(0xFFF4F9F6),
        lightBgTint = Color(0xFFE4EFE9),
        darkPrimary = Color(0xFF34D399),
        darkBgBase = Color(0xFF0A1611),
        darkBgTint = Color(0xFF060E0B),
        darkSurface = Color(0xFF0F1F18),
        darkSurface2 = Color(0xFF12261D)
    ),
    SKY_BLUE(
        code = "sky_blue",
        labelAr = "أزرق سماوي",
        labelFr = "Bleu ciel",
        labelEn = "Sky Blue",
        lightPrimary = Color(0xFF0284C7),
        lightDeep = Color(0xFF0369A1),
        lightHighlight = Color(0xFF0EA5E9),
        lightSoft = Color(0xFFE0F2FE),
        lightBgBase = Color(0xFFF4F9FD),
        lightBgTint = Color(0xFFE8F3FA),
        darkPrimary = Color(0xFF7DD3FC),
        darkBgBase = Color(0xFF0B1218),
        darkBgTint = Color(0xFF101C26),
        darkSurface = Color(0xFF14222D),
        darkSurface2 = Color(0xFF1B2D3B)
    ),
    RED(
        code = "red",
        labelAr = "أحمر قاني",
        labelFr = "Rouge carmin",
        labelEn = "Crimson Red",
        lightPrimary = Color(0xFFC8323C),
        lightDeep = Color(0xFF9E212B),
        lightHighlight = Color(0xFFDC4C55),
        lightSoft = Color(0xFFFDE8EA),
        lightBgBase = Color(0xFFFDF6F6),
        lightBgTint = Color(0xFFF9ECEE),
        darkPrimary = Color(0xFFF87171),
        darkBgBase = Color(0xFF170D0E),
        darkBgTint = Color(0xFF211315),
        darkSurface = Color(0xFF261719),
        darkSurface2 = Color(0xFF311E20)
    ),
    ORANGE(
        code = "orange",
        labelAr = "برتقالي دافئ",
        labelFr = "Orange chaud",
        labelEn = "Warm Orange",
        lightPrimary = Color(0xFFD96B27),
        lightDeep = Color(0xFFB45318),
        lightHighlight = Color(0xFFEA8440),
        lightSoft = Color(0xFFFEF0E6),
        lightBgBase = Color(0xFFFDFAF6),
        lightBgTint = Color(0xFFFAF1E8),
        darkPrimary = Color(0xFFFDBA74),
        darkBgBase = Color(0xFF17110B),
        darkBgTint = Color(0xFF211810),
        darkSurface = Color(0xFF261C13),
        darkSurface2 = Color(0xFF322419)
    ),
    PURPLE(
        code = "purple",
        labelAr = "بنفسجي ملكي",
        labelFr = "Violet royal",
        labelEn = "Royal Purple",
        lightPrimary = Color(0xFF6D4AFF),
        lightDeep = Color(0xFF4F35C7),
        lightHighlight = Color(0xFF886BFF),
        lightSoft = Color(0xFFEEEAFF),
        lightBgBase = Color(0xFFF8F6FD),
        lightBgTint = Color(0xFFF0ECFA),
        darkPrimary = Color(0xFFC4B5FD),
        darkBgBase = Color(0xFF110E1B),
        darkBgTint = Color(0xFF181427),
        darkSurface = Color(0xFF1D182F),
        darkSurface2 = Color(0xFF26203C)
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
    NAVY(
        code = "navy",
        labelAr = "كحلي أنيق",
        labelFr = "Bleu marine",
        labelEn = "Elegant Navy",
        lightPrimary = Color(0xFF2E4A6D),
        lightDeep = Color(0xFF1E324B),
        lightHighlight = Color(0xFF42638C),
        lightSoft = Color(0xFFE5ECF4),
        lightBgBase = Color(0xFFF4F7FA),
        lightBgTint = Color(0xFFEAEFF6),
        darkPrimary = Color(0xFF93C5FD),
        darkBgBase = Color(0xFF0D1219),
        darkBgTint = Color(0xFF131B26),
        darkSurface = Color(0xFF17212E),
        darkSurface2 = Color(0xFF1F2C3D)
    );

    companion object {
        fun fromCode(code: String?): DarajaAccentPalette = when (code?.lowercase()) {
            "ocean", "sky_blue" -> SKY_BLUE
            "indigo", "purple" -> PURPLE
            "slate", "navy" -> NAVY
            else -> entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: EMERALD
        }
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
    val glassCardStrong: Color,
    val ink: Color,
    val muted: Color,
    val textSoft: Color,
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
            greenSoft = accent.darkPrimary.copy(alpha = 0.16f),
            greenGlow = accent.darkPrimary.copy(alpha = 0.28f),
            deepGreenStart = accent.lightPrimary,
            deepGreenEnd = accent.lightDeep,
            bgBase = accent.darkBgBase,
            bgTint = accent.darkBgTint,
            bgGradientColors = listOf(accent.darkBgBase, accent.darkBgTint),
            surface = accent.darkSurface.copy(alpha = 0.72f),
            surface2 = accent.darkSurface2.copy(alpha = 0.92f),
            glassCardStrong = accent.darkSurface2.copy(alpha = 0.92f),
            border = accent.darkPrimary.copy(alpha = 0.22f),
            navBg = accent.darkSurface.copy(alpha = 0.84f),
            navBorder = accent.darkPrimary.copy(alpha = 0.26f),
            navInnerRing = accent.darkPrimary.copy(alpha = 0.12f),
            navIndicator = accent.lightPrimary.copy(alpha = 0.34f),
            pillStart = accent.darkPrimary.copy(alpha = 0.22f),
            pillEnd = accent.lightPrimary.copy(alpha = 0.28f),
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
            greenGlow = accent.lightHighlight.copy(alpha = 0.24f),
            deepGreenStart = accent.lightDeep,
            deepGreenEnd = accent.lightDeep.copy(
                red = (accent.lightDeep.red * 0.78f).coerceIn(0f, 1f),
                green = (accent.lightDeep.green * 0.78f).coerceIn(0f, 1f),
                blue = (accent.lightDeep.blue * 0.78f).coerceIn(0f, 1f)
            ),
            bgBase = accent.lightBgBase,
            bgTint = accent.lightBgTint,
            bgGradientColors = listOf(accent.lightBgBase, accent.lightBgTint),
            surface = Color.White.copy(alpha = 0.72f),
            surface2 = Color.White.copy(alpha = 0.90f),
            glassCardStrong = Color.White.copy(alpha = 0.90f),
            border = Color.White.copy(alpha = 0.96f),
            navBg = Color.White.copy(alpha = 0.80f),
            navBorder = Color.White.copy(alpha = 0.96f),
            navInnerRing = accent.lightPrimary.copy(alpha = 0.12f),
            navIndicator = accent.lightSoft.copy(alpha = 0.90f),
            pillStart = Color.White.copy(alpha = 0.94f),
            pillEnd = accent.lightSoft.copy(alpha = 0.90f),
            pillBorder = accent.lightPrimary.copy(alpha = 0.24f),
            pillActiveTint = accent.lightDeep,
            pillPressedTint = accent.lightPrimary,
            navSheenStart = Color.White.copy(alpha = 0.42f)
        )
    }
}

val LightDarajaPalette = DarajaPalette(
    isDark = false,
    green = Color(0xFF0D5C3D),
    greenDark = Color(0xFF09442D),
    greenLight = Color(0xFF10B981),
    greenSoft = Color(0xFF0D5C3D).copy(alpha = 0.11f),
    greenGlow = Color(0xFF10B981).copy(alpha = 0.22f),
    deepGreenStart = Color(0xFF0F6A4A),
    deepGreenEnd = Color(0xFF0B5239),
    bgBase = Color(0xFFF4F9F6),
    bgTint = Color(0xFFE4EFE9),
    bgGradientColors = listOf(
        Color(0xFFF4F9F6),
        Color(0xFFE4EFE9)
    ),
    surface = Color.White.copy(alpha = 0.72f),
    surface2 = Color.White.copy(alpha = 0.90f),
    glassCardStrong = Color.White.copy(alpha = 0.90f),
    ink = Color(0xFF0C241A),
    muted = Color(0xFF4C6B5E),
    textSoft = Color(0xFF789488),
    border = Color.White.copy(alpha = 0.96f),
    danger = Color(0xFFBE123C),
    dangerSoft = Color(0xFFF43F5E).copy(alpha = 0.12f),
    validatedFg = Color(0xFF047857),
    validatedBg = Color(0xFF10B981).copy(alpha = 0.12f),
    pendingFg = Color(0xFFB45309),
    pendingBg = Color(0xFFF59E0B).copy(alpha = 0.12f),
    unknownFg = Color(0xFF789488),
    unknownBg = Color(0xFF789488).copy(alpha = 0.10f),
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
    navBg = Color.White.copy(alpha = 0.80f),
    navBorder = Color.White.copy(alpha = 0.96f),
    navInnerRing = Color(0xFF0D5C3D).copy(alpha = 0.10f),
    navIndicator = Color(0xFF0D5C3D).copy(alpha = 0.11f),
    pillStart = Color.White.copy(alpha = 0.94f),
    pillEnd = Color(0xFFD6F5E8).copy(alpha = 0.86f),
    pillBorder = Color(0xFF10B981).copy(alpha = 0.28f),
    pillActiveTint = Color(0xFF09442D),
    pillPressedTint = Color(0xFF0D5C3D),
    navSheenStart = Color.White.copy(alpha = 0.44f)
)

val DarkDarajaPalette = DarajaPalette(
    isDark = true,
    green = Color(0xFF34D399),
    greenDark = Color(0xFF10B981),
    greenLight = Color(0xFF34D399),
    greenSoft = Color(0xFF34D399).copy(alpha = 0.16f),
    greenGlow = Color(0xFF34D399).copy(alpha = 0.26f),
    deepGreenStart = Color(0xFF0F6A4A),
    deepGreenEnd = Color(0xFF0B5239),
    bgBase = Color(0xFF0A1611),
    bgTint = Color(0xFF060E0B),
    bgGradientColors = listOf(
        Color(0xFF0A1611),
        Color(0xFF060E0B)
    ),
    surface = Color(0xFF0F1F18).copy(alpha = 0.72f),
    surface2 = Color(0xFF12261D).copy(alpha = 0.92f),
    glassCardStrong = Color(0xFF12261D).copy(alpha = 0.92f),
    ink = Color(0xFFECFDF5),
    muted = Color(0xFF98B8AA),
    textSoft = Color(0xFF668779),
    border = Color(0xFF34D399).copy(alpha = 0.22f),
    danger = Color(0xFFFDA4AF),
    dangerSoft = Color(0xFFF43F5E).copy(alpha = 0.16f),
    validatedFg = Color(0xFF6EE7B7),
    validatedBg = Color(0xFF10B981).copy(alpha = 0.16f),
    pendingFg = Color(0xFFFCD34D),
    pendingBg = Color(0xFFF59E0B).copy(alpha = 0.16f),
    unknownFg = Color(0xFF668779),
    unknownBg = Color(0xFF668779).copy(alpha = 0.14f),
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
    navBg = Color(0xFF0F1F18).copy(alpha = 0.84f),
    navBorder = Color(0xFF34D399).copy(alpha = 0.24f),
    navInnerRing = Color(0xFF34D399).copy(alpha = 0.12f),
    navIndicator = Color(0xFF34D399).copy(alpha = 0.16f),
    pillStart = Color(0xFF10B981).copy(alpha = 0.30f),
    pillEnd = Color(0xFF0B5239).copy(alpha = 0.44f),
    pillBorder = Color(0xFF34D399).copy(alpha = 0.42f),
    pillActiveTint = Color(0xFF6EE7B7),
    pillPressedTint = Color(0xFFA7F3D0),
    navSheenStart = Color(0xFF34D399).copy(alpha = 0.16f)
)

// Semantic aliases aligned to the Pearl-Mint / Obsidian-Emerald frosted glass system
val MatteBackground = Color(0xFFF4F9F6)
val MatteCardSurface = Color(0xFFFFFFFF)
val MatteCardBorder = Color(0xFFD3E8DD)
val MatteHeroSurface = Color(0xFF0D5C3D)
val MatteHeroText = Color(0xFFFFFFFF)
val MatteHeroSubtext = Color(0xFFD1FAE5)
val MatteHeroBadgeBg = Color(0xFF09442D)
val MatteTintedSurface = Color(0xFFE4EFE9)

val MatteTextPrimary = Color(0xFF0C241A)
val MatteTextMuted = Color(0xFF4C6B5E)
val MattePrimary = Color(0xFF0D5C3D)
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
val BadgeCardFg = Color(0xFF09442D)
val BadgeCardBg = Color(0xFFE2F2EA)
val BadgeSettingsFg = Color(0xFF0D5C3D)
val BadgeSettingsBg = Color(0xFFE2F2EA)

val MatteDarkBackground = Color(0xFF0A1611)
val MatteDarkSurface = Color(0xFF0F1F18)
val MatteDarkBorder = Color(0xFF1F3B2E)
val MatteDarkTinted = Color(0xFF060E0B)
val MatteDarkHero = Color(0xFF0D5C3D)
val MatteDarkTextPrimary = Color(0xFFECFDF5)
val MatteDarkTextMuted = Color(0xFF98B8AA)
val MatteDarkPrimary = Color(0xFF34D399)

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
