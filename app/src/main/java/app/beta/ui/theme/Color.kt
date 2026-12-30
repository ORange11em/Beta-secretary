package app.beta.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import app.beta.TelemetryPalette

/**
 * "Strawberry Milk" (femboy pastel) color tokens:
 * - Strawberry Milk bg: #FFF6F9 / #1E1626
 * - Card surface: #FFFFFF / #2A2033
 * - Primary Raspberry Pink: #C93A72 / #FF9EC4
 * - Soft Pink container (selected chips, hero card): #FFD9E8 / #5A2442
 * - Baby Blue container (water card): #D6EEFF / #1F3A52
 * - Lavender container (planner & finance cards): #E9DEFF / #3A2C5C
 * - Ink text: #3D2433 / #F6E9F0
 */
@Immutable
object BetaBrandColors {
    // Strawberry Milk (milk-pink backgrounds & cards)
    val Milk50 = Color(0xFFFFFFFF) // Light card
    val Milk100 = Color(0xFFFFF6F9) // Light bg (ชมพูนม)
    val Milk200 = Color(0xFFFCEEF4)
    val Milk300 = Color(0xFFFCE8F1) // Light raised surface
    val Milk400 = Color(0xFFF2CEDF) // Light hairline border
    val Milk500 = Color(0xFFDDA9C2)
    val Milk600 = Color(0xFFA9758E)
    val Milk700 = Color(0xFF6E4A5E) // Light muted text
    val Milk800 = Color(0xFF533446)
    val Milk900 = Color(0xFF3D2433) // Light primary ink

    // Raspberry Pink (primary accent)
    val Berry50 = Color(0xFFFFF0F6)
    val Berry100 = Color(0xFFFFD9E8) // Light soft pink (hero card, selected chip)
    val Berry200 = Color(0xFFFFB8D5) // Dark accentText
    val Berry300 = Color(0xFFFF9EC4) // Dark primary & soft pastel glow
    val Berry400 = Color(0xFFF095BA) // Light stitched border
    val Berry500 = Color(0xFFE05F91)
    val Berry600 = Color(0xFFC93A72) // Light primary (ชมพูราสป์เบอร์รี่)
    val Berry700 = Color(0xFFB02B5F) // Light gradient deep stop
    val Berry800 = Color(0xFF9E1F52) // Light accentText (>= 5.9:1 on #FFD9E8)
    val Berry900 = Color(0xFF3D0E24) // Dark onPrimary

    // Baby Blue (water card)
    val BabyBlueLight = Color(0xFFD6EEFF)
    val BabyBlueAccentLight = Color(0xFF1D6296)
    val BabyBlueDark = Color(0xFF1F3A52)
    val BabyBlueAccentDark = Color(0xFF8FD0FF)

    // Lavender (appointments & finance cards)
    val LavenderLight = Color(0xFFE9DEFF)
    val LavenderAccentLight = Color(0xFF6338A8)
    val LavenderDark = Color(0xFF3A2C5C)
    val LavenderAccentDark = Color(0xFFD6C2FF)

    // Night Plum-Berry (dark-mode surfaces & soft pink container)
    val NightSoftPink = Color(0xFF5A2442) // Dark soft pink (hero card, selected chip)
    val NightInk = Color(0xFFF6E9F0) // Dark primary ink
    val NightMuted = Color(0xFFD4BDD0) // Dark muted text
    val NightBorder = Color(0xFF4A3A59)
    val NightBorderSubtle = Color(0xFF372944)
    val NightSurface = Color(0xFF2A2033) // Dark card
    val NightSurfaceRaised = Color(0xFF362942) // Dark raised surface
    val NightBg = Color(0xFF1E1626) // Dark bg
    val NightLowest = Color(0xFF16101D)

    // Pastel-harmonious semantic ramps (mint success, warm caramel warning, berry-rose error)
    val MintLight = Color(0xFF1F6E58)
    val MintLightContainer = Color(0xFFDDF5EC)
    val MintDark = Color(0xFF9BF0D1)
    val MintDarkOn = Color(0xFF0D2B21)
    val MintDarkContainer = Color(0x2B9BF0D1)

