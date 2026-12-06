package com.example.core.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

enum class AppThemeId(val id: String) {
    MIDNIGHT_NAVY("midnight_navy"),
    ROYAL_INDIGO("royal_indigo"),
    EMERALD_FOCUS("emerald_focus"),
    LIGHT_ACADEMIC("light_academic"),
    SUNSET_CORAL("sunset_coral"),
    ORANGE_PINK("orange_pink");

    companion object {
        fun fromId(id: String?): AppThemeId =
            entries.firstOrNull { it.id == id } ?: MIDNIGHT_NAVY
    }
}

enum class AppThemeMode(val id: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromId(id: String?): AppThemeMode =
            entries.firstOrNull { it.id == id } ?: SYSTEM
    }
}

enum class AccentPreset(val id: String) {
    DEFAULT("default"),
    AMBER_GOLD("amber_gold"),
    SKY_CYAN("sky_cyan"),
    CORAL_ROSE("coral_rose"),
    EMERALD_MINT("emerald_mint");

    companion object {
        fun fromId(id: String?): AccentPreset =
            entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}

// 1. Midnight Navy (Default)
val MidnightNavyDarkColors: ColorScheme = darkColorScheme(
    primary = Color(0xFFF5B942),
    onPrimary = Color(0xFF1A1200),
    primaryContainer = Color(0xFF3E2D00),
    onPrimaryContainer = Color(0xFFFFE09B),
    secondary = Color(0xFF6BA6FF),
    onSecondary = Color(0xFF00214E),
    secondaryContainer = Color(0xFF1A345C),
    onSecondaryContainer = Color(0xFFD6E4FF),
    tertiary = Color(0xFF42C99A),
    onTertiary = Color(0xFF002E20),
    background = Color(0xFF0B1220),
    onBackground = Color(0xFFF1F5FB),
    surface = Color(0xFF111C2E),
    onSurface = Color(0xFFF1F5FB),
    surfaceVariant = Color(0xFF192840),
    onSurfaceVariant = Color(0xFFB5C3D9),
    surfaceContainerLowest = Color(0xFF080E19),
    surfaceContainerLow = Color(0xFF111C2E),
    surfaceContainer = Color(0xFF16243A),
    surfaceContainerHigh = Color(0xFF1E2F4B),
    surfaceContainerHighest = Color(0xFF273B5C),
    outline = Color(0xFF374C6D),
    outlineVariant = Color(0xFF243551),
    error = Color(0xFFFF6B6B),
    onError = Color(0xFF3A0006),
    errorContainer = Color(0xFF5A161D),
    onErrorContainer = Color(0xFFFFDADA)
)

// 2. Royal Indigo
val RoyalIndigoDarkColors: ColorScheme = darkColorScheme(
    primary = Color(0xFF8B8CF6),
    onPrimary = Color(0xFF15124A),
    primaryContainer = Color(0xFF323078),
    onPrimaryContainer = Color(0xFFE0E0FF),
    secondary = Color(0xFFF5B942),
    onSecondary = Color(0xFF201600),
    secondaryContainer = Color(0xFF433617),
    onSecondaryContainer = Color(0xFFFFE5AD),
    tertiary = Color(0xFF5EEAD4),
    onTertiary = Color(0xFF00322B),
    background = Color(0xFF17153A),
    onBackground = Color(0xFFF3F2FF),
    surface = Color(0xFF242153),
    onSurface = Color(0xFFF3F2FF),
    surfaceVariant = Color(0xFF2E2A68),
    onSurfaceVariant = Color(0xFFC8C6EB),
    surfaceContainerLowest = Color(0xFF110F2D),
    surfaceContainerLow = Color(0xFF201D4A),
    surfaceContainer = Color(0xFF242153),
    surfaceContainerHigh = Color(0xFF2F2B69),
    surfaceContainerHighest = Color(0xFF3A357E),
    outline = Color(0xFF4F4A93),
    outlineVariant = Color(0xFF353170),
    error = Color(0xFFFF7A85),
    onError = Color(0xFF41000B)
)

// 3. Emerald Focus
val EmeraldFocusDarkColors: ColorScheme = darkColorScheme(
    primary = Color(0xFF42C99A),
    onPrimary = Color(0xFF00291C),
    primaryContainer = Color(0xFF0F4C3A),
    onPrimaryContainer = Color(0xFFC2FFE6),
    secondary = Color(0xFFF5B942),
    onSecondary = Color(0xFF241900),
    secondaryContainer = Color(0xFF3B3516),
    onSecondaryContainer = Color(0xFFFFE4A3),
    tertiary = Color(0xFF67D4FF),
    onTertiary = Color(0xFF002736),
    background = Color(0xFF092B26),
    onBackground = Color(0xFFECFBF6),
    surface = Color(0xFF123C34),
    onSurface = Color(0xFFECFBF6),
    surfaceVariant = Color(0xFF194B41),
    onSurfaceVariant = Color(0xFFB3DDD1),
    surfaceContainerLowest = Color(0xFF061F1B),
    surfaceContainerLow = Color(0xFF0F352E),
    surfaceContainer = Color(0xFF123C34),
    surfaceContainerHigh = Color(0xFF1B4F45),
    surfaceContainerHighest = Color(0xFF246155),
    outline = Color(0xFF337668),
    outlineVariant = Color(0xFF1E5247),
    error = Color(0xFFFF7B7B),
    onError = Color(0xFF3E0005)
)

// 4. Light Academic
val LightAcademicColors: ColorScheme = lightColorScheme(
    primary = Color(0xFF315CE8),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDFE6FF),
    onPrimaryContainer = Color(0xFF09236E),
    secondary = Color(0xFFD99014),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFEBC7),
    onSecondaryContainer = Color(0xFF472C00),
    tertiary = Color(0xFF0F8E67),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF5F7FB),
    onBackground = Color(0xFF172033),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF172033),
    surfaceVariant = Color(0xFFE9EEF7),
    onSurfaceVariant = Color(0xFF4F5C75),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8FAFE),
    surfaceContainer = Color(0xFFF0F4FA),
    surfaceContainerHigh = Color(0xFFE7ECF5),
    surfaceContainerHighest = Color(0xFFDCE4F0),
    outline = Color(0xFFBAC5D9),
    outlineVariant = Color(0xFFDDE3EE),
    error = Color(0xFFD13438),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFE5E6),
    onErrorContainer = Color(0xFF6B090D)
)

