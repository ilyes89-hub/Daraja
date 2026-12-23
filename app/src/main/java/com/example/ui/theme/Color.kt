package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Light Glass / Mint Edition Foundations (Default)
val MintBgTop = Color(0xFFF8FCF9)
val MintBgMid = Color(0xFFEDF7F0)
val MintBgEnd = Color(0xFFF8FBF8)
val MintGlowTopEnd = Color(0xFF97E0B9)
val MintGlowStartMid = Color(0xFFCFEFDC)

val MintTextPrimary = Color(0xFF18352A)
val MintTextStrong = Color(0xFF244C35)
val MintTextMuted = Color(0xFF71867B)
val MintTextSubtle = Color(0xFF82988A)

val MintAccent = Color(0xFF66C991)
val EmeraldDeep = Color(0xFF299864)
val EmeraldAction = Color(0xFF329B69)
val SageLight = Color(0xFFD9F5E4)
val SageEnd = Color(0xFFC7ECD7)
val MintIconBg = Color(0xFFE8F7ED)
val MintIconFg = Color(0xFF3A9868)
val MintDivider = Color(0xFFE7F1E9)
val MintRingTrack = Color(0xFFE2EEE6)
val MintRingText = Color(0xFF285A3D)
val MintGradeGood = Color(0xFF269968)
val MintWarningAmber = Color(0xFFBD884A)

val MintShadowTint = Color(0xFF36694B)
val MintNavShadow = Color(0xFF266943)
val MintNavInactive = Color(0xFF6B8275)
val MintNavActiveStart = Color(0xFFE0F9E9)
val MintNavActiveBorder = Color(0xFF7DCC97)

// Dark Mode Foundations (Optional in Settings)
val AuroraDarkBackground = Color(0xFF0C1713)
val AuroraDarkSurface = Color(0xFF13221C)
val AuroraLightBackground = MintBgTop
val AuroraLightSurface = Color(0xFFFFFFFF)

// Semantic Brand Accents (theme-harmonized Mint/Emerald)
val AuroraViolet = EmeraldDeep
val AuroraCyan = MintAccent
val AuroraMagenta = MintWarningAmber

// Grade Visual Color Cues (/20 Scale - Visual Only)
val GradeEmerald = Color(0xFF269968) // >= 10 in Mint / >= 16
val GradeCyan = Color(0xFF299864)    // 12 - 16
val GradeAmber = Color(0xFFBD884A)   // < 10 warning / 10 - 12
val GradeCoral = Color(0xFFC85C5C)   // Error / critical
val GradeUnpublished = Color(0xFF82988A) // null / not published yet

/**
 * Visual-only color helper for grades on the /20 scale.
 * Never alters or rounds the grade number itself.
 */
fun gradeColorFor(value: Double?, isDark: Boolean = false): Color {
    if (value == null) return if (isDark) Color(0xFF91A89B) else GradeUnpublished
    return if (isDark) {
        when {
            value >= 10.0 -> Color(0xFF56D294)
            else -> Color(0xFFE0A96A)
        }
    } else {
        when {
            value >= 10.0 -> MintGradeGood
            else -> MintWarningAmber
        }
    }
}
