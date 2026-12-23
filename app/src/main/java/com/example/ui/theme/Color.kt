package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Matte Design System — Light (Default, Zero Gloss / Zero Transparency)
val MatteBackground = Color(0xFFF1F3EE)      // Warm stone
val MatteCardSurface = Color(0xFFFFFFFF)     // Pure matte paper
val MatteCardBorder = Color(0xFFDCE1DA)      // Crisp 1.dp hairline border
val MatteHeroSurface = Color(0xFF1B4D3E)     // Deep matte pine
val MatteHeroText = Color(0xFFF4F7F4)        // Crisp off-white
val MatteHeroSubtext = Color(0xFFB7CEC3)     // Muted sage subtitle
val MatteHeroBadgeBg = Color(0xFF286150)     // Subtle solid badge inside dark hero
val MatteTintedSurface = Color(0xFFE5EAE4)   // Sage-mist (pills, chips, inactive tiles)

val MatteTextPrimary = Color(0xFF14231D)     // Deep charcoal-pine
val MatteTextMuted = Color(0xFF596B63)       // Matte slate-sage
val MattePrimary = Color(0xFF1B4D3E)         // Deep matte pine accent
val MatteSecondary = Color(0xFFC06E35)       // Matte terracotta-amber accent

// Matte Status Colors (calm, flat solid pairs)
val StatusSuccessFg = Color(0xFF1E6B4B)
val StatusSuccessBg = Color(0xFFE1F0E8)
val StatusWarningFg = Color(0xFF8F4E1E)
val StatusWarningBg = Color(0xFFF7E8DC)
val StatusErrorFg = Color(0xFF9E2F36)
val StatusErrorBg = Color(0xFFF8E3E4)
val StatusInfoFg = Color(0xFF1E5B70)
val StatusInfoBg = Color(0xFFDFEEF3)

// Distinctive Category Icon Badge Colors (solid, zero transparency)
val BadgeAcademicFg = Color(0xFF1B4D3E)
val BadgeAcademicBg = Color(0xFFE1ECE7)
val BadgeMealsFg = Color(0xFFB85F24)
val BadgeMealsBg = Color(0xFFF6E6D9)
val BadgeTransportFg = Color(0xFF195B73)
val BadgeTransportBg = Color(0xFFDDECF1)
val BadgeExamsFg = Color(0xFF4B4782)
val BadgeExamsBg = Color(0xFFE7E6F3)
val BadgeCardFg = Color(0xFF1B4D3E)
val BadgeCardBg = Color(0xFFD9EAE2)
val BadgeSettingsFg = Color(0xFF3D4E47)
val BadgeSettingsBg = Color(0xFFE4E8E5)

// Dark Mode Matte Foundations (Optional in Settings — flat, zero gloss)
val MatteDarkBackground = Color(0xFF0E1915)
val MatteDarkSurface = Color(0xFF162620)
val MatteDarkBorder = Color(0xFF263B32)
val MatteDarkTinted = Color(0xFF1E322B)
val MatteDarkHero = Color(0xFF1B4D3E)
val MatteDarkTextPrimary = Color(0xFFEDF3EE)
val MatteDarkTextMuted = Color(0xFF9BB0A6)
val MatteDarkPrimary = Color(0xFF56B88D)

// Backwards-compatible token aliases mapped strictly to Matte Design System
val MintBgTop = MatteBackground
val MintBgMid = MatteBackground
val MintBgEnd = MatteBackground
val MintGlowTopEnd = MatteBackground
val MintGlowStartMid = MatteBackground

val MintTextPrimary = MatteTextPrimary
val MintTextStrong = MatteTextPrimary
val MintTextMuted = MatteTextMuted
val MintTextSubtle = MatteTextMuted

val MintAccent = MattePrimary
val EmeraldDeep = MattePrimary
val EmeraldAction = MattePrimary
val SageLight = MatteHeroSurface
val SageEnd = MatteHeroSurface
val MintIconBg = BadgeAcademicBg
val MintIconFg = BadgeAcademicFg
val MintDivider = MatteCardBorder
val MintRingTrack = Color(0xFF2F6957)
val MintRingText = MatteHeroText
val MintGradeGood = StatusSuccessFg
val MintWarningAmber = MatteSecondary

val MintShadowTint = Color.Transparent
val MintNavShadow = Color.Transparent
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

// Grade Visual Color Cues (/20 Scale - Visual Only)
val GradeEmerald = StatusSuccessFg
val GradeCyan = MattePrimary
val GradeAmber = StatusWarningFg
val GradeCoral = StatusErrorFg
val GradeUnpublished = MatteTextMuted

/**
 * Visual-only color helper for grades on the /20 scale.
 * Never alters or rounds the grade number itself.
 */
fun gradeColorFor(value: Double?, isDark: Boolean = false): Color {
    if (value == null) return if (isDark) MatteDarkTextMuted else GradeUnpublished
    return if (isDark) {
        when {
            value >= 10.0 -> Color(0xFF6CD3A4)
            else -> Color(0xFFE8A472)
        }
    } else {
        when {
            value >= 10.0 -> StatusSuccessFg
            else -> StatusWarningFg
        }
    }
}

fun gradeBgColorFor(value: Double?, isDark: Boolean = false): Color {
    if (value == null) return if (isDark) MatteDarkTinted else MatteTintedSurface
    return if (isDark) {
        when {
            value >= 10.0 -> Color(0xFF19382A)
            else -> Color(0xFF3A281A)
        }
    } else {
        when {
            value >= 10.0 -> StatusSuccessBg
            else -> StatusWarningBg
        }
    }
}
