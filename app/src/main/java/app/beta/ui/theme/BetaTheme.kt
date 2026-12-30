package app.beta.ui.theme

import android.content.Context
import android.provider.Settings
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Spacing scale strictly following the 4/8dp spatial grid.
 * Kept for compatibility alongside [LocalBetaSpacing] / [BetaThemeTokens.spacing].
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
 * Accessible minimum touch target sizes (WCAG / Material 3 >= 48dp).
 */
@Immutable
object BetaTouchTarget {
    val min: Dp = 48.dp
    val buttonHeight: Dp = 52.dp
    val iconButton: Dp = 48.dp
    val chipHeight: Dp = 48.dp
}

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
 * UI theme preferences helper.
 * Dynamic color is permanently disabled to keep Beta Secretary's warm brand palette intact.
 */
object BetaUiThemePrefs {
    fun isDynamicColorSupported(): Boolean = false

    @Suppress("UNUSED_PARAMETER")
    fun isDynamicColorEnabled(context: Context): Boolean = false

    @Suppress("UNUSED_PARAMETER")
    fun setDynamicColorEnabled(context: Context, enabled: Boolean) = Unit
}

internal fun betaCardDefaultPadding(): PaddingValues = PaddingValues(BetaSpacing.md)
