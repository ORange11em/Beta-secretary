package app.beta.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp
import app.beta.R

/**
 * Display / heading font family: Mali (cozy handwritten Japanese-stationery warmth).
 */
val BetaDisplayFontFamily: FontFamily =
    FontFamily(
        Font(R.font.mali_regular, FontWeight.Normal),
        Font(R.font.mali_medium, FontWeight.Medium),
        Font(R.font.mali_semibold, FontWeight.SemiBold),
        Font(R.font.mali_bold, FontWeight.Bold),
    )

/**
 * Body / UI / numeric font family: IBM Plex Sans Thai Looped (soft looped terminals, crisp Thai vowels).
 */
val BetaBodyFontFamily: FontFamily =
    FontFamily(
        Font(R.font.ibm_plex_sans_thai_looped_regular, FontWeight.Normal),
        Font(R.font.ibm_plex_sans_thai_looped_medium, FontWeight.Medium),
        Font(R.font.ibm_plex_sans_thai_looped_semibold, FontWeight.SemiBold),
        Font(R.font.ibm_plex_sans_thai_looped_bold, FontWeight.Bold),
    )

/**
 * Bundled legacy Noto Sans Thai family retained for preview/fallback references.
 */
val BetaLegacyThaiFontFamily: FontFamily =
    FontFamily(
        Font(R.font.thai, FontWeight.Normal),
        Font(R.font.thai, FontWeight.Medium),
        Font(R.font.thai_bold, FontWeight.SemiBold),
        Font(R.font.thai_bold, FontWeight.Bold),
    )

/**
 * Builds a Material 3 [Typography] with bold Mali display/headings vs. IBM Plex Sans Thai Looped body,
 * and Thai-safe line heights (>= 1.5x fontSize) plus untrimmed font padding so upper vowels,
 * tone marks (ิ ี ึ ื ่ ้ ๊ ๋ ็ ์), and lower vowels (ุ ู) are never clipped.
 */
fun betaThaiTypography(
    displayFont: FontFamily,
    bodyFont: FontFamily = displayFont,
): Typography {
    val thaiLineHeightStyle =
        LineHeightStyle(
            alignment = LineHeightStyle.Alignment.Center,
            trim = LineHeightStyle.Trim.None,
        )
    val thaiPlatformStyle = PlatformTextStyle(includeFontPadding = true)

    fun thaiStyle(
        family: FontFamily,
        sizeSp: Float,
        lineHeightSp: Float,
        weight: FontWeight = FontWeight.Normal,
        letterSpacingSp: Float = 0f,
    ): TextStyle =
        TextStyle(
            fontFamily = family,
            fontWeight = weight,
            fontSize = sizeSp.sp,
            lineHeight = lineHeightSp.sp,
            letterSpacing = letterSpacingSp.sp,
            platformStyle = thaiPlatformStyle,
            lineHeightStyle = thaiLineHeightStyle,
        )

    return Typography(
        displayLarge = thaiStyle(displayFont, 40f, 62f, FontWeight.Bold, -0.25f),
        displayMedium = thaiStyle(displayFont, 34f, 52f, FontWeight.Bold, -0.15f),
        displaySmall = thaiStyle(displayFont, 28f, 44f, FontWeight.Bold),
        headlineLarge = thaiStyle(displayFont, 25f, 39f, FontWeight.Bold),
        headlineMedium = thaiStyle(displayFont, 22f, 34f, FontWeight.Bold),
        headlineSmall = thaiStyle(displayFont, 20f, 31f, FontWeight.Bold),
        titleLarge = thaiStyle(displayFont, 19f, 30f, FontWeight.Bold),
        titleMedium = thaiStyle(bodyFont, 16f, 25f, FontWeight.SemiBold),
        titleSmall = thaiStyle(bodyFont, 14f, 22f, FontWeight.SemiBold),
        bodyLarge = thaiStyle(bodyFont, 16f, 26f, FontWeight.Normal),
        bodyMedium = thaiStyle(bodyFont, 14f, 22f, FontWeight.Normal),
        bodySmall = thaiStyle(bodyFont, 12f, 19f, FontWeight.Normal),
        labelLarge = thaiStyle(bodyFont, 15f, 23f, FontWeight.SemiBold, 0.1f),
        labelMedium = thaiStyle(bodyFont, 13f, 20f, FontWeight.Medium, 0.2f),
        labelSmall = thaiStyle(bodyFont, 11f, 17f, FontWeight.SemiBold, 0.45f),
    )
}

/** Single-family overload preserved for callers/tests passing a single [FontFamily]. */
fun betaThaiTypography(fontFamily: FontFamily): Typography =
    betaThaiTypography(displayFont = fontFamily, bodyFont = fontFamily)

/** Strawberry Milk typography pairing bold Mali headings with IBM Plex Sans Thai Looped body text. */
val BetaTypography: Typography =
    betaThaiTypography(
        displayFont = BetaDisplayFontFamily,
        bodyFont = BetaBodyFontFamily,
    )