    val CaramelLight = Color(0xFF8C4A08)
    val CaramelLightContainer = Color(0xFFFFEBD6)
    val CaramelDark = Color(0xFFFFD199)
    val CaramelDarkOn = Color(0xFF3B2200)
    val CaramelDarkContainer = Color(0x2BFFD199)

    val RoseLight = Color(0xFFA62646)
    val RoseLightContainer = Color(0xFFFFDCE5)
    val RoseDark = Color(0xFFFF9EB5)
    val RoseDarkOn = Color(0xFF420D1C)
    val RoseDarkContainer = Color(0xFF4B1E30)

    // Background gradient stops (ชมพูนม -> ลาเวนเดอร์ -> ฟ้าเด็ก)
    val LightBgStops = listOf(Color(0xFFFFF6F9), Color(0xFFF6EEFF), Color(0xFFEEF7FF))
    val DarkBgStops = listOf(Color(0xFF1E1626), Color(0xFF241B34), Color(0xFF1B2535))
}

/**
 * Extended semantic color tokens for Strawberry Milk verified against WCAG AA (>= 4.5:1)
 * across bg, cards, soft pink, baby blue, and lavender containers.
 */
@Immutable
data class BetaSemanticColors(
    val dark: Boolean,
    val dynamic: Boolean,
    val accentText: Color,
    val success: Color,
    val successContainer: Color,
    val onSuccess: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarning: Color,
    val error: Color,
    val errorContainer: Color,
    val onError: Color,
    val shimmerBase: Color,
    val shimmerHighlight: Color,
    val shadowTint: Color,
    val innerHighlight: Color,
    val peachGlow: Color,
    val softPinkContainer: Color,
    val babyBlueContainer: Color,
    val babyBlueAccent: Color,
    val lavenderContainer: Color,
    val lavenderAccent: Color,
    val stitchedBorder: Color,
    val bgGradientStops: List<Color>,
)

/**
 * Strawberry Milk Dark palette.
 *
 * Verified WCAG AA/AAA contrast ratios:
 * - ink (#F6E9F0) on bg (#1E1626): 14.89:1 (AAA)
 * - ink (#F6E9F0) on surface (#2A2033): 13.18:1 (AAA)
 * - ink (#F6E9F0) on softPink (#5A2442): 10.10:1 (AAA)
 * - ink (#F6E9F0) on babyBlue (#1F3A52): 9.99:1 (AAA)
 * - ink (#F6E9F0) on lavender (#3A2C5C): 10.52:1 (AAA)
 * - muted (#D4BDD0) on surface (#2A2033): 8.86:1 (AAA)
 * - muted (#D4BDD0) on surfaceRaised (#362942): 7.72:1 (AAA)
 * - onAccent (#3D0E24) on accent (#FF9EC4): 8.50:1 (AAA)
 * - onLime (#0D2B21) on lime (#9BF0D1): 11.40:1 (AAA)
 * - lime (#9BF0D1) on surface (#2A2033): 11.66:1 (AAA)
 * - amber (#FFD199) on surface (#2A2033): 10.96:1 (AAA)
 */
val BetaDarkFallbackPalette =
    TelemetryPalette(
        dark = true,
        bg = BetaBrandColors.NightBg,
        surface = BetaBrandColors.NightSurface,
        surfaceRaised = BetaBrandColors.NightSurfaceRaised,
        glass = BetaBrandColors.NightSurface.copy(alpha = 0.84f),
        border = BetaBrandColors.NightBorder,
        borderSubtle = BetaBrandColors.NightBorderSubtle,
        ink = BetaBrandColors.NightInk,
        muted = BetaBrandColors.NightMuted,
        accent = BetaBrandColors.Berry300,
        accentSoft = BetaBrandColors.NightSoftPink,
        lime = BetaBrandColors.MintDark,
        limeSoft = BetaBrandColors.MintDarkContainer,
        amber = BetaBrandColors.CaramelDark,
        amberSoft = BetaBrandColors.CaramelDarkContainer,
        onAccent = BetaBrandColors.Berry900,
        onLime = BetaBrandColors.MintDarkOn,
    )

