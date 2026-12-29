package app.beta.ui.motion

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import app.beta.telemetry
import app.beta.ui.theme.BetaThemeTokens
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlinx.coroutines.delay

// ===========================================================================
// 1. Central Motion Tokens (Duration, Easing, Spring)
// ===========================================================================

/**
 * Duration scale in milliseconds.
 * Frequent user interactions (press, toggle, menu, tab switch) stay <= 300ms.
 */
@Immutable
object BetaMotionDuration {
    const val reducedFade: Int = 100
    const val short: Int = 150
    const val medium: Int = 250
    const val long: Int = 400
    const val extra: Int = 500
    const val staggerStep: Int = 40
    const val staggerCap: Int = 8
}

/**
 * Material 3 Emphasized easing curves.
 */
@Immutable
object BetaMotionEasing {
    /** Incoming elements decelerate cleanly into place: cubic-bezier(0.2, 0, 0, 1). */
    val EmphasizedEnter: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    /** Outgoing elements accelerate cleanly off screen: cubic-bezier(0.3, 0, 1, 1). */
    val EmphasizedExit: Easing = CubicBezierEasing(0.3f, 0f, 1f, 1f)
}

/**
 * Spring constants tuned for tactile gestures and interactive surfaces (dampingRatio 0.75–0.85).
 */
@Immutable
object BetaMotionSpring {
    const val tactileDamping: Float = 0.78f
    const val smoothDamping: Float = 0.82f
    const val crispDamping: Float = 0.75f
    const val stiffness: Float = Spring.StiffnessMedium
    const val gentleStiffness: Float = Spring.StiffnessMediumLow
}

/**
 * Reduce-Motion-aware AnimationSpec builders.
 */
object BetaMotionSpec {
    fun <T> enterTween(
        reduceMotion: Boolean,
        durationMillis: Int = BetaMotionDuration.medium,
        delayMillis: Int = 0,
    ): FiniteAnimationSpec<T> =
        if (reduceMotion) tween(durationMillis = BetaMotionDuration.reducedFade)
        else
            tween(
                durationMillis = durationMillis,
                delayMillis = delayMillis,
                easing = BetaMotionEasing.EmphasizedEnter,
            )

    fun <T> exitTween(
        reduceMotion: Boolean,
        durationMillis: Int = BetaMotionDuration.short,
    ): FiniteAnimationSpec<T> =
        if (reduceMotion) tween(durationMillis = BetaMotionDuration.reducedFade)
        else tween(durationMillis = durationMillis, easing = BetaMotionEasing.EmphasizedExit)

    fun <T> tactileSpring(
        reduceMotion: Boolean,
        dampingRatio: Float = BetaMotionSpring.tactileDamping,
        stiffness: Float = BetaMotionSpring.stiffness,
    ): FiniteAnimationSpec<T> =
        if (reduceMotion) tween(durationMillis = BetaMotionDuration.reducedFade)
        else spring(dampingRatio = dampingRatio, stiffness = stiffness)

    fun <T> smoothSpring(
        reduceMotion: Boolean,
        dampingRatio: Float = BetaMotionSpring.smoothDamping,
        stiffness: Float = BetaMotionSpring.stiffness,
    ): FiniteAnimationSpec<T> =
        if (reduceMotion) tween(durationMillis = BetaMotionDuration.reducedFade)
        else spring(dampingRatio = dampingRatio, stiffness = stiffness)

    fun contentSizeSpec(reduceMotion: Boolean): FiniteAnimationSpec<IntSize> =
        if (reduceMotion) tween(durationMillis = BetaMotionDuration.reducedFade)
        else
            spring(
                dampingRatio = BetaMotionSpring.smoothDamping,
                stiffness = BetaMotionSpring.stiffness,
            )

