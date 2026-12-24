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
    primary = DarkDarajaPalette.green,
    onPrimary = Color(0xFF062114),
    secondary = DarkDarajaPalette.greenLight,
    onSecondary = Color(0xFF062114),
    tertiary = DarkDarajaPalette.coursFg,
    onTertiary = Color(0xFF032336),
    background = DarkDarajaPalette.bgBase,
    onBackground = DarkDarajaPalette.ink,
    surface = DarkDarajaPalette.surface,
    onSurface = DarkDarajaPalette.ink,
    surfaceVariant = DarkDarajaPalette.surface2,
    onSurfaceVariant = DarkDarajaPalette.muted,
    outline = Color(0xFF1E382C),
    error = DarkDarajaPalette.danger,
    onError = Color(0xFF2D0A0C)
)

private val LightDarajaColorScheme = lightColorScheme(
    primary = LightDarajaPalette.green,
    onPrimary = Color.White,
    secondary = LightDarajaPalette.greenLight,
    onSecondary = Color.White,
    tertiary = LightDarajaPalette.coursFg,
    onTertiary = Color.White,
    background = LightDarajaPalette.bgBase,
    onBackground = LightDarajaPalette.ink,
    surface = LightDarajaPalette.surface,
    onSurface = LightDarajaPalette.ink,
    surfaceVariant = LightDarajaPalette.surface2,
    onSurfaceVariant = LightDarajaPalette.muted,
    outline = Color(0xFFD6EAE0),
    error = LightDarajaPalette.danger,
    onError = Color.White
)

val LocalDarajaStrings = staticCompositionLocalOf { AppTranslations.arabic }
val LocalIsDarkTheme = staticCompositionLocalOf { false }
val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.ARABIC }
val LocalDarajaPalette = staticCompositionLocalOf { LightDarajaPalette }

@Composable
fun DarajaAuroraTheme(
    darkTheme: Boolean = false,
    language: AppLanguage = AppLanguage.ARABIC,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkDarajaPalette else LightDarajaPalette
    val colorScheme = if (darkTheme) DarkDarajaColorScheme else LightDarajaColorScheme
    val strings = AppTranslations.forLanguage(language)
    val typography = buildDarajaTypography(isArabic = language == AppLanguage.ARABIC)

    CompositionLocalProvider(
        LocalLayoutDirection provides language.layoutDirection,
        LocalDarajaStrings provides strings,
        LocalIsDarkTheme provides darkTheme,
        LocalAppLanguage provides language,
        LocalDarajaPalette provides palette
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content
        )
    }
}
