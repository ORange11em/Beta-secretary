package app.beta.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * Corner radius tokens for the "Strawberry Milk" pastel theme:
 * - Cards: 28.dp
 * - Buttons: Pill (999.dp / 50%)
 * - Chips: Pill (50%)
 * - Sheets / floating bars: 28.dp
 */
@Immutable
object BetaRadius {
    val sm: Dp = 12.dp
    val md: Dp = 16.dp
    val lg: Dp = 20.dp
    val xl: Dp = 28.dp
    val card: Dp = 28.dp
    val button: Dp = 999.dp
    val sheet: Dp = 28.dp
    val pill: Dp = 999.dp
}

/**
 * Reusable [RoundedCornerShape] tokens for cards, buttons, chips, and sheets.
 */
@Immutable
object BetaShapeTokens {
    val card: RoundedCornerShape = RoundedCornerShape(BetaRadius.card)
    val button: RoundedCornerShape = RoundedCornerShape(percent = 50)
    val chip: RoundedCornerShape = RoundedCornerShape(percent = 50)
    val toast: RoundedCornerShape = RoundedCornerShape(22.dp)
    val floatingBar: RoundedCornerShape = RoundedCornerShape(BetaRadius.sheet)
    val sheetTop: RoundedCornerShape =
        RoundedCornerShape(topStart = BetaRadius.sheet, topEnd = BetaRadius.sheet)
}

/**
 * Custom pill [Shape] with two cute softly-rounded anime cat ears rising from the top edge,
 * unified via [PathOperation.Union] so fill and border trace one seamless silhouette.
 */
class CatEarPillShape(
    private val earHeight: Dp = 6.dp,
    private val earWidth: Dp = 11.dp,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val earH = with(density) { earHeight.toPx() }.coerceAtMost(size.height * 0.25f)
        val earW = with(density) { earWidth.toPx() }.coerceAtMost(size.width * 0.22f)
        val bodyTop = earH
        val bodyHeight = (size.height - bodyTop).coerceAtLeast(2f)
        val r = bodyHeight / 2f

        val bodyPath =
            Path().apply {
                addRoundRect(
                    RoundRect(
                        left = 0f,
                        top = bodyTop,
                        right = size.width,
                        bottom = size.height,
                        cornerRadius = CornerRadius(r, r),
                    )
                )
            }

        val earsPath =
            Path().apply {
                val baseY = bodyTop + earH * 0.65f
                val leftCenter = size.width * 0.27f
                val rightCenter = size.width * 0.73f
                listOf(leftCenter, rightCenter).forEach { cx ->
                    val halfW = earW * 0.5f
                    moveTo(cx - halfW, baseY)
                    lineTo(cx - halfW * 0.22f, earH * 0.28f)
                    quadraticTo(cx, 0f, cx + halfW * 0.22f, earH * 0.28f)
                    lineTo(cx + halfW, baseY)
                    close()
                }
            }

        val unified = Path().apply { op(bodyPath, earsPath, PathOperation.Union) }
        return Outline.Generic(unified)
    }
}

/**
 * Material 3 shape system for Strawberry Milk:
 * - extraSmall / small (chips, compact tags): Pill
 * - medium (buttons, controls): Pill
 * - large (cards, panels): 28.dp
 * - extraLarge (bottom sheets, floating bars): 28.dp
 */
val BetaShapes: Shapes =
    Shapes(
        extraSmall = BetaShapeTokens.chip,
        small = BetaShapeTokens.chip,
        medium = BetaShapeTokens.button,
        large = BetaShapeTokens.card,
        extraLarge = RoundedCornerShape(BetaRadius.sheet),
    )
