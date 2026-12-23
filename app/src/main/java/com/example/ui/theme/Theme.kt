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

private val DarkMintColorScheme = darkColorScheme(
    primary = MintAccent,
    onPrimary = Color(0xFF0A2417),
    secondary = Color(0xFF4CC184),
    onSecondary = Color(0xFF092014),
    tertiary = Color(0xFFD8A468),
    onTertiary = Color(0xFF281906),
    background = AuroraDarkBackground,
    onBackground = Color(0xFFEAF6EF),
    surface = AuroraDarkSurface,
    onSurface = Color(0xFFEAF6EF),
    surfaceVariant = Color(0xFF1A2E26),
    onSurfaceVariant = Color(0xFF9BB4A6),
    error = Color(0xFFE88282),
    onError = Color(0xFF2D0A0A)
)

private val LightGlassMintColorScheme = lightColorScheme(
    primary = EmeraldDeep,
    onPrimary = Color.White,
    secondary = MintAccent,
    onSecondary = MintTextPrimary,
    tertiary = MintWarningAmber,
    onTertiary = Color.White,
    background = MintBgTop,
    onBackground = MintTextPrimary,
    surface = Color.White,
    onSurface = MintTextPrimary,
    surfaceVariant = MintIconBg,
    onSurfaceVariant = MintTextMuted,
    error = GradeCoral,
    onError = Color.White
)

val LocalDarajaStrings = staticCompositionLocalOf { AppTranslations.arabic }
val LocalIsDarkTheme = staticCompositionLocalOf { false }
val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.ARABIC }

@Composable
fun DarajaAuroraTheme(
    darkTheme: Boolean = false,
    language: AppLanguage = AppLanguage.ARABIC,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkMintColorScheme else LightGlassMintColorScheme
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
