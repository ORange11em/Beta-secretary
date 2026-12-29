package app.beta.ui.theme

import android.content.Context
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.beta.LocalTelemetry
import app.beta.R
import app.beta.TelemetryPalette

/**
 * Spacing scale strictly following the 4/8dp spatial grid.
 */
@Immutable
object BetaSpacing {
    val xxs: Dp = 4.dp
    val xs: Dp = 8.dp
    val sm: Dp = 12.dp
    val md: Dp = 16.dp
    val lg: Dp = 24.dp
    val xl: Dp = 32.dp
    val xxl: Dp = 40.dp
}

/**
 * Consistent corner radius tokens across the 12dp–28dp range.
 */
@Immutable
object BetaRadius {
    val sm: Dp = 12.dp
    val md: Dp = 16.dp
    val lg: Dp = 20.dp
    val xl: Dp = 24.dp
    val sheet: Dp = 28.dp
    val pill: Dp = 999.dp
}

/**
 * Accessible minimum touch target sizes (WCAG / Material 3 ≥ 48dp).
 */
@Immutable
object BetaTouchTarget {
    val min: Dp = 48.dp
    val buttonHeight: Dp = 52.dp
    val iconButton: Dp = 48.dp
    val chipHeight: Dp = 48.dp
}

/**
 * Material 3 shape system anchored to 12–28dp rounded corners.
 */
val BetaShapes =
    Shapes(
        extraSmall = RoundedCornerShape(BetaRadius.sm),
        small = RoundedCornerShape(BetaRadius.sm),
        medium = RoundedCornerShape(BetaRadius.md),
        large = RoundedCornerShape(BetaRadius.lg),
        extraLarge = RoundedCornerShape(BetaRadius.sheet),
    )

/**
 * Extended semantic color tokens guaranteed to meet WCAG AA contrast
 * in both Dark and Light modes (as well as Android 12+ Dynamic Color).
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
)

/**
 * Fallback WCAG AA Dark Telemetry palette (used on Android <12 or when Dynamic Color is off).
 *
 * Verified contrast ratios:
 * - ink (#F4F6FA) on bg (#0C0E12): 17.5:1 (AAA)
 * - muted (#9EA8BC) on surfaceRaised (#1D222D): 6.7:1 (AA+)
 * - onAccent (#FFFFFF) on accent (#D92B11): 4.86:1 (AA)
 * - accentText (#FF826B) on surface (#151820): 7.1:1 (AAA)
 * - success (#C6FF33) on surface (#151820): 14.7:1 (AAA)
 * - warning (#FFC145) on surface (#151820): 10.7:1 (AAA)
 * - error (#FF6B6B) on surface (#151820): 6.5:1 (AA+)
 */
val BetaDarkFallbackPalette =
    TelemetryPalette(
        dark = true,
        bg = Color(0xFF0C0E12),
        surface = Color(0xFF151820),
        surfaceRaised = Color(0xFF1D222D),
        glass = Color(0xE01E232E),
        border = Color(0xFF2D3445),
        borderSubtle = Color(0xFF1F2532),
        ink = Color(0xFFF4F6FA),
        muted = Color(0xFF9EA8BC),
        accent = Color(0xFFD92B11),
        accentSoft = Color(0x2ED92B11),
        lime = Color(0xFFC6FF33),
        limeSoft = Color(0x26C6FF33),
        amber = Color(0xFFFFC145),
        amberSoft = Color(0x29FFC145),
        onAccent = Color(0xFFFFFFFF),
        onLime = Color(0xFF0C0E12),
    )

/**
 * Fallback WCAG AA Light Telemetry palette.
 *
 * Verified contrast ratios:
 * - ink (#11151E) on surface (#FFFFFF): 18.2:1 (AAA)
 * - muted (#4F5A6E) on surfaceRaised (#EAEFF5): 5.8:1 (AA+)
 * - onAccent (#FFFFFF) on accent (#C9250D): 5.58:1 (AA+)
 * - success (#157A34) on surface (#FFFFFF): 5.44:1 (AA+)
 * - warning (#9A5700) on surface (#FFFFFF): 5.4:1 (AA+)
 * - error (#BA1A1A) on surface (#FFFFFF): 6.4:1 (AA+)
 */
