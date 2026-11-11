package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import com.example.i18n.AppLanguage
import com.example.i18n.AppTranslations
import com.example.i18n.DarajaStrings

private val AuroraDarkColorScheme = darkColorScheme(
    primary = AuroraViolet,
    onPrimary = Color.White,
    secondary = AuroraCyan,
    onSecondary = Color(0xFF061824),
    tertiary = AuroraMagenta,
    onTertiary = Color.White,
    background = AuroraDarkBackground,
    onBackground = Color(0xFFF3F4FF),
    surface = AuroraDarkSurface,
    onSurface = Color(0xFFF3F4FF),
    surfaceVariant = Color(0xFF1C1E3B),
    onSurfaceVariant = Color(0xFFB4B9D6),
    error = GradeCoral,
    onError = Color.White
)

private val PearlLightColorScheme = lightColorScheme(
    primary = Color(0xFF5D3FD3),
    onPrimary = Color.White,
    secondary = Color(0xFF0891B2),
    onSecondary = Color.White,
    tertiary = Color(0xFFDB2777),
    onTertiary = Color.White,
    background = AuroraLightBackground,
    onBackground = Color(0xFF0F172A),
    surface = AuroraLightSurface,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE8EAFF),
    onSurfaceVariant = Color(0xFF334155),
    error = Color(0xFFE11D48),
    onError = Color.White
)

val LocalDarajaStrings = staticCompositionLocalOf { AppTranslations.arabic }
val LocalIsDarkTheme = staticCompositionLocalOf { true }
val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.ARABIC }

@Composable
fun DarajaAuroraTheme(
    darkTheme: Boolean = true,
    language: AppLanguage = AppLanguage.ARABIC,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) AuroraDarkColorScheme else PearlLightColorScheme
    val strings = AppTranslations.forLanguage(language)
    val typography = buildDarajaTypography(isArabic = language == AppLanguage.ARABIC)

    CompositionLocalProvider(
        LocalLayoutDirection provides language.layoutDirection,
        LocalDarajaStrings provides strings,
        LocalIsDarkTheme provides darkTheme,
        LocalAppLanguage provides language
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content
        )
    }
}
