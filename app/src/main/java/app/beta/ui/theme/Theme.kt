package app.beta.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.innerShadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.beta.LocalTelemetry

/**
 * Spacing scale tokens provided via [LocalBetaSpacing] (4/8dp spatial grid).
 */
@Immutable
data class BetaSpacingTokens(
    val xxs: Dp = 4.dp,
    val xs: Dp = 8.dp,
    val sm: Dp = 12.dp,
    val md: Dp = 16.dp,
    val lg: Dp = 24.dp,
    val xl: Dp = 32.dp,
    val xxl: Dp = 40.dp,
)

/**
 * Elevation definition pairing physical [dp] with shadow/glow geometry for
 * Compose `dropShadow` (light mode berry-tinted shadow vs. dark mode soft pink glow).
 */
@Immutable
data class BetaElevationToken(
    val dp: Dp,
    val blurRadius: Dp,
    val spread: Dp,
    val offsetY: Dp,
    val lightAlpha: Float,
    val darkGlowAlpha: Float,
)

/**
 * Three-tier elevation scale provided via [LocalBetaElevation].
 * - [level1]: subtle resting lift (inline chips, tiles, secondary panels)
 * - [level2]: standard cards (hero, journal cards, forms)
 * - [level3]: floating chrome (bottom navigation capsule, top app toast)
 */
@Immutable
data class BetaElevationTokens(
    val level1: BetaElevationToken =
        BetaElevationToken(
            dp = 2.dp,
            blurRadius = 8.dp,
            spread = 0.dp,
            offsetY = 2.dp,
            lightAlpha = 0.06f,
            darkGlowAlpha = 0.09f,
        ),
    val level2: BetaElevationToken =
        BetaElevationToken(
            dp = 6.dp,
            blurRadius = 18.dp,
            spread = 0.dp,
            offsetY = 4.dp,
            lightAlpha = 0.085f,
            darkGlowAlpha = 0.14f,
        ),
    val level3: BetaElevationToken =
        BetaElevationToken(
            dp = 14.dp,
            blurRadius = 26.dp,
            spread = 0.5.dp,
            offsetY = 8.dp,
            lightAlpha = 0.125f,
            darkGlowAlpha = 0.22f,
        ),
)

val LocalBetaSpacing = staticCompositionLocalOf { BetaSpacingTokens() }
val LocalBetaElevation = staticCompositionLocalOf { BetaElevationTokens() }

/**
 * Convenience accessors for design tokens inside [BetaTheme].
 */
object BetaThemeTokens {
    val semantic: BetaSemanticColors
        @Composable @ReadOnlyComposable get() = LocalBetaSemantic.current

    val spacing: BetaSpacingTokens
        @Composable @ReadOnlyComposable get() = LocalBetaSpacing.current

    val elevation: BetaElevationTokens
        @Composable @ReadOnlyComposable get() = LocalBetaElevation.current

    val reduceMotion: Boolean
        @Composable @ReadOnlyComposable get() = LocalReduceMotion.current

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    val motionScheme: MotionScheme
        @Composable @ReadOnlyComposable get() = MaterialTheme.motionScheme
}

/**
 * Synchronizes edge-to-edge transparent system bars with the active light/dark theme
 * so the pastel gingham background extends seamlessly behind system bars.
 */
@Composable
fun BetaEdgeToEdgeEffect(darkTheme: Boolean) {
    val context = LocalContext.current
    DisposableEffect(context, darkTheme) {
        val activity = context.findComponentActivity()
        if (activity != null) {
            val transparent = android.graphics.Color.TRANSPARENT
            val barStyle =
                if (darkTheme) {
                    SystemBarStyle.dark(transparent)
                } else {
                    SystemBarStyle.light(transparent, transparent)
                }
            activity.enableEdgeToEdge(
                statusBarStyle = barStyle,
                navigationBarStyle = barStyle,
            )
        }
        onDispose {}
    }
}

private tailrec fun Context.findComponentActivity(): ComponentActivity? =
    when (this) {
        is ComponentActivity -> this
        is Activity -> null
        is ContextWrapper -> baseContext.findComponentActivity()
        else -> null
    }

