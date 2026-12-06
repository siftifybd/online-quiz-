package com.example.core.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

val OnlineQuizShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

data class ThemeAppearance(
    val themeId: AppThemeId = AppThemeId.MIDNIGHT_NAVY,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val accentPreset: AccentPreset = AccentPreset.DEFAULT,
    val reduceMotion: Boolean = false,
    val textScale: Float = 1.0f
)

val LocalReduceMotion = staticCompositionLocalOf { false }

@Composable
fun OnlineQuizTheme(
    appearance: ThemeAppearance = ThemeAppearance(),
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val baseScheme = when (appearance.themeMode) {
        AppThemeMode.LIGHT -> when (appearance.themeId) {
            AppThemeId.ORANGE_PINK -> OrangePinkLightColors
            else -> LightAcademicColors
        }
        AppThemeMode.DARK -> when (appearance.themeId) {
            AppThemeId.MIDNIGHT_NAVY, AppThemeId.LIGHT_ACADEMIC -> MidnightNavyDarkColors
            AppThemeId.ROYAL_INDIGO -> RoyalIndigoDarkColors
            AppThemeId.EMERALD_FOCUS -> EmeraldFocusDarkColors
            AppThemeId.SUNSET_CORAL -> SunsetCoralDarkColors
            AppThemeId.ORANGE_PINK -> OrangePinkDarkColors
        }
        AppThemeMode.SYSTEM -> when (appearance.themeId) {
            AppThemeId.MIDNIGHT_NAVY -> MidnightNavyDarkColors
            AppThemeId.ROYAL_INDIGO -> RoyalIndigoDarkColors
            AppThemeId.EMERALD_FOCUS -> EmeraldFocusDarkColors
            AppThemeId.SUNSET_CORAL -> SunsetCoralDarkColors
            AppThemeId.LIGHT_ACADEMIC -> if (systemDark) MidnightNavyDarkColors else LightAcademicColors
            AppThemeId.ORANGE_PINK -> if (systemDark) OrangePinkDarkColors else OrangePinkLightColors
        }
    }
    val isLight = baseScheme.background.luminance() > 0.5f
    val colorScheme = applyAccentPreset(baseScheme, appearance.accentPreset, isLight)

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = isLight
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = isLight
            }
        }
    }

    CompositionLocalProvider(LocalReduceMotion provides appearance.reduceMotion) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildOnlineQuizTypography(appearance.textScale),
            shapes = OnlineQuizShapes,
            content = content
        )
    }
}