    fun offsetSpring(reduceMotion: Boolean): FiniteAnimationSpec<IntOffset> =
        if (reduceMotion) tween(durationMillis = BetaMotionDuration.reducedFade)
        else
            spring(
                dampingRatio = BetaMotionSpring.smoothDamping,
                stiffness = BetaMotionSpring.stiffness,
            )

    fun rawTactileSpring(): SpringSpec<Float> =
        spring(
            dampingRatio = BetaMotionSpring.tactileDamping,
            stiffness = BetaMotionSpring.stiffness,
        )
}

// ===========================================================================
// 2. Navigation & Container Transitions (Reduce Motion Safe)
// ===========================================================================

object BetaTransitions {
    /** Shared Axis X enter transition for peer-level screens (bottom nav tabs). */
    fun sharedAxisXEnter(forward: Boolean, reduceMotion: Boolean): EnterTransition =
        if (reduceMotion) {
            fadeIn(tween(BetaMotionDuration.reducedFade))
        } else {
            val sign = if (forward) 1 else -1
            slideInHorizontally(
                animationSpec =
                    tween(
                        durationMillis = BetaMotionDuration.medium,
                        easing = BetaMotionEasing.EmphasizedEnter,
                    ),
                initialOffsetX = { (it * 0.10f * sign).toInt() },
            ) +
                fadeIn(
                    tween(
                        durationMillis = BetaMotionDuration.medium,
                        easing = BetaMotionEasing.EmphasizedEnter,
                    )
                )
        }

    /** Shared Axis X exit transition for peer-level screens. */
    fun sharedAxisXExit(forward: Boolean, reduceMotion: Boolean): ExitTransition =
        if (reduceMotion) {
            fadeOut(tween(BetaMotionDuration.reducedFade))
        } else {
            val sign = if (forward) -1 else 1
            slideOutHorizontally(
                animationSpec =
                    tween(
                        durationMillis = BetaMotionDuration.short,
                        easing = BetaMotionEasing.EmphasizedExit,
                    ),
                targetOffsetX = { (it * 0.08f * sign).toInt() },
            ) +
                fadeOut(
                    tween(
                        durationMillis = BetaMotionDuration.short,
                        easing = BetaMotionEasing.EmphasizedExit,
                    )
                )
        }

    /** Container-like forward push enter when opening a detail/module screen. */
    fun containerEnter(reduceMotion: Boolean): EnterTransition =
        if (reduceMotion) {
            fadeIn(tween(BetaMotionDuration.reducedFade))
        } else {
            scaleIn(
                initialScale = 0.94f,
                animationSpec =
                    tween(
                        durationMillis = BetaMotionDuration.medium,
                        easing = BetaMotionEasing.EmphasizedEnter,
                    ),
            ) +
                fadeIn(
                    tween(
                        durationMillis = BetaMotionDuration.medium,
                        easing = BetaMotionEasing.EmphasizedEnter,
                    )
                )
        }

    /** Container-like exit when popping back from a detail/module screen. */
    fun containerExit(reduceMotion: Boolean): ExitTransition =
        if (reduceMotion) {
            fadeOut(tween(BetaMotionDuration.reducedFade))
        } else {
            scaleOut(
                targetScale = 0.96f,
                animationSpec =
                    tween(
                        durationMillis = BetaMotionDuration.short,
                        easing = BetaMotionEasing.EmphasizedExit,
                    ),
            ) +
                fadeOut(
                    tween(
                        durationMillis = BetaMotionDuration.short,
                        easing = BetaMotionEasing.EmphasizedExit,
                    )
                )
        }

    /** Expandable accordion/form panel enter. */
    fun panelEnter(reduceMotion: Boolean): EnterTransition =
        if (reduceMotion) {
            fadeIn(tween(BetaMotionDuration.reducedFade))
        } else {
            expandVertically(
                animationSpec =
                    tween(
                        durationMillis = BetaMotionDuration.medium,
                        easing = BetaMotionEasing.EmphasizedEnter,
                    )
            ) +
                fadeIn(
                    tween(
                        durationMillis = BetaMotionDuration.short,
                        easing = BetaMotionEasing.EmphasizedEnter,
                    )
                )
        }