/**
 * Central Material 3 Expressive theme for Beta Secretary ("Strawberry Milk").
 *
 * - Always applies Strawberry Milk pastel (Light) or Deep Berry-Plum with soft pink glow (Dark).
 * - Dynamic color is permanently disabled to preserve brand identity.
 * - Uses [MaterialExpressiveTheme] with [MotionScheme.expressive].
 * - Pairs bold Mali headings with IBM Plex Sans Thai Looped body text (`>= 1.5x` lineHeight).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BetaTheme(
    darkTheme: Boolean,
    @Suppress("UNUSED_PARAMETER") dynamicColor: Boolean = false,
    reduceMotion: Boolean = rememberSystemReduceMotion(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) BetaDarkColorScheme else BetaLightColorScheme
    val palette = if (darkTheme) BetaDarkFallbackPalette else BetaLightFallbackPalette
    val semantic = if (darkTheme) BetaDarkSemantic else BetaLightSemantic

    BetaEdgeToEdgeEffect(darkTheme = darkTheme)

    CompositionLocalProvider(
        LocalTelemetry provides palette,
        LocalBetaSemantic provides semantic,
        LocalReduceMotion provides reduceMotion,
        LocalBetaSpacing provides BetaSpacingTokens(),
        LocalBetaElevation provides BetaElevationTokens(),
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = MotionScheme.expressive(),
            shapes = BetaShapes,
            typography = BetaTypography,
            content = content,
        )
    }
}

// ===========================================================================
// Reusable Strawberry Milk Surface Modifiers (Gingham + Stitched + Shadows)
// ===========================================================================

/**
 * Creates a cached 48x48 gingham check tile bitmap (`24x24` stripes + intersection)
 * tiled with [ImageShader] (`TileMode.Repeated`) for a soft pastel stationery fabric finish.
 */
private fun buildGinghamBitmap(rgbHex: Int): ImageBitmap {
    val tile = 48
    val half = tile / 2
    val r = (rgbHex ushr 16) and 0xFF
    val g = (rgbHex ushr 8) and 0xFF
    val b = rgbHex and 0xFF
    val pixels = IntArray(tile * tile)
    val full = android.graphics.Color.argb(255, r, g, b)
    val stripe = android.graphics.Color.argb(132, r, g, b)
    for (y in 0 until tile) {
        val inTop = y < half
        val row = y * tile
        for (x in 0 until tile) {
            val inLeft = x < half
            pixels[row + x] =
                when {
                    inTop && inLeft -> full // vertical + horizontal overlap
                    inTop || inLeft -> stripe // single stripe
                    else -> android.graphics.Color.TRANSPARENT
                }
        }
    }
    return android.graphics.Bitmap.createBitmap(
        pixels,
        tile,
        tile,
        android.graphics.Bitmap.Config.ARGB_8888,
    ).asImageBitmap()
}

private val ginghamLightBrush: ShaderBrush by lazy {
    ShaderBrush(
        ImageShader(
            image = buildGinghamBitmap(0xC93A72),
            tileModeX = TileMode.Repeated,
            tileModeY = TileMode.Repeated,
        )
    )
}

private val ginghamDarkBrush: ShaderBrush by lazy {
    ShaderBrush(
        ImageShader(
            image = buildGinghamBitmap(0xFF9EC4),
            tileModeX = TileMode.Repeated,
            tileModeY = TileMode.Repeated,
        )
    )
}

/**
 * Draws a subtle diagonal Strawberry Milk -> Lavender -> Baby Blue gradient
 * overlaid with a ~4% opacity repeating gingham check pattern strictly in the draw phase.
 */
fun Modifier.paperGrainBackground(
    backgroundColor: Color,
    grainAlpha: Float = 0.04f,
): Modifier =
    this.drawBehind {
        val isDark = backgroundColor.luminance() < 0.2f
        val stops = if (isDark) BetaBrandColors.DarkBgStops else BetaBrandColors.LightBgStops
        drawRect(
            brush =
                Brush.linearGradient(
                    colors = stops,
                    start = Offset.Zero,
                    end = Offset(size.width * 0.85f, size.height),
                )
        )
        drawRect(
            brush = if (isDark) ginghamDarkBrush else ginghamLightBrush,
            alpha = grainAlpha,
        )
    }

/**
 * Draws a cute dashed stitched border inset from the card edge (default `6.dp`)
 * using [PathEffect.dashPathEffect] inside `drawWithContent` with zero recomposition.
 */
fun Modifier.stitchedBorder(
    inset: Dp = 6.dp,
    cornerRadius: Dp = BetaRadius.card - 6.dp,
    strokeWidth: Dp = 1.4.dp,
    color: Color? = null,
): Modifier = composed {
    val sem = LocalBetaSemantic.current
    val dashColor = color ?: sem.stitchedBorder
    this.drawWithContent {
        drawContent()
        val insetPx = inset.toPx()
        val w = (size.width - insetPx * 2f).coerceAtLeast(1f)
        val h = (size.height - insetPx * 2f).coerceAtLeast(1f)
        val cr = cornerRadius.toPx().coerceIn(0f, minOf(w, h) * 0.5f)
        val dashOn = 6.dp.toPx()
        val dashOff = 4.5.dp.toPx()
        drawRoundRect(
            color = dashColor,
            topLeft = Offset(insetPx, insetPx),
            size = Size(w, h),
            cornerRadius = CornerRadius(cr, cr),
            style =
                Stroke(
                    width = strokeWidth.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(dashOn, dashOff), 0f),
                ),
        )
    }
}