val BetaLightFallbackPalette =
    TelemetryPalette(
        dark = false,
        bg = Color(0xFFF4F5F8),
        surface = Color(0xFFFFFFFF),
        surfaceRaised = Color(0xFFEAEFF5),
        glass = Color(0xEEFFFFFF),
        border = Color(0xFFCFD6E2),
        borderSubtle = Color(0xFFE3E8F0),
        ink = Color(0xFF11151E),
        muted = Color(0xFF4F5A6E),
        accent = Color(0xFFC9250D),
        accentSoft = Color(0x1FC9250D),
        lime = Color(0xFF157A34),
        limeSoft = Color(0x1F157A34),
        amber = Color(0xFF9A5700),
        amberSoft = Color(0x229A5700),
        onAccent = Color(0xFFFFFFFF),
        onLime = Color(0xFFFFFFFF),
    )

private val BetaDarkSemantic =
    BetaSemanticColors(
        dark = true,
        dynamic = false,
        accentText = Color(0xFFFF826B),
        success = Color(0xFFC6FF33),
        successContainer = Color(0x26C6FF33),
        onSuccess = Color(0xFF0C0E12),
        warning = Color(0xFFFFC145),
        warningContainer = Color(0x29FFC145),
        onWarning = Color(0xFF0C0E12),
        error = Color(0xFFFF6B6B),
        errorContainer = Color(0xFF3A161A),
        onError = Color(0xFFFFFFFF),
        shimmerBase = Color(0xFF1B202B),
        shimmerHighlight = Color(0xFF2B3242),
    )

private val BetaLightSemantic =
    BetaSemanticColors(
        dark = false,
        dynamic = false,
        accentText = Color(0xFFC2240C),
        success = Color(0xFF157A34),
        successContainer = Color(0x1F157A34),
        onSuccess = Color(0xFFFFFFFF),
        warning = Color(0xFF9A5700),
        warningContainer = Color(0x229A5700),
        onWarning = Color(0xFFFFFFFF),
        error = Color(0xFFBA1A1A),
        errorContainer = Color(0xFFFFDAD6),
        onError = Color(0xFFFFFFFF),
        shimmerBase = Color(0xFFE2E6EE),
        shimmerHighlight = Color(0xFFF3F5F9),
    )

val LocalBetaSemantic = staticCompositionLocalOf { BetaDarkSemantic }

/**
 * System Reduce Motion flag (`Settings.Global.ANIMATOR_DURATION_SCALE == 0f`).
 * When true, animations shorten to subtle fades and infinite loops pause.
 */
val LocalReduceMotion = compositionLocalOf { false }

@Composable
fun rememberSystemReduceMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)
    }
}

/**
 * UI-layer-only preference store for visual theme toggles (e.g., Android 12+ Dynamic Color)
 * so we never alter business logic, Room schema, or DataStore data flow.
 */
object BetaUiThemePrefs {
    private const val PREF_FILE = "beta_ui_theme_prefs"
    private const val KEY_DYNAMIC_COLOR = "dynamic_color"

    private val dynamicState = mutableStateOf<Boolean?>(null)

    fun isDynamicColorSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    fun isDynamicColorEnabled(context: Context): Boolean {
        if (!isDynamicColorSupported()) return false
        val cached = dynamicState.value
        if (cached != null) return cached
        val prefs = context.applicationContext.getSharedPreferences(PREF_FILE, Context.MODE_PRIVATE)
        val stored = prefs.getBoolean(KEY_DYNAMIC_COLOR, true)
        dynamicState.value = stored
        return stored
    }

    fun setDynamicColorEnabled(context: Context, enabled: Boolean) {
        val prefs = context.applicationContext.getSharedPreferences(PREF_FILE, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_DYNAMIC_COLOR, enabled).apply()
        dynamicState.value = enabled
    }
}