    /** Expandable accordion/form panel exit. */
    fun panelExit(reduceMotion: Boolean): ExitTransition =
        if (reduceMotion) {
            fadeOut(tween(BetaMotionDuration.reducedFade))
        } else {
            shrinkVertically(
                animationSpec =
                    tween(
                        durationMillis = BetaMotionDuration.short,
                        easing = BetaMotionEasing.EmphasizedExit,
                    )
            ) +
                fadeOut(
                    tween(
                        durationMillis = BetaMotionDuration.short,
                        easing = BetaMotionEasing.EmphasizedExit,
                    )
                )
        }
}

// ===========================================================================
// 3. GPU-Only Motion Modifiers (graphicsLayer, 60fps, Reduce Motion Safe)
// ===========================================================================

/**
 * Scales an interactive target smoothly down to [pressedScale] (default 0.96f) using
 * GPU-only [graphicsLayer] and a tactile spring. Respects system Reduce Motion.
 */
fun Modifier.betaPressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.96f,
): Modifier = composed {
    val reduceMotion = BetaThemeTokens.reduceMotion
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by
        animateFloatAsState(
            targetValue = if (pressed && !reduceMotion) pressedScale else 1f,
            animationSpec = BetaMotionSpec.tactileSpring(reduceMotion),
            label = "betaPressScaleMod",
        )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Staggered list item entrance: first [BetaMotionDuration.staggerCap] (8) items
 * fade in and glide up 14dp with a 40ms stagger step. Beyond index 7, items render
 * immediately with zero delay. Under Reduce Motion, performs a quick 100ms fade only.
 */
fun Modifier.betaStaggeredItem(
    index: Int,
    key: Any = Unit,
): Modifier = composed {
    val reduceMotion = BetaThemeTokens.reduceMotion
    val shouldAnimate = index in 0 until BetaMotionDuration.staggerCap
    val progress = remember(key, index) { Animatable(if (shouldAnimate) 0f else 1f) }

    LaunchedEffect(key, index, reduceMotion) {
        if (!shouldAnimate) {
            progress.snapTo(1f)
            return@LaunchedEffect
        }
        if (reduceMotion) {
            progress.animateTo(1f, tween(BetaMotionDuration.reducedFade))
        } else {
            val delayMs = (index * BetaMotionDuration.staggerStep).toLong()
            if (delayMs > 0L) delay(delayMs)
            progress.animateTo(
                targetValue = 1f,
                animationSpec =
                    tween(
                        durationMillis = BetaMotionDuration.medium,
                        easing = BetaMotionEasing.EmphasizedEnter,
                    ),
            )
        }
    }

    val slidePx = with(LocalDensity.current) { 14.dp.toPx() }
    this.graphicsLayer {
        val v = progress.value
        alpha = v
        translationY = if (reduceMotion) 0f else (1f - v) * slidePx
    }
}

/**
 * Shakes the element horizontally 3 times (decaying amplitude) whenever [trigger]
 * changes to a non-null, non-empty, non-zero value. Respects Reduce Motion.
 */
fun Modifier.betaErrorShake(
    trigger: Any?,
    hapticOnShake: Boolean = true,
): Modifier = composed {
    val reduceMotion = BetaThemeTokens.reduceMotion
    val haptic = LocalHapticFeedback.current
    val shake = remember { Animatable(0f) }

    LaunchedEffect(trigger, reduceMotion) {
        val active =
            when (trigger) {
                null -> false
                is Boolean -> trigger
                is Int -> trigger != 0
                is String -> trigger.isNotBlank()
                else -> true
            }
        if (active && !reduceMotion) {
            if (hapticOnShake) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            shake.snapTo(0f)
            shake.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 280, easing = LinearEasing),
            )
            shake.snapTo(0f)
        }
    }

    val maxShiftPx = with(LocalDensity.current) { 8.dp.toPx() }
    this.graphicsLayer {
        val v = shake.value
        translationX =
            if (v == 0f || v == 1f) 0f
            else sin(v * PI * 6.0).toFloat() * (1f - v) * maxShiftPx
    }
}