// 5. Sunset Coral (V2)
val SunsetCoralDarkColors: ColorScheme = darkColorScheme(
    primary = Color(0xFFFF8A4C),
    onPrimary = Color(0xFF2C1000),
    primaryContainer = Color(0xFF5D2B14),
    onPrimaryContainer = Color(0xFFFFDCC8),
    secondary = Color(0xFFF45B83),
    onSecondary = Color(0xFF380015),
    secondaryContainer = Color(0xFF5A1D35),
    onSecondaryContainer = Color(0xFFFFD9E3),
    tertiary = Color(0xFFF5C96B),
    onTertiary = Color(0xFF281C00),
    background = Color(0xFF211326),
    onBackground = Color(0xFFFDF2F7),
    surface = Color(0xFF33203A),
    onSurface = Color(0xFFFDF2F7),
    surfaceVariant = Color(0xFF41294A),
    onSurfaceVariant = Color(0xFFDCC3DC),
    surfaceContainerLowest = Color(0xFF190E1D),
    surfaceContainerLow = Color(0xFF2B1931),
    surfaceContainer = Color(0xFF33203A),
    surfaceContainerHigh = Color(0xFF402948),
    surfaceContainerHighest = Color(0xFF4F3459),
    outline = Color(0xFF6C4B78),
    outlineVariant = Color(0xFF4A3154),
    error = Color(0xFFFF7A85),
    onError = Color(0xFF41000B)
)

// 6. Orange-Pink Modern Academic (V8)
val OrangePinkLightColors: ColorScheme = lightColorScheme(
    primary = Color(0xFFFF873D),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFE5D3),
    onPrimaryContainer = Color(0xFF4D1D00),
    secondary = Color(0xFFF45191),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFDCE9),
    onSecondaryContainer = Color(0xFF4D0827),
    tertiary = Color(0xFF22C55E),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFFFF8F8),
    onBackground = Color(0xFF241B22),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF241B22),
    surfaceVariant = Color(0xFFFCEEF2),
    onSurfaceVariant = Color(0xFF786A73),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFF4F6),
    surfaceContainer = Color(0xFFFCECF0),
    surfaceContainerHigh = Color(0xFFF8E1E8),
    surfaceContainerHighest = Color(0xFFF2D6DF),
    outline = Color(0xFFD9B8C5),
    outlineVariant = Color(0xFFEFDCE3),
    error = Color(0xFFEF4444),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFE4E6),
    onErrorContainer = Color(0xFF6B090D)
)