/**
 * Creates a Material 3 [Typography] built on bundled Noto Sans Thai with
 * Thai-safe line-heights (≥ 1.5x fontSize) and untrimmed font padding so upper vowels,
 * tone marks (ิ ี ึ ื ่ ้ ๊ ๋ ็ ์) and lower vowels (ุ ู) are never clipped.
 */
fun betaThaiTypography(fontFamily: FontFamily): Typography {
    val thaiLineHeightStyle =
        LineHeightStyle(
            alignment = LineHeightStyle.Alignment.Center,
            trim = LineHeightStyle.Trim.None,
        )
    val thaiPlatformStyle = PlatformTextStyle(includeFontPadding = true)

    fun thaiStyle(
        sizeSp: Float,
        lineHeightSp: Float,
        weight: FontWeight = FontWeight.Normal,
        letterSpacingSp: Float = 0f,
    ): TextStyle =
        TextStyle(
            fontFamily = fontFamily,
            fontWeight = weight,
            fontSize = sizeSp.sp,
            lineHeight = lineHeightSp.sp,
            letterSpacing = letterSpacingSp.sp,
            platformStyle = thaiPlatformStyle,
            lineHeightStyle = thaiLineHeightStyle,
        )

    return Typography(
        displayLarge = thaiStyle(36f, 54f, FontWeight.Bold),
        displayMedium = thaiStyle(30f, 46f, FontWeight.Bold),
        displaySmall = thaiStyle(26f, 40f, FontWeight.Bold),
        headlineLarge = thaiStyle(24f, 36f, FontWeight.Bold),
        headlineMedium = thaiStyle(22f, 34f, FontWeight.Bold),
        headlineSmall = thaiStyle(20f, 30f, FontWeight.Bold),
        titleLarge = thaiStyle(19f, 29f, FontWeight.Bold),
        titleMedium = thaiStyle(16f, 24f, FontWeight.SemiBold),
        titleSmall = thaiStyle(14f, 22f, FontWeight.SemiBold),
        bodyLarge = thaiStyle(16f, 26f, FontWeight.Normal),
        bodyMedium = thaiStyle(14f, 22f, FontWeight.Normal),
        bodySmall = thaiStyle(12f, 19f, FontWeight.Normal),
        labelLarge = thaiStyle(15f, 23f, FontWeight.Bold),
        labelMedium = thaiStyle(13f, 20f, FontWeight.SemiBold, 0.2f),
        labelSmall = thaiStyle(11f, 18f, FontWeight.Bold, 0.5f),
    )
}

private fun paletteFromDynamicScheme(dark: Boolean, scheme: ColorScheme): TelemetryPalette =
    if (dark) {
        TelemetryPalette(
            dark = true,
            bg = scheme.background,
            surface = scheme.surfaceContainer,
            surfaceRaised = scheme.surfaceContainerHigh,
            glass = scheme.surfaceContainerHigh.copy(alpha = 0.88f),
            border = scheme.outlineVariant,
            borderSubtle = scheme.outlineVariant.copy(alpha = 0.55f),
            ink = scheme.onSurface,
            muted = scheme.onSurfaceVariant,
            accent = scheme.primary,
            accentSoft = scheme.primaryContainer,
            lime = scheme.tertiary,
            limeSoft = scheme.tertiaryContainer,
            amber = Color(0xFFFFC145),
            amberSoft = Color(0x29FFC145),
            onAccent = scheme.onPrimary,
            onLime = scheme.onTertiary,
        )
    } else {
        TelemetryPalette(
            dark = false,
            bg = scheme.background,
            surface = scheme.surfaceContainerLowest,
            surfaceRaised = scheme.surfaceContainer,
            glass = scheme.surfaceContainerLowest.copy(alpha = 0.92f),
            border = scheme.outlineVariant,
            borderSubtle = scheme.outlineVariant.copy(alpha = 0.6f),
            ink = scheme.onSurface,
            muted = scheme.onSurfaceVariant,
            accent = scheme.primary,
            accentSoft = scheme.primaryContainer,
            lime = scheme.tertiary,
            limeSoft = scheme.tertiaryContainer,
            amber = Color(0xFF9A5700),
            amberSoft = Color(0x229A5700),
            onAccent = scheme.onPrimary,
            onLime = scheme.onTertiary,
        )
    }

