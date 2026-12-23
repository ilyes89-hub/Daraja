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

private val DarkMatteColorScheme = darkColorScheme(
    primary = MatteDarkPrimary,
    onPrimary = Color(0xFF0A1D16),
    secondary = Color(0xFFD98B52),
    onSecondary = Color(0xFF281506),
    tertiary = Color(0xFF5CA3BA),
    onTertiary = Color(0xFF082028),
    background = MatteDarkBackground,
    onBackground = MatteDarkTextPrimary,
    surface = MatteDarkSurface,
    onSurface = MatteDarkTextPrimary,
    surfaceVariant = MatteDarkTinted,
    onSurfaceVariant = MatteDarkTextMuted,
    outline = MatteDarkBorder,
    error = Color(0xFFE58288),
    onError = Color(0xFF2D0A0C)
)

private val LightMatteColorScheme = lightColorScheme(
    primary = MattePrimary,
    onPrimary = Color.White,
    secondary = MatteSecondary,
    onSecondary = Color.White,
    tertiary = StatusInfoFg,
    onTertiary = Color.White,
    background = MatteBackground,
    onBackground = MatteTextPrimary,
    surface = MatteCardSurface,
    onSurface = MatteTextPrimary,
    surfaceVariant = MatteTintedSurface,
    onSurfaceVariant = MatteTextMuted,
    outline = MatteCardBorder,
    error = StatusErrorFg,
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
    val colorScheme = if (darkTheme) DarkMatteColorScheme else LightMatteColorScheme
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