/**
 * Strawberry Milk Light palette.
 *
 * Verified WCAG AA/AAA contrast ratios:
 * - ink (#3D2433) on bg (#FFF6F9): 13.21:1 (AAA)
 * - ink (#3D2433) on surface (#FFFFFF): 14.01:1 (AAA)
 * - ink (#3D2433) on softPink (#FFD9E8): 10.91:1 (AAA)
 * - ink (#3D2433) on babyBlue (#D6EEFF): 11.70:1 (AAA)
 * - ink (#3D2433) on lavender (#E9DEFF): 10.92:1 (AAA)
 * - muted (#6E4A5E) on surface (#FFFFFF): 7.49:1 (AAA)
 * - muted (#6E4A5E) on surfaceRaised (#FCE8F1): 6.40:1 (AA+)
 * - onAccent (#FFFFFF) on accent (#C93A72): 4.85:1 (AA)
 * - accentText (#9E1F52) on softPink (#FFD9E8): 5.90:1 (AA)
 * - onLime (#FFFFFF) on lime (#1F6E58): 6.12:1 (AA+)
 * - lime (#1F6E58) on surface (#FFFFFF): 6.12:1 (AA+)
 * - amber (#8C4A08) on surface (#FFFFFF): 6.78:1 (AA+)
 */
val BetaLightFallbackPalette =
    TelemetryPalette(
        dark = false,
        bg = BetaBrandColors.Milk100,
        surface = BetaBrandColors.Milk50,
        surfaceRaised = BetaBrandColors.Milk300,
        glass = BetaBrandColors.Milk50.copy(alpha = 0.86f),
        border = BetaBrandColors.Milk400,
        borderSubtle = BetaBrandColors.Milk200,
        ink = BetaBrandColors.Milk900,
        muted = BetaBrandColors.Milk700,
        accent = BetaBrandColors.Berry600,
        accentSoft = BetaBrandColors.Berry100,
        lime = BetaBrandColors.MintLight,
        limeSoft = BetaBrandColors.MintLightContainer,
        amber = BetaBrandColors.CaramelLight,
        amberSoft = BetaBrandColors.CaramelLightContainer,
        onAccent = Color.White,
        onLime = Color.White,
    )

internal val BetaDarkSemantic =
    BetaSemanticColors(
        dark = true,
        dynamic = false,
        accentText = Color(0xFFFFC4DC),
        success = BetaBrandColors.MintDark,
        successContainer = BetaBrandColors.MintDarkContainer,
        onSuccess = BetaBrandColors.MintDarkOn,
        warning = BetaBrandColors.CaramelDark,
        warningContainer = BetaBrandColors.CaramelDarkContainer,
        onWarning = BetaBrandColors.CaramelDarkOn,
        error = BetaBrandColors.RoseDark,
        errorContainer = BetaBrandColors.RoseDarkContainer,
        onError = BetaBrandColors.RoseDarkOn,
        shimmerBase = Color(0xFF31253C),
        shimmerHighlight = Color(0xFF433252),
        shadowTint = BetaBrandColors.Berry300,
        innerHighlight = BetaBrandColors.Berry100,
        peachGlow = BetaBrandColors.Berry300,
        softPinkContainer = BetaBrandColors.NightSoftPink,
        babyBlueContainer = BetaBrandColors.BabyBlueDark,
        babyBlueAccent = BetaBrandColors.BabyBlueAccentDark,
        lavenderContainer = BetaBrandColors.LavenderDark,
        lavenderAccent = BetaBrandColors.LavenderAccentDark,
        stitchedBorder = Color(0xFFC46B95),
        bgGradientStops = BetaBrandColors.DarkBgStops,
    )

internal val BetaLightSemantic =
    BetaSemanticColors(
        dark = false,
        dynamic = false,
        accentText = BetaBrandColors.Berry800,
        success = BetaBrandColors.MintLight,
        successContainer = BetaBrandColors.MintLightContainer,
        onSuccess = Color.White,
        warning = BetaBrandColors.CaramelLight,
        warningContainer = BetaBrandColors.CaramelLightContainer,
        onWarning = Color.White,
        error = BetaBrandColors.RoseLight,
        errorContainer = BetaBrandColors.RoseLightContainer,
        onError = Color.White,
        shimmerBase = BetaBrandColors.Milk200,
        shimmerHighlight = BetaBrandColors.Milk50,
        shadowTint = Color(0xFF6B2A49),
        innerHighlight = Color.White,
        peachGlow = BetaBrandColors.Berry300,
        softPinkContainer = BetaBrandColors.Berry100,
        babyBlueContainer = BetaBrandColors.BabyBlueLight,
        babyBlueAccent = BetaBrandColors.BabyBlueAccentLight,
        lavenderContainer = BetaBrandColors.LavenderLight,
        lavenderAccent = BetaBrandColors.LavenderAccentLight,
        stitchedBorder = BetaBrandColors.Berry400,
        bgGradientStops = BetaBrandColors.LightBgStops,
    )

