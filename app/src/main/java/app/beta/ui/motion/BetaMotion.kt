package app.beta.ui.motion

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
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
import androidx.compose.animation.core.StartOffset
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
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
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
    const val staggerStep: Int = 50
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
 * Reduce-Motion-aware AnimationSpec builders pulling directly from [MaterialTheme.motionScheme]
 * inside Composable scopes.
 */
object BetaMotionSpec {
    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    @Composable
    fun <T> fastSpatial(reduceMotion: Boolean = BetaThemeTokens.reduceMotion): FiniteAnimationSpec<T> =
        if (reduceMotion) tween(durationMillis = BetaMotionDuration.reducedFade)
        else MaterialTheme.motionScheme.fastSpatialSpec()

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    @Composable
    fun <T> defaultSpatial(reduceMotion: Boolean = BetaThemeTokens.reduceMotion): FiniteAnimationSpec<T> =
        if (reduceMotion) tween(durationMillis = BetaMotionDuration.reducedFade)
        else MaterialTheme.motionScheme.defaultSpatialSpec()

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    @Composable
    fun <T> slowSpatial(reduceMotion: Boolean = BetaThemeTokens.reduceMotion): FiniteAnimationSpec<T> =
        if (reduceMotion) tween(durationMillis = BetaMotionDuration.reducedFade)
        else MaterialTheme.motionScheme.slowSpatialSpec()

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    @Composable
    fun <T> fastEffects(reduceMotion: Boolean = BetaThemeTokens.reduceMotion): FiniteAnimationSpec<T> =
        if (reduceMotion) tween(durationMillis = BetaMotionDuration.reducedFade)
        else MaterialTheme.motionScheme.fastEffectsSpec()

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    @Composable
    fun <T> defaultEffects(reduceMotion: Boolean = BetaThemeTokens.reduceMotion): FiniteAnimationSpec<T> =
        if (reduceMotion) tween(durationMillis = BetaMotionDuration.reducedFade)
        else MaterialTheme.motionScheme.defaultEffectsSpec()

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
// 2. Navigation & Container Transitions (Reduce Motion & Predictive Back Safe)
// ===========================================================================

object BetaTransitions {
    /** Subtle fade + slide X enter transition for peer-level tabs (bottom nav). */
    fun sharedAxisXEnter(
        forward: Boolean,
        reduceMotion: Boolean,
        spatialSpec: FiniteAnimationSpec<IntOffset> =
            tween(
                durationMillis = BetaMotionDuration.medium,
                easing = BetaMotionEasing.EmphasizedEnter,
            ),
        effectsSpec: FiniteAnimationSpec<Float> =
            tween(
                durationMillis = BetaMotionDuration.medium,
                easing = BetaMotionEasing.EmphasizedEnter,
            ),
    ): EnterTransition =
        if (reduceMotion) {
            fadeIn(tween(BetaMotionDuration.reducedFade))
        } else {
            val sign = if (forward) 1 else -1
            slideInHorizontally(
                animationSpec = spatialSpec,
                initialOffsetX = { (it * 0.08f * sign).toInt() },
            ) + fadeIn(animationSpec = effectsSpec)
        }

    /** Subtle fade + slide X exit transition for peer-level tabs. */
    fun sharedAxisXExit(
        forward: Boolean,
        reduceMotion: Boolean,
        spatialSpec: FiniteAnimationSpec<IntOffset> =
            tween(
                durationMillis = BetaMotionDuration.short,
                easing = BetaMotionEasing.EmphasizedExit,
            ),
        effectsSpec: FiniteAnimationSpec<Float> =
            tween(
                durationMillis = BetaMotionDuration.short,
                easing = BetaMotionEasing.EmphasizedExit,
            ),
    ): ExitTransition =
        if (reduceMotion) {
            fadeOut(tween(BetaMotionDuration.reducedFade))
        } else {
            val sign = if (forward) -1 else 1
            slideOutHorizontally(
                animationSpec = spatialSpec,
                targetOffsetX = { (it * 0.06f * sign).toInt() },
            ) + fadeOut(animationSpec = effectsSpec)
        }

