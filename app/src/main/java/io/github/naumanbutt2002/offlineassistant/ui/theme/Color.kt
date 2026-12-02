package io.github.naumanbutt2002.offlineassistant.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/*
 * "Ink & Teal": warm paper, ink text, one deep teal accent, saffron only for live moments
 * (a reply being written, listening). Every text pair passes WCAG AA.
 */

private object Brand {
    val Paper = Color(0xFFF6F5F1)
    val Ink = Color(0xFF17191C)
    val InkSoft = Color(0xFF3D4146)
    val Muted = Color(0xFF5C6066)
    val Teal = Color(0xFF0B6E5F)
    val TealSoft = Color(0xFFDCEFEA)
    val Saffron = Color(0xFFF2B34B)
    val SaffronSoft = Color(0xFFFCEFD6)
    val SaffronText = Color(0xFF7A4A00)

    val Night = Color(0xFF0E1012)
    val NightSurface = Color(0xFF1B1F23)
    val NightText = Color(0xFFECEDEE)
    val NightMuted = Color(0xFFA3A8AE)
    val TealBright = Color(0xFF4FD1B5)
}

internal val LightColors: ColorScheme = lightColorScheme(
    primary = Brand.Teal,
    onPrimary = Color.White,
    primaryContainer = Brand.TealSoft,
    onPrimaryContainer = Color(0xFF053D35),
    inversePrimary = Brand.TealBright,
    // Ink: stop button, sheet "Done" buttons.
    secondary = Brand.Ink,
    onSecondary = Color.White,
    // User message bubble.
    secondaryContainer = Color(0xFFE9E6DF),
    onSecondaryContainer = Brand.Ink,
    // Saffron: live states only.
    tertiary = Brand.Saffron,
    onTertiary = Brand.Ink,
    tertiaryContainer = Brand.SaffronSoft,
    onTertiaryContainer = Brand.SaffronText,
    error = Color(0xFFB3261E),
    onError = Color.White,
    errorContainer = Color(0xFFF9E3E1),
    onErrorContainer = Color(0xFF5C0F0A),
    background = Brand.Paper,
    onBackground = Brand.Ink,
    surface = Brand.Paper,
    onSurface = Brand.Ink,
    surfaceVariant = Color(0xFFEEECE6),
    onSurfaceVariant = Brand.Muted,
    surfaceTint = Color.Transparent,
    inverseSurface = Brand.Ink,
    inverseOnSurface = Color(0xFFF2F1EC),
    outline = Color(0xFFC9C5BB),
    outlineVariant = Color(0xFFE2DFD7),
    scrim = Color.Black,
    surfaceBright = Color.White,
    surfaceDim = Color(0xFFE7E4DC),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFBFAF7),
    surfaceContainer = Color(0xFFF1EFEA),
    surfaceContainerHigh = Color(0xFFEEECE6),
    surfaceContainerHighest = Color(0xFFE7E4DC),
)

internal val DarkColors: ColorScheme = darkColorScheme(
    primary = Brand.TealBright,
    onPrimary = Color(0xFF00382F),
    primaryContainer = Color(0xFF12443C),
    onPrimaryContainer = Color(0xFFBDF2E4),
    inversePrimary = Brand.Teal,
    secondary = Brand.NightText,
    onSecondary = Brand.Ink,
    secondaryContainer = Color(0xFF23282D),
    onSecondaryContainer = Brand.NightText,
    tertiary = Brand.Saffron,
    onTertiary = Brand.Ink,
    tertiaryContainer = Color(0xFF4A3410),
    onTertiaryContainer = Color(0xFFFCDFA8),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC),
    background = Brand.Night,
    onBackground = Brand.NightText,
    surface = Brand.Night,
    onSurface = Brand.NightText,
    surfaceVariant = Color(0xFF23272B),
    onSurfaceVariant = Brand.NightMuted,
    surfaceTint = Color.Transparent,
    inverseSurface = Brand.NightText,
    inverseOnSurface = Brand.Ink,
    outline = Color(0xFF5A6067),
    outlineVariant = Color(0xFF2E3338),
    scrim = Color.Black,
    surfaceBright = Color(0xFF2A2F34),
    surfaceDim = Brand.Night,
    surfaceContainerLowest = Color(0xFF0A0C0D),
    surfaceContainerLow = Color(0xFF14171A),
    surfaceContainer = Brand.NightSurface,
    surfaceContainerHigh = Color(0xFF23272B),
    surfaceContainerHighest = Color(0xFF2A2F34),
)

/** Roles Material 3 has no slot for. Read them with `AppTheme.colors`. */
@Immutable
data class ExtendedColors(
    /** Cards and sheets that sit on the background. */
    val card: Color,
    /** Hairline border around cards (no shadows in this design). */
    val cardBorder: Color,
    /** Track behind segmented controls and progress bars. */
    val track: Color,
    /** Dot next to "On-device". */
    val onlineDot: Color,
)

internal val LightExtended = ExtendedColors(
    card = Color.White,
    cardBorder = Color(0xFFE2DFD7),
    track = Color(0xFFF1EFEA),
    onlineDot = Color(0xFF1D9E7E),
)

internal val DarkExtended = ExtendedColors(
    card = Color(0xFF1B1F23),
    cardBorder = Color(0xFF2E3338),
    track = Color(0xFF14171A),
    onlineDot = Color(0xFF4FD1B5),
)

/** Extended roles derived from a wallpaper (dynamic) scheme. */
internal fun ColorScheme.extended(): ExtendedColors = ExtendedColors(
    card = surfaceContainerLowest,
    cardBorder = outlineVariant,
    track = surfaceContainer,
    onlineDot = primary,
)
