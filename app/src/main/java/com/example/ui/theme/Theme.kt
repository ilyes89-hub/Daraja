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

private val DarkDarajaColorScheme = darkColorScheme(
    primary = Color(0xFF2E7D52),
    onPrimary = Color(0xFFECF5EE),
    secondary = Color(0xFF6FD49B),
    onSecondary = Color(0xFF0D1410),
    tertiary = DarkDarajaPalette.skyFg,
    onTertiary = Color(0xFF032336),
    background = DarkDarajaPalette.bgBase,
    onBackground = DarkDarajaPalette.ink,
    surface = Color(0xFF16221C),
    onSurface = DarkDarajaPalette.ink,
    surfaceVariant = Color(0xFF1D2D25),
    onSurfaceVariant = DarkDarajaPalette.muted,
    outline = Color(0xFF253A30),
    error = DarkDarajaPalette.roseFg,
    onError = Color(0xFF2D0A0C)
)

private val LightDarajaColorScheme = lightColorScheme(
    primary = LightDarajaPalette.green,
    onPrimary = Color.White,
    secondary = LightDarajaPalette.greenLight,
    onSecondary = Color.White,
    tertiary = LightDarajaPalette.skyFg,
    onTertiary = Color.White,
    background = LightDarajaPalette.bgBase,
    onBackground = LightDarajaPalette.ink,
    surface = Color(0xFFFFFFFF),
    onSurface = LightDarajaPalette.ink,
    surfaceVariant = LightDarajaPalette.bgTint,
    onSurfaceVariant = LightDarajaPalette.muted,
    outline = Color(0xFFD6EAE0),
    error = LightDarajaPalette.roseFg,
    onError = Color.White
)

val LocalDarajaStrings = staticCompositionLocalOf { AppTranslations.arabic }
val LocalIsDarkTheme = staticCompositionLocalOf { false }
val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.ARABIC }
val LocalDarajaPalette = staticCompositionLocalOf { LightDarajaPalette }
val LocalAccentPalette = staticCompositionLocalOf { DarajaAccentPalette.EMERALD }

@Composable
fun DarajaAuroraTheme(
    darkTheme: Boolean = false,
    language: AppLanguage = AppLanguage.ARABIC,
    accentPalette: DarajaAccentPalette = DarajaAccentPalette.EMERALD,
    content: @Composable () -> Unit
) {
    val palette = buildDarajaPalette(isDark = darkTheme, accent = accentPalette)
    val colorScheme = if (darkTheme) {
        DarkDarajaColorScheme.copy(
            primary = palette.deepGreenStart,
            secondary = palette.green,
            background = palette.bgBase,
            surface = palette.surface.copy(alpha = 1f),
            surfaceVariant = palette.surface2.copy(alpha = 1f),
            outline = palette.border.copy(alpha = 0.28f)
        )
    } else {
        LightDarajaColorScheme.copy(
            primary = palette.green,
            secondary = palette.greenLight,
            background = palette.bgBase,
            surfaceVariant = palette.bgTint,
            outline = palette.border.copy(alpha = 0.28f)
        )
    }
    val strings = AppTranslations.forLanguage(language)
    val typography = buildDarajaTypography(isArabic = language == AppLanguage.ARABIC)

    CompositionLocalProvider(
        LocalLayoutDirection provides language.layoutDirection,
        LocalDarajaStrings provides strings,
        LocalIsDarkTheme provides darkTheme,
        LocalAppLanguage provides language,
        LocalDarajaPalette provides palette,
        LocalAccentPalette provides accentPalette
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content
        )
    }
}
