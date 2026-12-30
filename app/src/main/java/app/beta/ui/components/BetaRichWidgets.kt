package app.beta.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.beta.Obj
import app.beta.money
import app.beta.number
import app.beta.telemetry
import app.beta.text
import app.beta.ui.motion.BetaMotionDuration
import app.beta.ui.motion.BetaMotionEasing
import app.beta.ui.motion.BetaMotionSpec
import app.beta.ui.motion.pressScale
import app.beta.ui.theme.BetaRadius
import app.beta.ui.theme.BetaShapeTokens
import app.beta.ui.theme.BetaSpacing
import app.beta.ui.theme.BetaThemeTokens
import app.beta.ui.theme.BetaTouchTarget
import app.beta.ui.theme.coloredButtonShadow
import app.beta.ui.theme.stitchedBorder
import java.text.BreakIterator
import java.time.LocalDateTime
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlinx.coroutines.delay

// ---------------------------------------------------------------------------
// 1. Thai Grapheme-Safe Typewriter & Time-of-Day Greeting (BreakIterator)
// ---------------------------------------------------------------------------

/**
 * Splits text by Unicode grapheme clusters using [BreakIterator] so Thai consonants
 * stay combined with upper/lower vowels and tone marks, and multi-codepoint emojis never split.
 */
fun splitThaiGraphemes(text: String): List<String> {
    if (text.isEmpty()) return emptyList()
    val iterator = BreakIterator.getCharacterInstance(Locale("th", "TH"))
    iterator.setText(text)
    val result = mutableListOf<String>()
    var start = iterator.first()
    var end = iterator.next()
    while (end != BreakIterator.DONE) {
        result.add(text.substring(start, end))
        start = end
        end = iterator.next()
    }
    return result
}

/** Cozy greeting matched to time of day (เช้า / บ่าย / เย็น / ดึก). */
fun betaTimeOfDayGreeting(now: LocalDateTime, nickname: String = ""): String {
    val name = if (nickname.isNotBlank()) " $nickname" else ""
    return when (now.hour) {
        in 5..11 -> "อรุณสวัสดิ์ยามเช้า$name ค่ะ 🌤️"
        in 12..16 -> "สวัสดีตอนบ่าย$name ค่ะ ☀️"
        in 17..20 -> "สวัสดีตอนเย็น$name ค่ะ 🌇"
        else -> "ดึกแล้วนะ$name พักผ่อนเยอะๆ ค่ะ 🌙"
    }
}

@Composable
fun BetaGraphemeTypewriterText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.titleMedium,
    color: Color = telemetry.ink,
    graphemeDelayMs: Long = 38L,
    maxLines: Int = 2,
) {
    val reduceMotion = BetaThemeTokens.reduceMotion
    val graphemes = remember(text) { splitThaiGraphemes(text) }
    var visibleCount by remember(text, reduceMotion) {
        mutableIntStateOf(if (reduceMotion) graphemes.size else 1.coerceAtMost(graphemes.size))
    }
    LaunchedEffect(text, reduceMotion) {
        if (reduceMotion) {
            visibleCount = graphemes.size
            return@LaunchedEffect
        }
        visibleCount = 1.coerceAtMost(graphemes.size)
        for (i in 2..graphemes.size) {
            delay(graphemeDelayMs)
            visibleCount = i
        }
    }
    val shown = remember(graphemes, visibleCount) {
        graphemes.take(visibleCount.coerceIn(0, graphemes.size)).joinToString("")
    }
    Text(
        text = shown,
        modifier = modifier,
        style = style,
        color = color,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

// ---------------------------------------------------------------------------
// 2. Gradient CTA Button with Colored Shadow & Single Shine Sweep
// ---------------------------------------------------------------------------

/** Draws a single diagonal light sheen sweeping across the composable once when entering. */
fun Modifier.shineSweepOnce(
    triggerKey: Any = Unit,
    enabled: Boolean = true,
): Modifier = composed {
    val reduceMotion = BetaThemeTokens.reduceMotion
    val sheenProgress = remember(triggerKey) { Animatable(-0.4f) }
    LaunchedEffect(triggerKey, enabled, reduceMotion) {
        if (enabled && !reduceMotion) {
            sheenProgress.snapTo(-0.4f)
            delay(320L)
            sheenProgress.animateTo(
                targetValue = 1.45f,
                animationSpec = tween(durationMillis = 820, easing = FastOutSlowInEasing),
            )
        } else {
            sheenProgress.snapTo(1.45f)
        }
    }
    this.drawWithContent {
        drawContent()
        val p = sheenProgress.value
        if (p in -0.35f..1.4f && enabled && !reduceMotion) {
            val w = size.width
            val h = size.height
            val centerX = w * p
            val bandW = (w * 0.28f).coerceAtLeast(36.dp.toPx())
            drawRect(
                brush =
                    Brush.linearGradient(
                        colors =
                            listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.36f),
                                Color.Transparent,
                            ),
                        start = Offset(centerX - bandW, 0f),
                        end = Offset(centerX + bandW, h),
                    )
            )
        }
    }
}