    /** Forward push enter when opening a detail/module screen (fade + gentle slide left). */
    fun containerEnter(
        reduceMotion: Boolean,
        spatialSpec: FiniteAnimationSpec<IntOffset> =
            tween(
                durationMillis = BetaMotionDuration.medium,
                easing = BetaMotionEasing.EmphasizedEnter,
            ),
        effectsSpec: FiniteAnimationSpec<Float> =
            tween(
                durationMillis = BetaMotionDuration.medium,
                easing = BetaMotionEasing.EmphasizedEnter,
            ),
    ): EnterTransition =
        if (reduceMotion) {
            fadeIn(tween(BetaMotionDuration.reducedFade))
        } else {
            slideInHorizontally(
                animationSpec = spatialSpec,
                initialOffsetX = { (it * 0.10f).toInt() },
            ) + fadeIn(animationSpec = effectsSpec)
        }

    /** Forward push exit for underlying screen (subtle parallax shift left + fade). */
    fun containerExit(
        reduceMotion: Boolean,
        spatialSpec: FiniteAnimationSpec<IntOffset> =
            tween(
                durationMillis = BetaMotionDuration.short,
                easing = BetaMotionEasing.EmphasizedExit,
            ),
        effectsSpec: FiniteAnimationSpec<Float> =
            tween(
                durationMillis = BetaMotionDuration.short,
                easing = BetaMotionEasing.EmphasizedExit,
            ),
    ): ExitTransition =
        if (reduceMotion) {
            fadeOut(tween(BetaMotionDuration.reducedFade))
        } else {
            slideOutHorizontally(
                animationSpec = spatialSpec,
                targetOffsetX = { -(it * 0.05f).toInt() },
            ) + fadeOut(animationSpec = effectsSpec)
        }

    /** Predictive-back friendly pop enter (returns softly from the left). */
    fun popContainerEnter(
        reduceMotion: Boolean,
        spatialSpec: FiniteAnimationSpec<IntOffset> =
            tween(
                durationMillis = BetaMotionDuration.medium,
                easing = BetaMotionEasing.EmphasizedEnter,
            ),
        effectsSpec: FiniteAnimationSpec<Float> =
            tween(
                durationMillis = BetaMotionDuration.medium,
                easing = BetaMotionEasing.EmphasizedEnter,
            ),
    ): EnterTransition =
        if (reduceMotion) {
            fadeIn(tween(BetaMotionDuration.reducedFade))
        } else {
            slideInHorizontally(
                animationSpec = spatialSpec,
                initialOffsetX = { -(it * 0.06f).toInt() },
            ) + fadeIn(animationSpec = effectsSpec)
        }