/**
 * Signature Strawberry Milk card modifier combining:
 * 1. Outer soft berry-tinted `dropShadow` in light mode (or soft pink glow in dark mode)
 * 2. Clipped surface fill (`containerBrush`, optional pastel `containerColor`, or crisp card white/dark berry)
 * 3. Hairline gradient border (`0.75.dp`)
 * 4. Subtle top inner highlight via `innerShadow`
 */
fun Modifier.premiumCard(
    shape: Shape = BetaShapeTokens.card,
    elevationLevel: BetaElevationToken? = null,
    accentBorder: Color? = null,
    containerBrush: Brush? = null,
    containerColor: Color? = null,
): Modifier = composed {
    val t = LocalTelemetry.current
    val sem = LocalBetaSemantic.current
    val level = elevationLevel ?: LocalBetaElevation.current.level2

    val fillBrush =
        containerBrush
            ?: if (containerColor != null) {
                Brush.verticalGradient(
                    listOf(
                        containerColor,
                        containerColor.copy(alpha = 0.94f),
                    )
                )
            } else if (t.dark) {
                Brush.verticalGradient(
                    listOf(
                        t.surfaceRaised.copy(alpha = 0.88f),
                        t.surface,
                    )
                )
            } else {
                Brush.verticalGradient(
                    listOf(
                        t.surface,
                        BetaBrandColors.Milk100.copy(alpha = 0.82f),
                    )
                )
            }

    val borderBrush =
        if (accentBorder != null) {
            Brush.verticalGradient(
                listOf(
                    accentBorder.copy(alpha = if (t.dark) 0.85f else 0.78f),
                    accentBorder.copy(alpha = if (t.dark) 0.45f else 0.36f),
                )
            )
        } else if (t.dark) {
            Brush.verticalGradient(
                listOf(
                    BetaBrandColors.Berry200.copy(alpha = 0.24f),
                    t.border.copy(alpha = 0.55f),
                )
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.94f),
                    t.border.copy(alpha = 0.76f),
                )
            )
        }

    val shadowTint = if (t.dark) sem.peachGlow else sem.shadowTint
    val innerColor = sem.innerHighlight
    val innerAlpha = if (t.dark) 0.12f else 0.82f
    val borderWidth = if (accentBorder != null) 1.dp else 0.75.dp

    this.dropShadow(shape) {
            radius = if (t.dark) (level.blurRadius * 1.15f).toPx() else level.blurRadius.toPx()
            spread = if (t.dark) (level.spread + 0.5.dp).toPx() else level.spread.toPx()
            offset = if (t.dark) Offset.Zero else Offset(0f, level.offsetY.toPx())
            color = shadowTint
            alpha = if (t.dark) level.darkGlowAlpha else level.lightAlpha
        }
        .clip(shape)
        .background(fillBrush, shape)
        .innerShadow(shape) {
            radius = 2.dp.toPx()
            spread = 0f
            offset = Offset(0f, 1.dp.toPx())
            color = innerColor
            alpha = innerAlpha
        }
        .border(borderWidth, borderBrush, shape)
}

/**
 * Colored ambient shadow for primary pill buttons (and active segmented pills).
 * Reads [pressScaleProvider] inside the `dropShadow` lambda so shadow tightens
 * smoothly while pressed with zero recomposition.
 */
fun Modifier.coloredButtonShadow(
    color: Color,
    shape: Shape = BetaShapeTokens.button,
    enabled: Boolean = true,
    pressScaleProvider: () -> Float = { 1f },
): Modifier = composed {
    val t = LocalTelemetry.current
    if (!enabled) return@composed this
    this.dropShadow(shape) {
        val pressProgress = ((1f - pressScaleProvider()) / 0.04f).coerceIn(0f, 1f)
        val factor = 1f - 0.35f * pressProgress
        radius = (if (t.dark) 16.dp else 14.dp).toPx() * factor
        spread = (if (t.dark) 0.5.dp else 0.dp).toPx()
        offset = Offset(0f, (if (t.dark) 2.dp else 5.dp).toPx() * factor)
        this.color = color
        alpha = (if (t.dark) 0.30f else 0.28f) * (1f - 0.25f * pressProgress)
    }
}