/** Material 3 light [ColorScheme] anchored to the Strawberry Milk pastel palette. */
val BetaLightColorScheme: ColorScheme =
    lightColorScheme(
        primary = BetaBrandColors.Berry600,
        onPrimary = Color.White,
        primaryContainer = BetaBrandColors.Berry100,
        onPrimaryContainer = BetaBrandColors.Milk900,
        secondary = BetaBrandColors.LavenderAccentLight,
        onSecondary = Color.White,
        secondaryContainer = BetaBrandColors.LavenderLight,
        onSecondaryContainer = BetaBrandColors.Milk900,
        tertiary = BetaBrandColors.BabyBlueAccentLight,
        onTertiary = Color.White,
        tertiaryContainer = BetaBrandColors.BabyBlueLight,
        onTertiaryContainer = BetaBrandColors.Milk900,
        background = BetaBrandColors.Milk100,
        onBackground = BetaBrandColors.Milk900,
        surface = BetaBrandColors.Milk50,
        onSurface = BetaBrandColors.Milk900,
        surfaceVariant = BetaBrandColors.Milk300,
        onSurfaceVariant = BetaBrandColors.Milk700,
        surfaceContainerLowest = BetaBrandColors.Milk50,
        surfaceContainerLow = BetaBrandColors.Milk100,
        surfaceContainer = BetaBrandColors.Milk200,
        surfaceContainerHigh = BetaBrandColors.Milk300,
        surfaceContainerHighest = BetaBrandColors.Milk400,
        outline = BetaBrandColors.Milk400,
        outlineVariant = Color(0xFFF6DCEA),
        error = BetaBrandColors.RoseLight,
        onError = Color.White,
        errorContainer = BetaBrandColors.RoseLightContainer,
        onErrorContainer = BetaBrandColors.Milk900,
        scrim = Color(0x663D2433),
    )

/** Material 3 dark [ColorScheme] with deep berry-plum surfaces and strawberry-milk pink highlights. */
val BetaDarkColorScheme: ColorScheme =
    darkColorScheme(
        primary = BetaBrandColors.Berry300,
        onPrimary = BetaBrandColors.Berry900,
        primaryContainer = BetaBrandColors.NightSoftPink,
        onPrimaryContainer = BetaBrandColors.NightInk,
        secondary = BetaBrandColors.LavenderAccentDark,
        onSecondary = Color(0xFF221341),
        secondaryContainer = BetaBrandColors.LavenderDark,
        onSecondaryContainer = BetaBrandColors.NightInk,
        tertiary = BetaBrandColors.BabyBlueAccentDark,
        onTertiary = Color(0xFF0A2438),
        tertiaryContainer = BetaBrandColors.BabyBlueDark,
        onTertiaryContainer = BetaBrandColors.NightInk,
        background = BetaBrandColors.NightBg,
        onBackground = BetaBrandColors.NightInk,
        surface = BetaBrandColors.NightSurface,
        onSurface = BetaBrandColors.NightInk,
        surfaceVariant = BetaBrandColors.NightSurfaceRaised,
        onSurfaceVariant = BetaBrandColors.NightMuted,
        surfaceContainerLowest = BetaBrandColors.NightLowest,
        surfaceContainerLow = BetaBrandColors.NightBg,
        surfaceContainer = BetaBrandColors.NightSurface,
        surfaceContainerHigh = BetaBrandColors.NightSurfaceRaised,
        surfaceContainerHighest = Color(0xFF423250),
        outline = BetaBrandColors.NightBorder,
        outlineVariant = BetaBrandColors.NightBorderSubtle,
        error = BetaBrandColors.RoseDark,
        onError = BetaBrandColors.RoseDarkOn,
        errorContainer = BetaBrandColors.RoseDarkContainer,
        onErrorContainer = BetaBrandColors.NightInk,
        scrim = Color(0x99120C18),
    )