val OrangePinkDarkColors: ColorScheme = darkColorScheme(
    primary = Color(0xFFFF873D),
    onPrimary = Color(0xFF331100),
    primaryContainer = Color(0xFF5D2608),
    onPrimaryContainer = Color(0xFFFFDFC8),
    secondary = Color(0xFFF45191),
    onSecondary = Color(0xFF3D001C),
    secondaryContainer = Color(0xFF611637),
    onSecondaryContainer = Color(0xFFFFD8E6),
    tertiary = Color(0xFF4ADE80),
    onTertiary = Color(0xFF002E14),
    background = Color(0xFF17131A),
    onBackground = Color(0xFFFBF4F7),
    surface = Color(0xFF231C28),
    onSurface = Color(0xFFFBF4F7),
    surfaceVariant = Color(0xFF302636),
    onSurfaceVariant = Color(0xFFD5C4CE),
    surfaceContainerLowest = Color(0xFF120E14),
    surfaceContainerLow = Color(0xFF1D1721),
    surfaceContainer = Color(0xFF231C28),
    surfaceContainerHigh = Color(0xFF2F2536),
    surfaceContainerHighest = Color(0xFF3B2F43),
    outline = Color(0xFF5D4B66),
    outlineVariant = Color(0xFF3D3044),
    error = Color(0xFFFF7A85),
    onError = Color(0xFF41000B)
)

val BrandOrangePinkBrush: Brush = Brush.horizontalGradient(
    colors = listOf(Color(0xFFFF873D), Color(0xFFF45191))
)

fun applyAccentPreset(base: ColorScheme, preset: AccentPreset, isLight: Boolean): ColorScheme {
    if (preset == AccentPreset.DEFAULT) return base
    return if (isLight) {
        when (preset) {
            AccentPreset.AMBER_GOLD -> base.copy(
                primary = Color(0xFFB45309),
                onPrimary = Color.White,
                primaryContainer = Color(0xFFFEF3C7),
                onPrimaryContainer = Color(0xFF451A03)
            )
            AccentPreset.SKY_CYAN -> base.copy(
                primary = Color(0xFF0284C7),
                onPrimary = Color.White,
                primaryContainer = Color(0xFFE0F2FE),
                onPrimaryContainer = Color(0xFF082F49)
            )
            AccentPreset.CORAL_ROSE -> base.copy(
                primary = Color(0xFFE11D48),
                onPrimary = Color.White,
                primaryContainer = Color(0xFFFFE4E6),
                onPrimaryContainer = Color(0xFF4C0519)
            )
            AccentPreset.EMERALD_MINT -> base.copy(
                primary = Color(0xFF059669),
                onPrimary = Color.White,
                primaryContainer = Color(0xFFD1FAE5),
                onPrimaryContainer = Color(0xFF022C22)
            )
            AccentPreset.DEFAULT -> base
        }
    } else {
        when (preset) {
            AccentPreset.AMBER_GOLD -> base.copy(
                primary = Color(0xFFF5B942),
                onPrimary = Color(0xFF1F1600),
                primaryContainer = Color(0xFF473500),
                onPrimaryContainer = Color(0xFFFFE4A3)
            )
            AccentPreset.SKY_CYAN -> base.copy(
                primary = Color(0xFF56CCF2),
                onPrimary = Color(0xFF002433),
                primaryContainer = Color(0xFF0B415A),
                onPrimaryContainer = Color(0xFFCDEEFF)
            )
            AccentPreset.CORAL_ROSE -> base.copy(
                primary = Color(0xFFFF7597),
                onPrimary = Color(0xFF330012),
                primaryContainer = Color(0xFF5D1730),
                onPrimaryContainer = Color(0xFFFFD9E2)
            )
            AccentPreset.EMERALD_MINT -> base.copy(
                primary = Color(0xFF42C99A),
                onPrimary = Color(0xFF00291C),
                primaryContainer = Color(0xFF0F4C3A),
                onPrimaryContainer = Color(0xFFC2FFE6)
            )
            AccentPreset.DEFAULT -> base
        }
    }
}

// Semantic status tokens used across exam & result UI
object QuizSemanticColors {
    val Correct = Color(0xFF22C55E)
    val Incorrect = Color(0xFFEF4444)
    val Skipped = Color(0xFFF59E0B)
    val Locked = Color(0xFF6366F1)
}
