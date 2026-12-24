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

@Immutable
data class DarajaPalette(
    val isDark: Boolean,
    val green: Color,
    val greenDark: Color,
    val greenLight: Color,
    val greenSoft: Color,
    val greenGlow: Color,
    val bgBase: Color,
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
    val navBg: Color,
    val navIndicator: Color,
    val navBorder: Color
) {
    val bgBrush: Brush
        get() = Brush.verticalGradient(colors = bgGradientColors)

    val brandGradientBrush: Brush
        get() = Brush.linearGradient(colors = listOf(greenLight, green, greenDark))

    val cardHeroBrush: Brush
        get() = Brush.linearGradient(
            colors = listOf(Color(0xFF0D8A4F), Color(0xFF0A6B3D))
        )
}

val LightDarajaPalette = DarajaPalette(
    isDark = false,
    green = Color(0xFF0D8A4F),
    greenDark = Color(0xFF0A6B3D),
    greenLight = Color(0xFF1DBF6E),
    greenSoft = Color(0xFFE6F7EE),
    greenGlow = Color(0xFF0D8A4F).copy(alpha = 0.18f),
    bgBase = Color(0xFFF0F7F3),
    bgGradientColors = listOf(
        Color(0xFFF5FBF7),
        Color(0xFFE8F5EF),
        Color(0xFFF0F7F3)
    ),
    surface = Color(0xFFFFFFFF),
    surface2 = Color(0xFFF7FBF9),
    ink = Color(0xFF0F1F18),
    muted = Color(0xFF5E7368),
    border = Color(0xFF0D8A4F).copy(alpha = 0.11f),
    danger = Color(0xFFDC2626),
    dangerSoft = Color(0xFFFEE2E2),
    validatedFg = Color(0xFF0B6B3A),
    validatedBg = Color(0xFFE6F6ED),
    pendingFg = Color(0xFFB45309),
    pendingBg = Color(0xFFFFF4E5),
    unknownFg = Color(0xFF5E7368),
    unknownBg = Color(0xFFF1F5F3),
    coursFg = Color(0xFF0369A1),
    coursBg = Color(0xFFE0F2FE),
    tdFg = Color(0xFFB45309),
    tdBg = Color(0xFFFEF3C7),
    tpFg = Color(0xFF7E22CE),
    tpBg = Color(0xFFF3E8FF),
    navBg = Color(0xFFFFFFFF).copy(alpha = 0.82f),
    navIndicator = Color(0xFF0D8A4F).copy(alpha = 0.13f),
    navBorder = Color(0xFF0D8A4F).copy(alpha = 0.12f)
)

val DarkDarajaPalette = DarajaPalette(
    isDark = true,
    green = Color(0xFF1DBF6E),
    greenDark = Color(0xFF0D8A4F),
    greenLight = Color(0xFF2EE08A),
    greenSoft = Color(0xFF1DBF6E).copy(alpha = 0.14f),
    greenGlow = Color(0xFF1DBF6E).copy(alpha = 0.22f),
    bgBase = Color(0xFF0A1410),
    bgGradientColors = listOf(
        Color(0xFF0D1A14),
        Color(0xFF0A1410),
        Color(0xFF08110D)
    ),
    surface = Color(0xFF12201A),
    surface2 = Color(0xFF16261F),
    ink = Color(0xFFE8F5EE),
    muted = Color(0xFF8BA89A),
    border = Color(0xFF1DBF6E).copy(alpha = 0.16f),
    danger = Color(0xFFF87171),
    dangerSoft = Color(0xFFF87171).copy(alpha = 0.16f),
    validatedFg = Color(0xFF4ADE80),
    validatedBg = Color(0xFF1DBF6E).copy(alpha = 0.18f),
    pendingFg = Color(0xFFFBBF24),
    pendingBg = Color(0xFFF59E0B).copy(alpha = 0.18f),
    unknownFg = Color(0xFF8BA89A),
    unknownBg = Color(0xFF8BA89A).copy(alpha = 0.14f),
    coursFg = Color(0xFF7DD3FC),
    coursBg = Color(0xFF0369A1).copy(alpha = 0.24f),
    tdFg = Color(0xFFFCD34D),
    tdBg = Color(0xFFB45309).copy(alpha = 0.24f),
    tpFg = Color(0xFFC4B5FD),
    tpBg = Color(0xFF7E22CE).copy(alpha = 0.24f),
    navBg = Color(0xFF12201A).copy(alpha = 0.85f),
    navIndicator = Color(0xFF1DBF6E).copy(alpha = 0.18f),
    navBorder = Color(0xFF1DBF6E).copy(alpha = 0.18f)
)