    /** Predictive-back friendly pop exit (slides softly off to the right). */
    fun popContainerExit(
        reduceMotion: Boolean,
        spatialSpec: FiniteAnimationSpec<IntOffset> =
            tween(
                durationMillis = BetaMotionDuration.short,
                easing = BetaMotionEasing.EmphasizedExit,
            ),
        effectsSpec: FiniteAnimationSpec<Float> =
            tween(
                durationMillis = BetaMotionDuration.short,
                easing = BetaMotionEasing.EmphasizedExit,
            ),
    ): ExitTransition =
        if (reduceMotion) {
            fadeOut(tween(BetaMotionDuration.reducedFade))
        } else {
            slideOutHorizontally(
                animationSpec = spatialSpec,
                targetOffsetX = { (it * 0.10f).toInt() },
            ) + fadeOut(animationSpec = effectsSpec)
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
 * Scales an interactive target smoothly to [pressedScale] (default `0.96f`) using
 * `MaterialTheme.motionScheme.fastSpatialSpec()` inside GPU-only [graphicsLayer],
 * accompanied by a gentle haptic tick on press down. Respects system Reduce Motion.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
fun Modifier.pressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.96f,
    enabled: Boolean = true,
    hapticOnPress: Boolean = true,
): Modifier = composed {
    val reduceMotion = BetaThemeTokens.reduceMotion
    val haptic = LocalHapticFeedback.current
    val pressed by interactionSource.collectIsPressedAsState()
    LaunchedEffect(pressed, enabled, hapticOnPress) {
        if (pressed && enabled && hapticOnPress) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }
    val scaleState =
        animateFloatAsState(
            targetValue = if (pressed && enabled && !reduceMotion) pressedScale else 1f,
            animationSpec = BetaMotionSpec.fastSpatial(reduceMotion),
            label = "betaPressScaleMod",
        )
    this.graphicsLayer {
        val s = scaleState.value
        scaleX = s
        scaleY = s
    }
}

/**
 * Standalone [pressScale] overload for surfaces without an external [MutableInteractionSource].
 * Observes pointer press/release non-consumingly in [PointerEventPass.Initial] so clicks and
 * scrolls inside continue working uninterrupted.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
fun Modifier.pressScale(
    pressedScale: Float = 0.96f,
    enabled: Boolean = true,
    hapticOnPress: Boolean = true,
): Modifier = composed {
    val reduceMotion = BetaThemeTokens.reduceMotion
    val haptic = LocalHapticFeedback.current
    var pressed by remember { mutableStateOf(false) }

    LaunchedEffect(pressed, enabled, hapticOnPress) {
        if (pressed && enabled && hapticOnPress) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }
    val scaleState =
        animateFloatAsState(
            targetValue = if (pressed && enabled && !reduceMotion) pressedScale else 1f,
            animationSpec = BetaMotionSpec.fastSpatial(reduceMotion),
            label = "betaPressScaleStandalone",
        )
    this.then(
        if (!enabled) Modifier
        else
            Modifier.pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val anyDown = event.changes.any { it.pressed }
                        if (anyDown != pressed) {
                            pressed = anyDown
                        }
                    }
                }
            }
    ).graphicsLayer {
        val s = scaleState.value
        scaleX = s
        scaleY = s
    }
}

/**
 * Legacy name delegating to [pressScale] (haptics handled at button click sites when disabled).
 */
fun Modifier.betaPressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.96f,
): Modifier = pressScale(interactionSource = interactionSource, pressedScale = pressedScale, hapticOnPress = true)

/**
 * Staggered card entrance: first [BetaMotionDuration.staggerCap] (8) items
 * fade in and glide up `12.dp` with a `50ms` stagger step using `MaterialTheme.motionScheme`.
 * Beyond index 7, items render immediately with zero delay.
 * Under Reduce Motion, performs a quick `100ms` fade only.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
fun Modifier.betaStaggeredItem(
    index: Int,
    key: Any = Unit,
): Modifier = composed {
    val reduceMotion = BetaThemeTokens.reduceMotion
    val shouldAnimate = index in 0 until BetaMotionDuration.staggerCap
    val progress = remember(key, index) { Animatable(if (shouldAnimate) 0f else 1f) }
    val enterSpec = BetaMotionSpec.defaultSpatial<Float>(reduceMotion)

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
            progress.animateTo(targetValue = 1f, animationSpec = enterSpec)
        }
    }

    val slidePx = with(LocalDensity.current) { 12.dp.toPx() }
    this.graphicsLayer {
        val v = progress.value
        alpha = v.coerceIn(0f, 1f)
        translationY = if (reduceMotion) 0f else (1f - v) * slidePx
    }
}

/** Readable alias for [betaStaggeredItem]. */
fun Modifier.staggerCard(index: Int, key: Any = Unit): Modifier = betaStaggeredItem(index, key)

/**
 * Reusable [LazyItemScope.animateItem] configured with [MaterialTheme.motionScheme] specs
 * and safe Reduce Motion collapse.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LazyItemScope.betaAnimateItem(): Modifier {
    val reduceMotion = BetaThemeTokens.reduceMotion
    val fadeInSpec = BetaMotionSpec.defaultEffects<Float>(reduceMotion)
    val placementSpec = BetaMotionSpec.defaultSpatial<IntOffset>(reduceMotion)
    val fadeOutSpec = BetaMotionSpec.fastEffects<Float>(reduceMotion)
    return Modifier.animateItem(
        fadeInSpec = fadeInSpec,
        placementSpec = placementSpec,
        fadeOutSpec = fadeOutSpec,
    )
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
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
fun Modifier.betaSmoothContentSize(): Modifier = composed {
    val reduceMotion = BetaThemeTokens.reduceMotion
    val sizeSpec = BetaMotionSpec.defaultSpatial<IntSize>(reduceMotion)
    this.animateContentSize(animationSpec = sizeSpec)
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
    val progressState =
        animateFloatAsState(
            targetValue = if (checked) 1f else 0f,
            animationSpec =
                BetaMotionSpec.enterTween(
                    reduceMotion = reduceMotion,
                    durationMillis = BetaMotionDuration.medium,
                ),
            label = "betaCheckDraw",
        )
    val fullPath = remember { Path() }
    val drawnPath = remember { Path() }
    val pathMeasure = remember { PathMeasure() }

    Canvas(modifier = modifier.size(size)) {
        val progress = progressState.value
        if (progress <= 0.01f) return@Canvas
        val w = this.size.width
        val h = this.size.height
        fullPath.reset()
        fullPath.moveTo(w * 0.18f, h * 0.52f)
        fullPath.lineTo(w * 0.42f, h * 0.76f)
        fullPath.lineTo(w * 0.84f, h * 0.26f)
        drawnPath.reset()
        pathMeasure.setPath(fullPath, false)
        pathMeasure.getSegment(0f, pathMeasure.length * progress, drawnPath, true)
        drawPath(
            path = drawnPath,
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
    val strikeProgressState =
        animateFloatAsState(
            targetValue = if (struck) 1f else 0f,
            animationSpec =
                BetaMotionSpec.enterTween(
                    reduceMotion = reduceMotion,
                    durationMillis = BetaMotionDuration.medium,
                ),
            label = "betaStrike",
        )
    val textAlphaState =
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
                .graphicsLayer { alpha = textAlphaState.value }
                .drawWithContent {
                    drawContent()
                    val strikeProgress = strikeProgressState.value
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
        val sem = BetaThemeTokens.semantic
        val palette = listOf(t.accent, sem.babyBlueAccent, sem.lavenderAccent, Color(0xFFFFB8D5))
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
 * 3-dot wave typing indicator using [rememberInfiniteTransition] with distinct [StartOffset]s.
 * Renders static dots under Reduce Motion.
 */
@Composable
fun BetaTypingDots(
    modifier: Modifier = Modifier,
    color: Color = telemetry.accent,
    dotSize: Dp = 7.dp,
) {
    val reduceMotion = BetaThemeTokens.reduceMotion
    val infinite = if (reduceMotion) null else rememberInfiniteTransition(label = "betaTyping")
    val dotWaves =
        List(3) { i ->
            infinite?.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec =
                    infiniteRepeatable(
                        animation = tween(durationMillis = 360, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse,
                        initialStartOffset = StartOffset(offsetMillis = i * 140),
                    ),
                label = "typingDot$i",
            ) ?: remember { mutableFloatStateOf(0.5f) }
        }

    val ampPx = with(LocalDensity.current) { 5.dp.toPx() }
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        dotWaves.forEach { waveState ->
            Box(
                Modifier.size(dotSize)
                    .graphicsLayer {
                        if (reduceMotion) {
                            translationY = 0f
                            alpha = 0.75f
                        } else {
                            val v = waveState.value
                            translationY = -v * ampPx
                            alpha = 0.42f + 0.58f * v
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
    val animatedFractionState =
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
                sweepAngle = 360f * animatedFractionState.value,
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

// ---------------------------------------------------------------------------
// Shared Element Transition Scopes (Today Hero Mascot <-> Chat Avatar)
// ---------------------------------------------------------------------------

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

val LocalNavAnimatedVisibilityScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

@OptIn(ExperimentalSharedTransitionApi::class)
fun Modifier.betaSharedMascot(key: String = "beta-mascot-shared"): Modifier = composed {
    val sharedScope = LocalSharedTransitionScope.current
    val visScope = LocalNavAnimatedVisibilityScope.current
    val reduceMotion = BetaThemeTokens.reduceMotion
    if (sharedScope != null && visScope != null && !reduceMotion) {
        with(sharedScope) {
            this@composed.sharedBounds(
                sharedContentState = rememberSharedContentState(key = key),
                animatedVisibilityScope = visScope,
                boundsTransform = { _, _ ->
                    spring(dampingRatio = 0.82f, stiffness = 360f)
                },
            )
        }
    } else {
        this
    }
}

/**
 * Spring bounce-in (scale 0.9 -> 1 + fade) for newly arriving chat bubbles,
 * reading animated progress exclusively inside [graphicsLayer].
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
fun Modifier.chatBubbleSpringEntrance(key: Any): Modifier = composed {
    val reduceMotion = BetaThemeTokens.reduceMotion
    val progress = remember(key) { Animatable(if (reduceMotion) 1f else 0f) }
    val enterSpec = BetaMotionSpec.fastSpatial<Float>(reduceMotion)
    LaunchedEffect(key, reduceMotion) {
        if (reduceMotion) {
            progress.snapTo(1f)
        } else {
            progress.animateTo(1f, enterSpec)
        }
    }
    this.graphicsLayer {
        val p = progress.value
        val s = if (reduceMotion) 1f else (0.9f + 0.1f * p)
        scaleX = s
        scaleY = s
        alpha = p.coerceIn(0f, 1f)
    }
}

