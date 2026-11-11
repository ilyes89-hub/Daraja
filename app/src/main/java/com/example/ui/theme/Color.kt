package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Aurora Glass Dark & Light Foundations
val AuroraDarkBackground = Color(0xFF0B0B1A)
val AuroraDarkSurface = Color(0xFF13142B)
val AuroraLightBackground = Color(0xFFF5F6FF)
val AuroraLightSurface = Color(0xFFFFFFFF)

// Aurora Accent Blobs & Brand Colors
val AuroraViolet = Color(0xFF7C5CFF)
val AuroraCyan = Color(0xFF22D3EE)
val AuroraMagenta = Color(0xFFFF5CA8)

// Grade Visual Color Cues (/20 Scale - Visual Only)
val GradeEmerald = Color(0xFF34D399) // >= 16
val GradeCyan = Color(0xFF22D3EE)    // 12 - 16
val GradeAmber = Color(0xFFFBBF24)   // 10 - 12
val GradeCoral = Color(0xFFFB7185)   // < 10
val GradeUnpublished = Color(0xFF94A3B8) // null / not published yet

/**
 * Visual-only color helper for grades on the /20 scale.
 * Never alters or rounds the grade number itself.
 */
fun gradeColorFor(value: Double?): Color {
    if (value == null) return GradeUnpublished
    return when {
        value >= 16.0 -> GradeEmerald
        value >= 12.0 -> GradeCyan
        value >= 10.0 -> GradeAmber
        else -> GradeCoral
    }
}