@Composable
fun BetaGradientShineButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shineKey: Any = label,
    enabled: Boolean = true,
) {
    val t = telemetry
    val shape = BetaShapeTokens.button
    val src = remember { MutableInteractionSource() }
    val scale = rememberPressScaleState(src, pressedScale = 0.96f, enabled = enabled)
    val brush =
        if (t.dark) {
            Brush.horizontalGradient(listOf(Color(0xFFFFB5D2), t.accent))
        } else {
            Brush.horizontalGradient(listOf(t.accent, Color(0xFFB02B5F)))
        }
    Box(
        modifier =
            modifier.fillMaxWidth()
                .heightIn(min = BetaTouchTarget.buttonHeight)
                .graphicsLayer {
                    val s = scale.value
                    scaleX = s
                    scaleY = s
                }
                .coloredButtonShadow(
                    color = t.accent,
                    shape = shape,
                    enabled = enabled,
                    pressScaleProvider = { scale.value },
                )
                .clip(shape)
                .background(brush, shape)
                .shineSweepOnce(triggerKey = shineKey, enabled = enabled)
                .semantics {
                    role = Role.Button
                    contentDescription = label
                }
                .clickable(
                    interactionSource = src,
                    indication = null,
                    enabled = enabled,
                    onClick = onClick,
                )
                .padding(horizontal = BetaSpacing.lg, vertical = BetaSpacing.sm),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = t.onAccent,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// ---------------------------------------------------------------------------
// 3. Wellness Bento Grid (Liquid Wave Glass + Wavy Ring + Count-Up kcal)
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BetaWellnessBentoGrid(
    waterMl: Long,
    waterGoalMl: Long,
    workoutName: String,
    workoutDone: Int,
    workoutTotal: Int,
    foodKcal: Int,
    foodProtein: Int,
    onWaterClick: () -> Unit,
    onQuickAddWater: () -> Unit,
    onWorkoutClick: () -> Unit,
    onFoodClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val t = telemetry
    val sem = BetaThemeTokens.semantic
    val reduceMotion = BetaThemeTokens.reduceMotion
    val waterTarget = (waterMl.toFloat() / waterGoalMl.coerceAtLeast(1L)).coerceIn(0f, 1f)
    val waterProgress =
        animateFloatAsState(
            targetValue = waterTarget,
            animationSpec = BetaMotionSpec.smoothSpring(reduceMotion),
            label = "bentoWaterFill",
        )
    val reachedGoal = waterMl >= waterGoalMl
    val waterColor = if (reachedGoal) sem.success else Color(0xFF4BA3E3)

    val wavePhaseState: State<Float> =
        if (reduceMotion) {
            remember { mutableFloatStateOf(0f) }
        } else {
            val inf = rememberInfiniteTransition(label = "waterWave")
            inf.animateFloat(
                initialValue = 0f,
                targetValue = (2.0 * PI).toFloat(),
                animationSpec =
                    infiniteRepeatable(
                        animation = tween(durationMillis = 2400, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart,
                    ),
                label = "wavePhase",
            )
        }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(BetaSpacing.xs),
    ) {
        Text(
            text = "การดูแลตัวเอง",
            color = t.muted,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(BetaSpacing.sm),
            verticalAlignment = Alignment.Top,
        ) {
            // Left Large Card: Water (Baby Blue + Stitched Border + Liquid Wave Glass + 8 Cat Paws)
            BetaCard(
                modifier =
                    Modifier.weight(1.12f)
                        .stitchedBorder(
                            inset = 6.dp,
                            color =
                                if (reachedGoal) sem.success.copy(alpha = 0.55f)
                                else sem.stitchedBorder,
                        ),
                containerColor = sem.babyBlueContainer,
                padding = PaddingValues(BetaSpacing.md),
                accentBorder = if (reachedGoal) sem.success.copy(alpha = 0.55f) else null,
                onClick = onWaterClick,
                onClickLabel = "เปิดหน้าบันทึกน้ำดื่ม",
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("น้ำดื่ม", color = t.muted, style = MaterialTheme.typography.labelMedium)
                    Text(
                        text = if (reachedGoal) "ครบแล้ว! 🎉" else "${(waterTarget * 100).toInt()}%",
                        color = if (reachedGoal) sem.success else sem.babyBlueAccent,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    )
                }

                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(modifier = Modifier.size(100.dp), contentAlignment = Alignment.Center) {
                        CircularWavyProgressIndicator(
                            progress = { waterProgress.value },
                            modifier = Modifier.fillMaxSize(),
                            color = waterColor,
                            trackColor = t.ink.copy(alpha = 0.12f),
                        )
                        BetaLiquidWaterGlass(
                            fillProvider = { waterProgress.value },
                            phaseProvider = { wavePhaseState.value },
                            waterColor = waterColor,
                            outlineColor = t.border,
                            modifier = Modifier.size(56.dp),
                        )
                    }
                }

                // 8 Cat Paw prints progress indicator (each paw = 1/8 of daily goal)
                BetaCatPawProgressRow(
                    waterMl = waterMl,
                    waterGoalMl = waterGoalMl,
                    modifier = Modifier.fillMaxWidth(),
                )

                Text(
                    text = "$waterMl / $waterGoalMl มล.",
                    color = t.ink,
                    style =
                        MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                        ),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 1,
                )
                val quickSrc = remember { MutableInteractionSource() }
                Box(
                    modifier =
                        Modifier.fillMaxWidth()
                            .heightIn(min = 38.dp)
                            .pressScale(quickSrc, 0.96f)
                            .clip(BetaShapeTokens.chip)
                            .background(waterColor.copy(alpha = if (t.dark) 0.24f else 0.18f), BetaShapeTokens.chip)
                            .border(0.75.dp, waterColor.copy(alpha = 0.50f), BetaShapeTokens.chip)
                            .clickable(
                                interactionSource = quickSrc,
                                indication = null,
                                onClickLabel = "ดื่มน้ำเพิ่ม 250 มิลลิลิตร",
                                onClick = onQuickAddWater,
                            ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "+250 มล.",
                        color = sem.babyBlueAccent,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }

            // Right Column: Workout & Food Small Cards
            Column(
                modifier = Modifier.weight(0.96f),
                verticalArrangement = Arrangement.spacedBy(BetaSpacing.sm),
            ) {
                BetaCard(
                    modifier = Modifier.fillMaxWidth(),
                    padding = PaddingValues(BetaSpacing.md),
                    accentBorder =
                        if (workoutTotal > 0 && workoutDone >= workoutTotal) sem.success.copy(alpha = 0.55f)
                        else null,
                    onClick = onWorkoutClick,
                    onClickLabel = "เปิดหน้าฝึก",
                ) {
                    Text("ฝึก", color = t.muted, style = MaterialTheme.typography.labelMedium)
                    Text(
                        text = "$workoutDone/$workoutTotal",
                        color =
                            if (workoutTotal > 0 && workoutDone >= workoutTotal) sem.success
                            else t.ink,
                        style =
                            MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum",
                            ),
                    )
                    Text(
                        text = workoutName,
                        color = t.muted,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val wFrac =
                        if (workoutTotal > 0) (workoutDone.toFloat() / workoutTotal).coerceIn(0f, 1f)
                        else 0f
                    LinearProgressIndicator(
                        progress = { wFrac },
                        modifier =
                            Modifier.fillMaxWidth()
                                .height(6.dp)
                                .clip(BetaShapeTokens.chip),
                        color = if (wFrac >= 1f) sem.success else t.accent,
                        trackColor = t.surfaceRaised,
                    )
                }

                BetaCard(
                    modifier = Modifier.fillMaxWidth(),
                    padding = PaddingValues(BetaSpacing.md),
                    onClick = onFoodClick,
                    onClickLabel = "เปิดหน้าอาหาร",
                ) {
                    Text("อาหาร", color = t.muted, style = MaterialTheme.typography.labelMedium)
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        BetaAnimatedKcalLabel(
                            foodKcal = foodKcal,
                            reduceMotion = reduceMotion,
                            color = t.ink,
                            style =
                                MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum",
                                ),
                        )
                        Text(
                            text = "kcal",
                            color = t.muted,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(bottom = 5.dp),
                        )
                    }
                    Text(
                        text = "โปรตีน $foodProtein ก.",
                        color = sem.accentText,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Isolated count-up label so animated kcal ticks only recompose this single text node,
 * keeping the water liquid glass and wavy progress ring untouched during the 700ms count-up.
 */
@Composable
private fun BetaAnimatedKcalLabel(
    foodKcal: Int,
    reduceMotion: Boolean,
    color: Color,
    style: androidx.compose.ui.text.TextStyle,
) {
    val kcalAnimated by
        animateIntAsState(
            targetValue = foodKcal.coerceAtLeast(0),
            animationSpec =
                if (reduceMotion) tween(BetaMotionDuration.reducedFade)
                else tween(durationMillis = 700, easing = FastOutSlowInEasing),
            label = "bentoKcalCountUp",
        )
    Text(
        text = "%,d".format(kcalAnimated),
        color = color,
        style = style,
        maxLines = 1,
    )
}

/**
 * 8 cat paw prints progress bar under the water glass (each paw = 1/8 of [waterGoalMl]).
 * Reached paws turn Raspberry Pink and gently bounce when crossed (respects Reduce Motion).
 */
@Composable
fun BetaCatPawProgressRow(
    waterMl: Long,
    waterGoalMl: Long,
    modifier: Modifier = Modifier,
) {
    val t = telemetry
    val reduceMotion = BetaThemeTokens.reduceMotion
    val goal = waterGoalMl.coerceAtLeast(1L)
    val pinkColor = t.accent
    val emptyColor = t.ink.copy(alpha = if (t.dark) 0.22f else 0.16f)

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Row(
            modifier = Modifier.widthIn(max = 148.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            for (i in 0 until 8) {
                val reached = waterMl * 8L >= goal * (i + 1L)
                var wasReached by remember { mutableStateOf(reached) }
                val bounce = remember { Animatable(1f) }
                LaunchedEffect(reached, reduceMotion) {
                    if (reached && !wasReached && !reduceMotion) {
                        bounce.snapTo(0.85f)
                        bounce.animateTo(1.34f, tween(110, easing = FastOutSlowInEasing))
                        bounce.animateTo(1f, BetaMotionSpec.tactileSpring(false))
                    }
                    wasReached = reached
                }
                val color = if (reached) pinkColor else emptyColor
                Canvas(
                    modifier =
                        Modifier.weight(1f)
                            .aspectRatio(1f)
                            .graphicsLayer {
                                val s = bounce.value
                                scaleX = s
                                scaleY = s
                            }
                ) {
                    val w = size.width
                    val h = size.height
                    // Main cushioned heel pad
                    drawOval(
                        color = color,
                        topLeft = Offset(w * 0.20f, h * 0.48f),
                        size = Size(w * 0.60f, h * 0.40f),
                    )
                    // Four tiny toe beans
                    drawOval(color, topLeft = Offset(w * 0.08f, h * 0.28f), size = Size(w * 0.20f, h * 0.24f))
                    drawOval(color, topLeft = Offset(w * 0.28f, h * 0.10f), size = Size(w * 0.20f, h * 0.25f))
                    drawOval(color, topLeft = Offset(w * 0.52f, h * 0.10f), size = Size(w * 0.20f, h * 0.25f))
                    drawOval(color, topLeft = Offset(w * 0.72f, h * 0.28f), size = Size(w * 0.20f, h * 0.24f))
                }
            }
        }
    }
}

@Composable
private fun BetaLiquidWaterGlass(
    fillProvider: () -> Float,
    phaseProvider: () -> Float,
    waterColor: Color,
    outlineColor: Color,
    modifier: Modifier = Modifier,
) {
    val wavePath = remember { Path() }
    val waveBackPath = remember { Path() }
    val glassPath = remember { Path() }
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val topLeftX = w * 0.16f
        val topRightX = w * 0.84f
        val botLeftX = w * 0.25f
        val botRightX = w * 0.75f
        val topY = h * 0.14f
        val botY = h * 0.88f

        glassPath.reset()
        glassPath.moveTo(topLeftX, topY)
        glassPath.lineTo(topRightX, topY)
        glassPath.lineTo(botRightX, botY - 4.dp.toPx())
        glassPath.quadraticTo(botRightX, botY, botRightX - 4.dp.toPx(), botY)
        glassPath.lineTo(botLeftX + 4.dp.toPx(), botY)
        glassPath.quadraticTo(botLeftX, botY, botLeftX, botY - 4.dp.toPx())
        glassPath.close()

        val fill = fillProvider().coerceIn(0f, 1f)
        val phase = phaseProvider()
        val levelY = botY - (botY - topY) * fill
        val amp = (3.5.dp.toPx() * (if (fill in 0.03f..0.97f) 1f else 0.2f))

        clipPath(glassPath) {
            if (fill > 0.01f) {
                waveBackPath.reset()
                waveBackPath.moveTo(0f, h)
                var x = 0f
                val step = 4f
                while (x <= w + step) {
                    val y = levelY - 1.5f + sin((x / w) * 2f * PI.toFloat() + phase + 1.6f) * amp
                    waveBackPath.lineTo(x, y)
                    x += step
                }
                waveBackPath.lineTo(w, h)
                waveBackPath.close()
                drawPath(waveBackPath, color = waterColor.copy(alpha = 0.45f))

                wavePath.reset()
                wavePath.moveTo(0f, h)
                x = 0f
                while (x <= w + step) {
                    val y = levelY + sin((x / w) * 2f * PI.toFloat() + phase) * amp
                    wavePath.lineTo(x, y)
                    x += step
                }
                wavePath.lineTo(w, h)
                wavePath.close()
                drawPath(wavePath, color = waterColor.copy(alpha = 0.85f))
            }
        }
        drawPath(
            path = glassPath,
            color = outlineColor.copy(alpha = 0.85f),
            style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round),
        )
    }
}

// ---------------------------------------------------------------------------
// 4. Odometer Rolling Money Counter (per-digit AnimatedContent)
// ---------------------------------------------------------------------------

@Composable
fun BetaOdometerMoneyText(
    amountSatang: Long,
    modifier: Modifier = Modifier,
    color: Color = telemetry.ink,
    style: TextStyle = MaterialTheme.typography.displaySmall,
) {
    val reduceMotion = BetaThemeTokens.reduceMotion
    var prevAmount by remember { mutableLongStateOf(amountSatang) }
    val increasing = amountSatang >= prevAmount
    LaunchedEffect(amountSatang) {
        prevAmount = amountSatang
    }

    val sign =
        when {
            amountSatang > 0L -> "+"
            amountSatang < 0L -> "−"
            else -> ""
        }
    val formatted = money(abs(amountSatang))

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (sign.isNotEmpty()) {
            Text(
                text = sign,
                color = color,
                style = style.copy(fontFamily = FontFamily.Monospace, fontFeatureSettings = "tnum"),
            )
        }
        formatted.forEachIndexed { idx, ch ->
            // Use right-aligned place index so 100 -> 1,000 animates digits in place cleanly
            val placeKey = formatted.length - idx
            androidx.compose.runtime.key(placeKey) {
                AnimatedContent(
                    targetState = ch,
                    transitionSpec = {
                        if (reduceMotion || !targetState.isDigit() || !initialState.isDigit()) {
                            fadeIn(tween(BetaMotionDuration.reducedFade)) togetherWith
                                fadeOut(tween(BetaMotionDuration.reducedFade))
                        } else if (increasing) {
                            (slideInVertically(tween(260, easing = BetaMotionEasing.EmphasizedEnter)) { it } +
                                fadeIn(tween(180))) togetherWith
                                (slideOutVertically(tween(220, easing = BetaMotionEasing.EmphasizedExit)) { -it } +
                                    fadeOut(tween(140)))
                        } else {
                            (slideInVertically(tween(260, easing = BetaMotionEasing.EmphasizedEnter)) { -it } +
                                fadeIn(tween(180))) togetherWith
                                (slideOutVertically(tween(220, easing = BetaMotionEasing.EmphasizedExit)) { it } +
                                    fadeOut(tween(140)))
                        }
                    },
                    label = "odometerDigit",
                ) { c ->
                    Text(
                        text = c.toString(),
                        color = color,
                        style =
                            style.copy(
                                fontFamily = FontFamily.Monospace,
                                fontFeatureSettings = "tnum",
                            ),
                    )
                }
            }
        }
        Text(
            text = " ฿",
            color = color,
            style = style.copy(fontFamily = FontFamily.Monospace, fontFeatureSettings = "tnum"),
        )
    }
}

// ---------------------------------------------------------------------------
// 5. Morphing Submit Button (Label -> M3 LoadingIndicator -> Checkmark)
// ---------------------------------------------------------------------------

enum class MorphButtonPhase {
    Idle,
    Loading,
    Success,
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BetaMorphingSubmitButton(
    label: String,
    phase: MorphButtonPhase,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val t = telemetry
    val sem = BetaThemeTokens.semantic
    val reduceMotion = BetaThemeTokens.reduceMotion
    val haptic = LocalHapticFeedback.current
    val shape = BetaShapeTokens.button
    val src = remember { MutableInteractionSource() }
    val scale = rememberPressScaleState(src, pressedScale = 0.96f, enabled = enabled && phase == MorphButtonPhase.Idle)

    LaunchedEffect(phase) {
        if (phase == MorphButtonPhase.Success) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    val bgColor =
        when (phase) {
            MorphButtonPhase.Success -> sem.success
            else -> t.accent
        }
    val fgColor =
        when (phase) {
            MorphButtonPhase.Success -> sem.onSuccess
            else -> t.onAccent
        }

    Box(
        modifier =
            modifier.fillMaxWidth()
                .heightIn(min = BetaTouchTarget.buttonHeight)
                .graphicsLayer {
                    val s = scale.value
                    scaleX = s
                    scaleY = s
                }
                .coloredButtonShadow(
                    color = bgColor,
                    shape = shape,
                    enabled = enabled,
                    pressScaleProvider = { scale.value },
                )
                .clip(shape)
                .background(bgColor, shape)
                .semantics {
                    role = Role.Button
                    contentDescription = label
                }
                .clickable(
                    interactionSource = src,
                    indication = null,
                    enabled = enabled && phase == MorphButtonPhase.Idle,
                    onClick = onClick,
                )
                .padding(horizontal = BetaSpacing.lg, vertical = BetaSpacing.sm),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = phase,
            transitionSpec = {
                if (reduceMotion) {
                    fadeIn(tween(BetaMotionDuration.reducedFade)) togetherWith
                        fadeOut(tween(BetaMotionDuration.reducedFade))
                } else {
                    (scaleIn(initialScale = 0.72f, animationSpec = tween(220)) + fadeIn(tween(180))) togetherWith
                        (scaleOut(targetScale = 0.72f, animationSpec = tween(160)) + fadeOut(tween(120)))
                }
            },
            label = "morphSubmitButton",
        ) { p ->
            when (p) {
                MorphButtonPhase.Idle ->
                    Text(
                        text = label,
                        color = fgColor,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                    )
                MorphButtonPhase.Loading ->
                    LoadingIndicator(
                        modifier = Modifier.size(26.dp),
                        color = fgColor,
                    )
                MorphButtonPhase.Success ->
                    Text(
                        text = "✓  บันทึกสำเร็จ",
                        color = fgColor,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                    )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 6. Category Donut Chart (Canvas drawArc progressive sweep on enter)
// ---------------------------------------------------------------------------

private val DONUT_PALETTE_DARK =
    listOf(
        Color(0xFFFF9EC4), // Strawberry pink
        Color(0xFFC9B3FF), // Lavender
        Color(0xFF8FD0FF), // Baby blue
        Color(0xFF9BF0D1), // Mint
        Color(0xFFFFB8D5), // Soft blush pink
        Color(0xFFE5A8F2), // Berry lilac
    )

private val DONUT_PALETTE_LIGHT =
    listOf(
        Color(0xFFC93A72), // Raspberry pink
        Color(0xFF7A52C7), // Lavender
        Color(0xFF2B7BB9), // Baby blue
        Color(0xFF1F6E58), // Mint
        Color(0xFFD95B8A), // Rose milk
        Color(0xFF8F3F7A), // Berry plum
    )

@Composable
fun BetaCategoryDonutChart(
    rows: List<Obj>,
    modifier: Modifier = Modifier,
) {
    val t = telemetry
    val reduceMotion = BetaThemeTokens.reduceMotion
    val palette = if (t.dark) DONUT_PALETTE_DARK else DONUT_PALETTE_LIGHT

    val slices = remember(rows) {
        val expenses = rows.filter { it.text("type") == "expense" }
        val source = expenses.ifEmpty { rows }
        val grouped =
            source.groupBy { it.text("category").ifBlank { "อื่น ๆ" } }
                .mapValues { (_, list) -> list.sumOf { it.number("amount") } }
                .filterValues { it > 0L }
                .entries
                .sortedByDescending { it.value }
        val isExpenseChart = expenses.isNotEmpty()
        Pair(isExpenseChart, grouped)
    }
    val (isExpenseChart, entries) = slices
    val total = remember(entries) { entries.sumOf { it.value }.coerceAtLeast(1L) }
    val sweepAnim = remember(entries) { Animatable(if (reduceMotion) 1f else 0f) }

    LaunchedEffect(entries, reduceMotion) {
        if (reduceMotion) {
            sweepAnim.snapTo(1f)
        } else {
            sweepAnim.snapTo(0f)
            sweepAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            )
        }
    }

    if (entries.isEmpty()) return

    BetaCard(modifier = modifier, padding = PaddingValues(BetaSpacing.md)) {
        Text(
            text = if (isExpenseChart) "สัดส่วนรายจ่ายตามหมวด" else "สัดส่วนรายรับตามหมวด",
            color = t.muted,
            style = MaterialTheme.typography.labelMedium,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(BetaSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.size(116.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokePx = 18.dp.toPx()
                    val inset = strokePx * 0.5f + 2.dp.toPx()
                    val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                    val topLeft = Offset(inset, inset)
                    val progress = sweepAnim.value
                    // Track circle
                    drawArc(
                        color = t.surfaceRaised,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx),
                    )
                    var startAngle = -90f
                    val gap = if (entries.size > 1) 2.5f else 0f
                    entries.forEachIndexed { idx, entry ->
                        val fullSweep = (entry.value.toFloat() / total.toFloat()) * 360f
                        val drawSweep = (fullSweep * progress - gap).coerceAtLeast(0.5f)
                        if (fullSweep * progress > 0.5f) {
                            drawArc(
                                color = palette[idx % palette.size],
                                startAngle = startAngle,
                                sweepAngle = drawSweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Butt),
                            )
                        }
                        startAngle += fullSweep * progress
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${entries.size} หมวด",
                        color = t.ink,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                entries.take(5).forEachIndexed { idx, (cat, amt) ->
                    val pct = ((amt.toFloat() / total.toFloat()) * 100f).toInt()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(BetaSpacing.xs),
                    ) {
                        Box(
                            Modifier.size(10.dp)
                                .clip(CircleShape)
                                .background(palette[idx % palette.size])
                        )
                        Text(
                            text = cat,
                            color = t.ink,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "$pct%",
                            color = t.muted,
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        )
                    }
                }
            }
        }
    }
}