private fun fallbackColorScheme(dark: Boolean, palette: TelemetryPalette, semantic: BetaSemanticColors): ColorScheme =
    (if (dark) darkColorScheme() else lightColorScheme()).copy(
        primary = palette.accent,
        onPrimary = palette.onAccent,
        primaryContainer = palette.accentSoft,
        onPrimaryContainer = if (dark) semantic.accentText else palette.accent,
        secondary = semantic.accentText,
        onSecondary = palette.onAccent,
        secondaryContainer = palette.accentSoft,
        onSecondaryContainer = palette.ink,
        tertiary = palette.lime,
        onTertiary = palette.onLime,
        tertiaryContainer = palette.limeSoft,
        onTertiaryContainer = if (dark) palette.lime else palette.ink,
        background = palette.bg,
        onBackground = palette.ink,
        surface = palette.bg,
        onSurface = palette.ink,
        surfaceVariant = palette.surfaceRaised,
        onSurfaceVariant = palette.muted,
        surfaceContainerLowest = palette.surface,
        surfaceContainerLow = palette.surface,
        surfaceContainer = palette.surface,
        surfaceContainerHigh = palette.surfaceRaised,
        surfaceContainerHighest = palette.surfaceRaised,
        outline = palette.border,
        outlineVariant = palette.borderSubtle,
        error = semantic.error,
        onError = semantic.onError,
        errorContainer = semantic.errorContainer,
        onErrorContainer = if (dark) Color(0xFFFFDAD6) else Color(0xFF410002),
    )

/**
 * Convenience accessor for semantic design tokens inside [BetaTheme].
 */
object BetaThemeTokens {
    val semantic: BetaSemanticColors
        @Composable @ReadOnlyComposable get() = LocalBetaSemantic.current

    val reduceMotion: Boolean
        @Composable @ReadOnlyComposable get() = LocalReduceMotion.current
}

/**
 * Central Material 3 theme for Beta Secretary.
 *
 * - Supports Android 12+ Material You Dynamic Color with WCAG AA Dark/Light Telemetry fallback.
 * - Applies Noto Sans Thai with ≥1.5x line-height across every typography role.
 * - Provides [LocalTelemetry], [LocalBetaSemantic], and [LocalReduceMotion] to the entire UI tree.
 */
@Composable
fun BetaTheme(
    darkTheme: Boolean,
    dynamicColor: Boolean = false,
    reduceMotion: Boolean = rememberSystemReduceMotion(),
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val useDynamic = dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val colorScheme: ColorScheme
    val palette: TelemetryPalette
    val semantic: BetaSemanticColors

    if (useDynamic) {
        colorScheme =
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        palette = paletteFromDynamicScheme(darkTheme, colorScheme)
        val baseSemantic = if (darkTheme) BetaDarkSemantic else BetaLightSemantic
        semantic =
            baseSemantic.copy(
                dynamic = true,
                accentText = colorScheme.primary,
                error = colorScheme.error,
                errorContainer = colorScheme.errorContainer,
                onError = colorScheme.onError,
                shimmerBase = colorScheme.surfaceContainerHigh,
                shimmerHighlight = colorScheme.surfaceContainerHighest,
            )
    } else {
        palette = if (darkTheme) BetaDarkFallbackPalette else BetaLightFallbackPalette
        semantic = if (darkTheme) BetaDarkSemantic else BetaLightSemantic
        colorScheme = fallbackColorScheme(darkTheme, palette, semantic)
    }

    val thaiFont = remember {
        FontFamily(
            Font(R.font.thai, FontWeight.Normal),
            Font(R.font.thai, FontWeight.Medium),
            Font(R.font.thai_bold, FontWeight.SemiBold),
            Font(R.font.thai_bold, FontWeight.Bold),
        )
    }
    val typography = remember(thaiFont) { betaThaiTypography(thaiFont) }

    CompositionLocalProvider(
        LocalTelemetry provides palette,
        LocalBetaSemantic provides semantic,
        LocalReduceMotion provides reduceMotion,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = BetaShapes,
            content = content,
        )
    }
}