/**
 * Smoothly animates container size changes using centralized spring tokens
 * (shortened under Reduce Motion).
 */
fun Modifier.betaSmoothContentSize(): Modifier = composed {
    val reduceMotion = BetaThemeTokens.reduceMotion
    this.animateContentSize(animationSpec = BetaMotionSpec.contentSizeSpec(reduceMotion))
}

// ===========================================================================
// 4. Purpose-Built Motion Primitives for Phase 3 Screens
// ===========================================================================

/**
 * Animated checkmark that draws its stroke path cleanly from left to right.
 */
@Composable
fun BetaAnimatedCheckmark(
    checked: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    color: Color = telemetry.lime,
    strokeWidth: Dp = 2.4.dp,
) {
    val reduceMotion = BetaThemeTokens.reduceMotion
    val progress by
        animateFloatAsState(
            targetValue = if (checked) 1f else 0f,
            animationSpec =
                BetaMotionSpec.enterTween(
                    reduceMotion = reduceMotion,
                    durationMillis = BetaMotionDuration.medium,
                ),
            label = "betaCheckDraw",
        )

    Canvas(modifier = modifier.size(size)) {
        if (progress <= 0.01f) return@Canvas
        val w = this.size.width
        val h = this.size.height
        val full = Path().apply {
            moveTo(w * 0.18f, h * 0.52f)
            lineTo(w * 0.42f, h * 0.76f)
            lineTo(w * 0.84f, h * 0.26f)
        }
        val drawn = Path()
        val measure = PathMeasure()
        measure.setPath(full, false)
        measure.getSegment(0f, measure.length * progress, drawn, true)
        drawPath(
            path = drawn,
            color = color,
            style =
                Stroke(
                    width = strokeWidth.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
        )
    }
}

/**
 * Text with an animated left-to-right strikethrough line when [struck] becomes true.
 */
@Composable
fun BetaStrikethroughText(
    text: String,
    struck: Boolean,
    modifier: Modifier = Modifier,
    color: Color = telemetry.ink,
    struckColor: Color = telemetry.muted,
    style: TextStyle = LocalTextStyle.current,
    maxLines: Int = 2,
) {
    val reduceMotion = BetaThemeTokens.reduceMotion
    val strikeProgress by
        animateFloatAsState(
            targetValue = if (struck) 1f else 0f,
            animationSpec =
                BetaMotionSpec.enterTween(
                    reduceMotion = reduceMotion,
                    durationMillis = BetaMotionDuration.medium,
                ),
            label = "betaStrike",
        )
    val textAlpha by
        animateFloatAsState(
            targetValue = if (struck) 0.62f else 1f,
            animationSpec =
                BetaMotionSpec.enterTween(
                    reduceMotion = reduceMotion,
                    durationMillis = BetaMotionDuration.short,
                ),
            label = "betaStrikeAlpha",
        )

    Text(
        text = text,
        color = if (struck) struckColor else color,
        style = style,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier =
            modifier
                .graphicsLayer { alpha = textAlpha }
                .drawWithContent {
                    drawContent()
                    if (strikeProgress > 0.01f) {
                        val y = size.height * 0.52f
                        drawLine(
                            color = struckColor,
                            start = Offset(0f, y),
                            end = Offset(size.width * strikeProgress, y),
                            strokeWidth = 1.6.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                },
    )
}

private data class ConfettiParticle(
    val angleRad: Float,
    val speed: Float,
    val radiusDp: Float,
    val colorIndex: Int,
)

/**
 * Lightweight 60fps Canvas mini confetti burst triggered when [trigger] increments > 0.
 * Intended for meaningful completion moments (e.g., final task/set/habit of the day).
 * Automatically skipped when Reduce Motion is enabled.
 */
@Composable
fun BetaMiniConfettiBurst(
    trigger: Int,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = BetaThemeTokens.reduceMotion
    val t = telemetry
    val progress = remember { Animatable(1f) }
    val particles = remember {
        List(16) { i ->
            val angle = (i * (360f / 16f) + (i % 3) * 7f) * (PI.toFloat() / 180f)
            ConfettiParticle(
                angleRad = angle,
                speed = 0.65f + (i % 4) * 0.14f,
                radiusDp = if (i % 2 == 0) 3.5f else 2.5f,
                colorIndex = i % 4,
            )
        }
    }

    LaunchedEffect(trigger, reduceMotion) {
        if (trigger > 0 && !reduceMotion) {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec =
                    tween(
                        durationMillis = BetaMotionDuration.extra + 150,
                        easing = BetaMotionEasing.EmphasizedEnter,
                    ),
            )
        }
    }

    if (progress.value < 0.99f && !reduceMotion) {
        val palette = listOf(t.accent, t.lime, t.amber, t.ink)
        Canvas(modifier = modifier) {
            val p = progress.value
            val cx = size.width / 2f
            val cy = size.height / 2f
            val maxR = minOf(size.width, size.height) * 0.48f
            val alpha = (1f - p).coerceIn(0f, 1f)
            val gravity = 28.dp.toPx() * p * p

            particles.forEach { dot ->
                val dist = maxR * dot.speed * p
                val x = cx + cos(dot.angleRad) * dist
                val y = cy + sin(dot.angleRad) * dist + gravity
                drawCircle(
                    color = palette[dot.colorIndex].copy(alpha = alpha),
                    radius = dot.radiusDp.dp.toPx() * (1f - p * 0.35f),
                    center = Offset(x, y),
                )
            }
        }
    }
}

/**
 * 3-dot wave typing indicator for AI responses. Renders static dots under Reduce Motion.
 */
@Composable
fun BetaTypingDots(
    modifier: Modifier = Modifier,
    color: Color = telemetry.accent,
    dotSize: Dp = 7.dp,
) {
    val reduceMotion = BetaThemeTokens.reduceMotion
    val phaseState: State<Float> =
        if (reduceMotion) {
            remember { mutableFloatStateOf(0f) }
        } else {
            val transition = rememberInfiniteTransition(label = "betaTyping")
            transition.animateFloat(
                initialValue = 0f,
                targetValue = (2.0 * PI).toFloat(),
                animationSpec =
                    infiniteRepeatable(
                        animation = tween(durationMillis = 900, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart,
                    ),
                label = "typingPhase",
            )
        }

    val ampPx = with(LocalDensity.current) { 4.dp.toPx() }
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(3) { i ->
            Box(
                Modifier.size(dotSize)
                    .graphicsLayer {
                        if (reduceMotion) {
                            translationY = 0f
                            alpha = 0.75f
                        } else {
                            val s = sin(phaseState.value - i * 0.9f)
                            translationY = s * ampPx
                            alpha = 0.45f + 0.55f * ((s + 1f) / 2f)
                        }
                    }
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

/**
 * Breathing & thinking aura for the AI assistant avatar/orb.
 * - Idle: gently breathes (scale 1.0 ↔ 1.05).
 * - Thinking: smooth rotating sweep glow ring around the avatar.
 * - Reduce Motion: static calm ring with zero continuous motion.
 */
@Composable
fun BetaBreathingAura(
    thinking: Boolean,
    modifier: Modifier = Modifier,
    accentColor: Color = telemetry.accent,
    content: @Composable BoxScope.() -> Unit,
) {
    val reduceMotion = BetaThemeTokens.reduceMotion
    val t = telemetry

    val breathScaleState: State<Float>
    val ringRotationState: State<Float>
    if (reduceMotion) {
        breathScaleState = remember { mutableFloatStateOf(1f) }
        ringRotationState = remember { mutableFloatStateOf(0f) }
    } else {
        val transition = rememberInfiniteTransition(label = "betaAura")
        breathScaleState =
            transition.animateFloat(
                initialValue = 1f,
                targetValue = if (thinking) 1.03f else 1.05f,
                animationSpec =
                    infiniteRepeatable(
                        animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse,
                    ),
                label = "breathScale",
            )
        ringRotationState =
            transition.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec =
                    infiniteRepeatable(
                        animation = tween(durationMillis = 1400, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart,
                    ),
                label = "thinkRotate",
            )
    }

    val sweepBrush =
        remember(accentColor, t.lime) {
            Brush.sweepGradient(
                listOf(
                    Color.Transparent,
                    accentColor.copy(alpha = 0.25f),
                    accentColor,
                    t.lime,
                    Color.Transparent,
                )
            )
        }

    Box(
        modifier =
            modifier.graphicsLayer {
                val s = breathScaleState.value
                scaleX = s
                scaleY = s
            },
        contentAlignment = Alignment.Center,
    ) {
        if (thinking) {
            Canvas(Modifier.matchParentSize()) {
                val stroke = 2.5.dp.toPx()
                rotate(ringRotationState.value) {
                    drawCircle(
                        brush = sweepBrush,
                        radius = size.minDimension / 2f - stroke,
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                }
            }
        } else {
            Box(
                Modifier.matchParentSize()
                    .clip(CircleShape)
                    .border(1.dp, accentColor.copy(alpha = 0.35f), CircleShape)
            )
        }
        content()
    }
}

/**
 * Progressive word-by-word reveal for AI replies with a subtle blinking cursor
 * while streaming. Shows complete text immediately under Reduce Motion.
 */
@Composable
fun BetaStreamingText(
    text: String,
    streamKey: Any,
    modifier: Modifier = Modifier,
    color: Color = telemetry.ink,
    style: TextStyle = LocalTextStyle.current,
    wordDelayMs: Long = 24L,
) {
    val reduceMotion = BetaThemeTokens.reduceMotion
    val tokens = remember(text) {
        if (text.isBlank()) emptyList()
        else Regex("\\S+\\s*").findAll(text).map { it.value }.toList()
    }
    var visibleCount by remember(streamKey, text, reduceMotion) {
        mutableIntStateOf(if (reduceMotion || tokens.size <= 1) tokens.size else 0)
    }

    LaunchedEffect(streamKey, text, reduceMotion) {
        if (reduceMotion || tokens.size <= 1) {
            visibleCount = tokens.size
            return@LaunchedEffect
        }
        visibleCount = 0
        val step = if (tokens.size > 45) 3 else if (tokens.size > 24) 2 else 1
        var i = 0
        while (i < tokens.size) {
            i = (i + step).coerceAtMost(tokens.size)
            visibleCount = i
            delay(wordDelayMs)
        }
    }

    val streaming = visibleCount < tokens.size && !reduceMotion
    val displayText =
        remember(tokens, visibleCount, streaming) {
            val base =
                if (visibleCount >= tokens.size) text
                else tokens.take(visibleCount).joinToString("")
            if (streaming) "$base▍" else base
        }

    Text(
        text = displayText,
        color = color,
        style = style,
        modifier = modifier,
    )
}

/**
 * Compact circular countdown ring (e.g., for upcoming appointments or timers).
 */
@Composable
fun BetaCountdownRing(
    fraction: Float,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    strokeWidth: Dp = 4.dp,
    color: Color = telemetry.accent,
    trackColor: Color = telemetry.surfaceRaised,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val reduceMotion = BetaThemeTokens.reduceMotion
    val animatedFraction by
        animateFloatAsState(
            targetValue = fraction.coerceIn(0f, 1f),
            animationSpec =
                BetaMotionSpec.enterTween(
                    reduceMotion = reduceMotion,
                    durationMillis = BetaMotionDuration.medium,
                ),
            label = "countdownRing",
        )

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val sw = strokeWidth.toPx()
            val inset = sw / 2f
            val arcSize = Size(this.size.width - sw, this.size.height - sw)
            val topLeft = Offset(inset, inset)
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = sw, cap = StrokeCap.Round),
            )
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = 360f * animatedFraction,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = sw, cap = StrokeCap.Round),
            )
        }
        content()
    }
}

// ===========================================================================
// 5. Circular Reveal Theme Switcher Controller & Host
// ===========================================================================

/**
 * Coordinates a circular reveal transition expanding from the user's tap point
 * when switching between Dark and Light modes.
 */
@Stable
class BetaThemeRevealState {
    var origin: Offset? by mutableStateOf(null)
        internal set
    var previousBackground: Color? by mutableStateOf(null)
        internal set
    var revealToken: Int by mutableIntStateOf(0)
        internal set

    fun triggerReveal(tapOriginInRoot: Offset?, fromBackground: Color) {
        origin = tapOriginInRoot
        previousBackground = fromBackground
        revealToken += 1
    }
}

val LocalThemeReveal = compositionLocalOf<BetaThemeRevealState?> { null }

@Composable
fun rememberBetaThemeRevealState(): BetaThemeRevealState = remember { BetaThemeRevealState() }

/**
 * Wraps the app root to perform a GPU-accelerated circular clip reveal (400ms)
 * from [BetaThemeRevealState.origin] whenever dark/light theme toggles.
 * Under Reduce Motion, smoothly fades in 100ms instead.
 */
@Composable
fun BetaThemeRevealHost(
    state: BetaThemeRevealState,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val reduceMotion = BetaThemeTokens.reduceMotion
    val progress = remember { Animatable(1f) }
    var lastToken by remember { mutableIntStateOf(state.revealToken) }

    LaunchedEffect(state.revealToken, reduceMotion) {
        if (state.revealToken != lastToken) {
            lastToken = state.revealToken
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec =
                    if (reduceMotion) tween(BetaMotionDuration.reducedFade)
                    else
                        tween(
                            durationMillis = BetaMotionDuration.long,
                            easing = BetaMotionEasing.EmphasizedEnter,
                        ),
            )
        }
    }

    val active by remember { derivedStateOf { progress.value < 0.999f } }
    val underlay = state.previousBackground

    CompositionLocalProvider(LocalThemeReveal provides state) {
        Box(
            modifier =
                modifier
                    .fillMaxSize()
                    .then(
                        if (active && underlay != null) Modifier.background(underlay)
                        else Modifier
                    )
        ) {
            Box(
                modifier =
                    Modifier.fillMaxSize().drawWithContent {
                        if (!active) {
                            drawContent()
                        } else if (reduceMotion) {
                            drawContent()
                        } else {
                            val center = state.origin ?: Offset(size.width / 2f, size.height / 2f)
                            val maxRadius =
                                maxOf(
                                    hypot(center.x, center.y),
                                    hypot(size.width - center.x, center.y),
                                    hypot(center.x, size.height - center.y),
                                    hypot(size.width - center.x, size.height - center.y),
                                )
                            val currentRadius = (maxRadius * progress.value).coerceAtLeast(1f)
                            val circlePath =
                                Path().apply {
                                    addOval(
                                        Rect(
                                            left = center.x - currentRadius,
                                            top = center.y - currentRadius,
                                            right = center.x + currentRadius,
                                            bottom = center.y + currentRadius,
                                        )
                                    )
                                }
                            clipPath(circlePath) { this@drawWithContent.drawContent() }
                        }
                    }
                        .graphicsLayer {
                            alpha = if (active && reduceMotion) progress.value else 1f
                        }
            ) {
                content()
            }
        }
    }
}