// Primary semantic aliases harmonized to the new Daraja Emerald palette
val MatteBackground = Color(0xFFF0F7F3)
val MatteCardSurface = Color(0xFFFFFFFF)
val MatteCardBorder = Color(0xFFD6EAE0)
val MatteHeroSurface = Color(0xFF0D8A4F)
val MatteHeroText = Color(0xFFFFFFFF)
val MatteHeroSubtext = Color(0xFFD6F5E5)
val MatteHeroBadgeBg = Color(0xFF0A6B3D)
val MatteTintedSurface = Color(0xFFF7FBF9)

val MatteTextPrimary = Color(0xFF0F1F18)
val MatteTextMuted = Color(0xFF5E7368)
val MattePrimary = Color(0xFF0D8A4F)
val MatteSecondary = Color(0xFFB45309)

val StatusSuccessFg = Color(0xFF0B6B3A)
val StatusSuccessBg = Color(0xFFE6F6ED)
val StatusWarningFg = Color(0xFFB45309)
val StatusWarningBg = Color(0xFFFFF4E5)
val StatusErrorFg = Color(0xFFDC2626)
val StatusErrorBg = Color(0xFFFEE2E2)
val StatusInfoFg = Color(0xFF0369A1)
val StatusInfoBg = Color(0xFFE0F2FE)

val BadgeAcademicFg = Color(0xFF0D8A4F)
val BadgeAcademicBg = Color(0xFFE6F7EE)
val BadgeMealsFg = Color(0xFFB45309)
val BadgeMealsBg = Color(0xFFFFF4E5)
val BadgeTransportFg = Color(0xFF0369A1)
val BadgeTransportBg = Color(0xFFE0F2FE)
val BadgeExamsFg = Color(0xFF7E22CE)
val BadgeExamsBg = Color(0xFFF3E8FF)
val BadgeCardFg = Color(0xFF0D8A4F)
val BadgeCardBg = Color(0xFFE6F7EE)
val BadgeSettingsFg = Color(0xFF0D8A4F)
val BadgeSettingsBg = Color(0xFFE6F7EE)

val MatteDarkBackground = Color(0xFF0A1410)
val MatteDarkSurface = Color(0xFF12201A)
val MatteDarkBorder = Color(0xFF1E382C)
val MatteDarkTinted = Color(0xFF16261F)
val MatteDarkHero = Color(0xFF0D8A4F)
val MatteDarkTextPrimary = Color(0xFFE8F5EE)
val MatteDarkTextMuted = Color(0xFF8BA89A)
val MatteDarkPrimary = Color(0xFF1DBF6E)

// Legacy compatibility aliases
val MintBgTop = MatteBackground
val MintBgMid = MatteBackground
val MintBgEnd = MatteBackground
val MintGlowTopEnd = Color(0xFF1DBF6E)
val MintGlowStartMid = Color(0xFFE6F7EE)
val MintTextPrimary = MatteTextPrimary
val MintTextStrong = MatteTextPrimary
val MintTextMuted = MatteTextMuted
val MintTextSubtle = MatteTextMuted
val MintAccent = MattePrimary
val EmeraldDeep = Color(0xFF0A6B3D)
val EmeraldAction = MattePrimary
val SageLight = Color(0xFF1DBF6E)
val SageEnd = MatteHeroSurface
val MintIconBg = BadgeAcademicBg
val MintIconFg = BadgeAcademicFg
val MintDivider = MatteCardBorder
val MintRingTrack = Color(0xFF0A6B3D)
val MintRingText = MatteHeroText
val MintGradeGood = StatusSuccessFg
val MintWarningAmber = MatteSecondary
val MintShadowTint = Color(0xFF0D8A4F)
val MintNavShadow = Color(0xFF0D8A4F)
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
        if (value >= 10.0) DarkDarajaPalette.validatedFg else DarkDarajaPalette.pendingFg
    } else {
        if (value >= 10.0) LightDarajaPalette.validatedFg else LightDarajaPalette.pendingFg
    }
}

fun gradeBgColorFor(value: Double?, isDark: Boolean = false): Color {
    if (value == null) return if (isDark) DarkDarajaPalette.unknownBg else LightDarajaPalette.unknownBg
    return if (isDark) {
        if (value >= 10.0) DarkDarajaPalette.validatedBg else DarkDarajaPalette.pendingBg
    } else {
        if (value >= 10.0) LightDarajaPalette.validatedBg else LightDarajaPalette.pendingBg
    }
}
