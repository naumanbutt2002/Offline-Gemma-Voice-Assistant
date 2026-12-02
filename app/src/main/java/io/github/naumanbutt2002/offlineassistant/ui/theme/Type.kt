package io.github.naumanbutt2002.offlineassistant.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.naumanbutt2002.offlineassistant.R

/*
 * Bundled variable fonts (SIL Open Font License, licences in assets/licenses/): the app has no
 * internet permission, so downloadable fonts are not an option. Devanagari text falls back to the
 * system's Noto Sans Devanagari, which every Android phone ships.
 */

/**
 * One weight of a bundled variable font. The `wght` axis must be set explicitly: without it Android
 * renders the font's default instance (Space Grotesk's is Light) whatever weight is asked for.
 */
@OptIn(ExperimentalTextApi::class)
private fun variableFont(resId: Int, weight: FontWeight) =
    Font(resId, weight, variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)))

/** Reading text and UI. */
val InterFamily = FontFamily(
    variableFont(R.font.inter, FontWeight.Normal),
    variableFont(R.font.inter, FontWeight.Medium),
    variableFont(R.font.inter, FontWeight.SemiBold),
)

/** Headings and big numbers. */
val GroteskFamily = FontFamily(
    variableFont(R.font.space_grotesk, FontWeight.Medium),
    variableFont(R.font.space_grotesk, FontWeight.SemiBold),
)

/** Measured numbers: stats lines, file names, paths. */
val MonoFamily = FontFamily(
    variableFont(R.font.jetbrains_mono, FontWeight.Normal),
    variableFont(R.font.jetbrains_mono, FontWeight.Medium),
)

private val Base = TextStyle(fontFamily = InterFamily)

val AppTypography = Typography(
    displaySmall = TextStyle(fontFamily = GroteskFamily, fontWeight = FontWeight.SemiBold, fontSize = 32.sp, lineHeight = 36.sp, letterSpacing = (-0.01).em),
    headlineMedium = TextStyle(fontFamily = GroteskFamily, fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 32.sp),
    headlineSmall = TextStyle(fontFamily = GroteskFamily, fontWeight = FontWeight.SemiBold, fontSize = 26.sp, lineHeight = 32.sp),
    titleLarge = TextStyle(fontFamily = GroteskFamily, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontFamily = GroteskFamily, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 22.sp),
    titleSmall = Base.copy(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    // Assistant replies.
    bodyLarge = Base.copy(fontSize = 16.5.sp, lineHeight = 25.5.sp),
    bodyMedium = Base.copy(fontSize = 15.sp, lineHeight = 22.sp),
    bodySmall = Base.copy(fontSize = 13.sp, lineHeight = 19.sp),
    labelLarge = Base.copy(fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp),
    labelMedium = Base.copy(fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 18.sp),
    // Section headers ("MODEL", "PRIVACY"); upper-case the text where used.
    labelSmall = Base.copy(fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.06.em),
)

/** Monospace for measured numbers. Use `AppTheme.mono` or copy it with another size. */
val MonoStyle = TextStyle(fontFamily = MonoFamily, fontSize = 12.sp, lineHeight = 17.sp)
