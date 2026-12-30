package app.beta.ui.components

import android.content.res.Resources
import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.toPath
import app.beta.Obj
import app.beta.R
import app.beta.obj
import app.beta.rows
import app.beta.telemetry
import app.beta.text
import app.beta.ui.motion.BetaMotionSpec
import app.beta.ui.theme.BetaRadius
import app.beta.ui.theme.BetaSpacing
import app.beta.ui.theme.BetaThemeTokens
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import nl.dionsegijn.konfetti.compose.KonfettiView
import nl.dionsegijn.konfetti.core.Party
import nl.dionsegijn.konfetti.core.Position
import nl.dionsegijn.konfetti.core.emitter.Emitter
import nl.dionsegijn.konfetti.core.models.Shape
import nl.dionsegijn.konfetti.xml.image.ImageUtil

// ---------------------------------------------------------------------------
// Beta Mascot Expressions & Preload Cache
// ---------------------------------------------------------------------------

enum class BetaMood(val resId: Int, val contentDesc: String) {
    Normal(R.drawable.beta_normal, "เบต้าอารมณ์ปกติ"),
    Happy(R.drawable.beta_happy, "เบต้าดีใจ"),
    Worried(R.drawable.beta_worried, "เบต้าเป็นห่วงเรื่องดื่มน้ำ"),
    Sleepy(R.drawable.beta_sleepy, "เบต้าง่วงนอน"),
    Surprised(R.drawable.beta_surprised, "เบต้าตกใจ"),
    Blush(R.drawable.beta_blush, "เบต้าเขินแก้มแดง"),
    Pout(R.drawable.beta_pout, "เบต้างอนที่ไม่ได้เจอกันนาน"),
    Wink(R.drawable.beta_wink, "เบต้าขยิบตาให้ทิปส์"),
}

private val ALL_MASCOT_RES_IDS =
    intArrayOf(
        R.drawable.beta_normal,
        R.drawable.beta_blink,
        R.drawable.beta_happy,
        R.drawable.beta_worried,
        R.drawable.beta_sleepy,
        R.drawable.beta_surprised,
        R.drawable.beta_blush,
        R.drawable.beta_pout,
        R.drawable.beta_wink,
    )

private val mascotBitmapCache = ConcurrentHashMap<Int, ImageBitmap>()

/** Preloads all 9 Beta mood bitmaps once so mood Crossfade & blink never drop frames. */
fun preloadBetaMascotBitmaps(resources: Resources) {
    for (resId in ALL_MASCOT_RES_IDS) {
        if (!mascotBitmapCache.containsKey(resId)) {
            BitmapFactory.decodeResource(resources, resId)?.asImageBitmap()?.let {
                mascotBitmapCache.putIfAbsent(resId, it)
            }
        }
    }
}

private fun loadMascotBitmapSync(resources: Resources, resId: Int): ImageBitmap? =
    mascotBitmapCache[resId]
        ?: BitmapFactory.decodeResource(resources, resId)?.asImageBitmap()?.also {
            mascotBitmapCache.putIfAbsent(resId, it)
        }

private val ISO_DATE_REGEX = Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}")

/**
 * Computes how many days have elapsed since the user's last recorded activity before [today].
 * Returns `0` when the user already has activity today or has no prior history.
 */
fun computeInactiveDays(b: Obj, today: LocalDate): Long {
    val todayKey = today.toString()
    val daysObj = b.obj("days")
    if (daysObj.obj(todayKey).isNotEmpty()) return 0L

    var latest: LocalDate? = null
    fun consider(raw: String) {
        if (!ISO_DATE_REGEX.matches(raw)) return
        val d = runCatching { LocalDate.parse(raw) }.getOrNull() ?: return
        if (d <= today && (latest == null || d > latest)) latest = d
    }

    daysObj.forEach { (k, v) ->
        if (v is Obj && v.isNotEmpty()) consider(k)
    }
    b.rows("financeEntries").forEach { consider(it.text("date")) }
    b.rows("betaMessages").forEach { consider(it.text("date")) }
    b.rows("bodyLogs").forEach { consider(it.text("date")) }

    val last = latest ?: return 0L
    if (last == today) return 0L
    return ChronoUnit.DAYS.between(last, today).coerceAtLeast(0L)
}

/**
 * Resolves Beta's expression for the "วันนี้" hero card:
 * - Save just succeeded -> [BetaMood.Happy]
 * - Currently showing helpful tip -> [BetaMood.Wink]
 * - Away more than 3 days -> [BetaMood.Pout]
 * - After 22:00 (or before 05:00) -> [BetaMood.Sleepy]
 * - After 14:00 with no water logged -> [BetaMood.Worried]
 * - Reached daily water goal -> [BetaMood.Happy]
 * - Otherwise -> [BetaMood.Normal]
 */
fun resolveTodayBetaMood(
    now: LocalDateTime,
    waterMl: Long,
    waterGoalMl: Long = 2000L,
    savedRecently: Boolean = false,
    inactiveDays: Long = 0L,
    givingTips: Boolean = false,
): BetaMood =
    when {
        savedRecently -> BetaMood.Happy
        givingTips -> BetaMood.Wink
        inactiveDays > 3L -> BetaMood.Pout
        now.hour >= 22 || now.hour < 5 -> BetaMood.Sleepy
        now.hour >= 14 && waterMl <= 0L -> BetaMood.Worried
        waterMl >= waterGoalMl -> BetaMood.Happy
        else -> BetaMood.Normal
    }

private val BETA_TAP_PHRASES =
    listOf(
        "อ๊ะ! แตะเค้าทำไมคะ~ ✦",
        "วันนี้เป็นยังไงบ้างเอ่ย?",
        "อย่าลืมจิบน้ำด้วยนะคะ 💧",
        "เบต้าอยู่ตรงนี้ช่วยเสมอนะ!",
        "เก่งมากเลย สู้ๆ นะคะ 💗",
        "พักหายใจลึกๆ สักครู่ไหมคะ?",
    )

private const val BETA_BLUSH_EASTER_EGG = "อ๊ะ จิ้มบ่อยจัง เขินนะ >///<"

private data class SparkleSpec(
    val xFrac: Float,
    val yFrac: Float,
    val sizeDp: Float,
    val phaseOffset: Float,
    val colorIndex: Int,
)

private val BETA_SPARKLES =
    listOf(
        SparkleSpec(0.14f, 0.22f, 8.5f, 0.0f, 0),
        SparkleSpec(0.86f, 0.17f, 7.5f, 1.55f, 1),
        SparkleSpec(0.10f, 0.56f, 6.5f, 3.1f, 2),
        SparkleSpec(0.90f, 0.48f, 8.0f, 4.7f, 3),
    )

private data class HeartParticle(
    val startXFrac: Float,
    val startYFrac: Float,
    val riseDp: Float,
    val swayAmpDp: Float,
    val swayFreq: Float,
    val phase: Float,
    val sizeDp: Float,
    val colorIndex: Int,
)

private fun drawFourPointStar(path: Path, cx: Float, cy: Float, radius: Float) {
    val inner = radius * 0.26f
    path.reset()
    path.moveTo(cx, cy - radius)
    path.quadraticTo(cx + inner, cy - inner, cx + radius, cy)
    path.quadraticTo(cx + inner, cy + inner, cx, cy + radius)
    path.quadraticTo(cx - inner, cy + inner, cx - radius, cy)
    path.quadraticTo(cx - inner, cy - inner, cx, cy - radius)
    path.close()
}

private fun drawHeartShape(path: Path, cx: Float, cy: Float, radius: Float) {
    path.reset()
    path.moveTo(cx, cy + radius * 0.9f)
    path.cubicTo(
        cx - radius * 1.35f,
        cy + radius * 0.05f,
        cx - radius * 1.1f,
        cy - radius * 1.05f,
        cx,
        cy - radius * 0.35f,
    )
    path.cubicTo(
        cx + radius * 1.1f,
        cy - radius * 1.05f,
        cx + radius * 1.35f,
        cy + radius * 0.05f,
        cx,
        cy + radius * 0.9f,
    )
    path.close()
}

// ---------------------------------------------------------------------------
// BetaMascot(mood): breathing, floating, blink, sparkles, floating hearts, blush easter egg
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BetaMascot(
    mood: BetaMood,
    modifier: Modifier = Modifier,
    size: Dp = 176.dp,
    showMorphBackdrop: Boolean = true,
    showSparkles: Boolean = true,
    enableTapReaction: Boolean = true,
    welcomeEntrance: Boolean = false,
    speechBubbleAlignTopStart: Boolean = true,
    onTapped: (() -> Unit)? = null,
) {
    val t = telemetry
    val context = LocalContext.current
    val resources = context.resources
    val reduceMotion = BetaThemeTokens.reduceMotion
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    // Preload all 9 mood bitmaps on IO thread
    var preloadDone by remember { mutableStateOf(mascotBitmapCache.size >= ALL_MASCOT_RES_IDS.size) }
    LaunchedEffect(resources) {
        if (!preloadDone) {
            withContext(Dispatchers.IO) { preloadBetaMascotBitmaps(resources) }
            preloadDone = true
        }
    }

    // Tap reaction state: surprised face (or Blush easter egg on 5 taps / 2s), floating hearts, bubble
    var tapMoodOverride by remember { mutableStateOf<BetaMood?>(null) }
    var bubbleText by remember { mutableStateOf<String?>(null) }
    var tapSeq by remember { mutableIntStateOf(0) }
    val tapTimestamps = remember { ArrayDeque<Long>() }
    val squashX = remember { Animatable(1f) }
    val squashY = remember { Animatable(1f) }
    var heartParticles by remember { mutableStateOf<List<HeartParticle>>(emptyList()) }
    val heartBurstProgress = remember { Animatable(1f) }

    val effectiveMood = tapMoodOverride ?: mood

    LaunchedEffect(tapSeq) {
        if (tapSeq == 0) return@LaunchedEffect
        val isBlush = tapMoodOverride == BetaMood.Blush
        delay(if (isBlush) 2800L else 1350L)
        tapMoodOverride = null
        delay(if (isBlush) 1200L else 1350L)
        bubbleText = null
    }

    // Idle breathing (scale 1.0 -> 1.02) & floating (4.dp range) + sparkle phase
    val infinite = if (reduceMotion) null else rememberInfiniteTransition(label = "mascotIdle")
    val breathScaleState: State<Float> =
        infinite?.animateFloat(
            initialValue = 1f,
            targetValue = 1.02f,
            animationSpec =
                infiniteRepeatable(
                    animation = tween(durationMillis = 3400, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
            label = "mascotBreath",
        ) ?: remember { mutableFloatStateOf(1f) }
    val floatDpState: State<Float> =
        infinite?.animateFloat(
            initialValue = -2f,
            targetValue = 2f,
            animationSpec =
                infiniteRepeatable(
                    animation = tween(durationMillis = 3700, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
            label = "mascotFloat",
        ) ?: remember { mutableFloatStateOf(0f) }

    // Twinkling 4-pointed sparkles around Beta (completely stopped under Reduce Motion)
    val sparklePhaseState: State<Float>? =
        if (reduceMotion || !showSparkles) null
        else {
            infinite?.animateFloat(
                initialValue = 0f,
                targetValue = (2.0 * PI).toFloat(),
                animationSpec =
                    infiniteRepeatable(
                        animation = tween(durationMillis = 3200, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart,
                    ),
                label = "mascotSparkle",
            )
        }

    // Backdrop Flower -> Heart morph & slow rotation
    val haloRotationState: State<Float> =
        infinite?.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec =
                infiniteRepeatable(
                    animation = tween(durationMillis = 24000, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart,
                ),
            label = "haloRotate",
        ) ?: remember { mutableFloatStateOf(0f) }
    val morphProgressState =
        animateFloatAsState(
            targetValue =
                if (effectiveMood == BetaMood.Happy || effectiveMood == BetaMood.Blush) 1f else 0f,
            animationSpec = BetaMotionSpec.defaultSpatial(reduceMotion),
            label = "flowerHeartMorph",
        )
    val flowerHeartMorph = remember {
        Morph(start = MaterialShapes.Flower, end = MaterialShapes.Heart)
    }
    val backdropBounds = remember { FloatArray(4) }
    val backdropAndroidPath = remember { android.graphics.Path() }

    // Optional Welcome screen spring bounce-in + greeting sway
    val enterScale = remember { Animatable(if (welcomeEntrance && !reduceMotion) 0.65f else 1f) }
    val swayRot = remember { Animatable(0f) }
    LaunchedEffect(welcomeEntrance, reduceMotion) {
        if (welcomeEntrance && !reduceMotion) {
            launch {
                enterScale.animateTo(
                    1f,
                    spring(dampingRatio = 0.56f, stiffness = 310f),
                )
            }
            delay(180L)
            swayRot.animateTo(-7f, tween(160, easing = FastOutSlowInEasing))
            swayRot.animateTo(7f, tween(220, easing = FastOutSlowInEasing))
            swayRot.animateTo(-4f, tween(180, easing = FastOutSlowInEasing))
            swayRot.animateTo(0f, spring(dampingRatio = 0.65f, stiffness = 280f))
        } else {
            enterScale.snapTo(1f)
            swayRot.snapTo(0f)
        }
    }

    // Random blink every 3-5 seconds (120ms duration), ONLY when mood == Normal
    val blinkAlpha = remember { Animatable(0f) }
    LaunchedEffect(effectiveMood, reduceMotion) {
        blinkAlpha.snapTo(0f)
        if (effectiveMood == BetaMood.Normal && !reduceMotion) {
            while (true) {
                delay(Random.nextLong(3000L, 5001L))
                blinkAlpha.animateTo(1f, tween(60, easing = FastOutSlowInEasing))
                blinkAlpha.animateTo(0f, tween(60, easing = FastOutSlowInEasing))
            }
        }
    }

    val interactionSource = remember { MutableInteractionSource() }
    val floatRangePx = with(density) { 1.dp.toPx() }
    val backdropColor =
        if (effectiveMood == BetaMood.Blush) Color(0xFFFF8BB8).copy(alpha = if (t.dark) 0.34f else 0.42f)
        else t.accent.copy(alpha = if (t.dark) 0.24f else 0.22f)
    val sparkleColors = remember(t.dark) {
        if (t.dark) {
            listOf(Color(0xFFFF9EC4), Color(0xFF9ED4FF), Color(0xFFD6C2FF), Color(0xFFFFFFFF))
        } else {
            listOf(Color(0xFFEC5C96), Color(0xFF63B4F5), Color(0xFF9C7CE8), Color(0xFFFFFFFF))
        }
    }
    val heartColors = remember(t.dark) {
        if (t.dark) {
            listOf(Color(0xFFFF82B2), Color(0xFFFFB8D5), Color(0xFFCFA8FF), Color(0xFF9ED4FF))
        } else {
            listOf(Color(0xFFE04884), Color(0xFFFF86B6), Color(0xFFA980F0), Color(0xFF69B8F7))
        }
    }
    val fxPath = remember { Path() }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.BottomCenter,
    ) {
        // Rotating Flower <-> Heart shape backdrop drawn strictly in draw phase
        if (showMorphBackdrop) {
            Box(
                modifier =
                    Modifier.fillMaxSize().drawBehind {
                        val progress = morphProgressState.value.coerceIn(0f, 1f)
                        val angle = if (progress > 0.7f) 0f else haloRotationState.value * (1f - progress * 0.75f)
                        flowerHeartMorph.toPath(progress, backdropAndroidPath)
                        flowerHeartMorph.calculateBounds(backdropBounds)
                        val bw = (backdropBounds[2] - backdropBounds[0]).coerceAtLeast(0.01f)
                        val bh = (backdropBounds[3] - backdropBounds[1]).coerceAtLeast(0.01f)
                        val cx = (backdropBounds[0] + backdropBounds[2]) * 0.5f
                        val cy = (backdropBounds[1] + backdropBounds[3]) * 0.5f
                        val targetScale = (minOf(this.size.width, this.size.height) * 0.88f) / maxOf(bw, bh)
                        val composePath = backdropAndroidPath.asComposePath()
                        withTransform({
                            translate(left = this@drawBehind.size.width * 0.5f, top = this@drawBehind.size.height * 0.46f)
                            rotate(degrees = angle, pivot = Offset.Zero)
                            scale(scaleX = targetScale, scaleY = targetScale, pivot = Offset.Zero)
                            translate(left = -cx, top = -cy)
                        }) {
                            drawPath(path = composePath, color = backdropColor)
                        }
                    }
            )
        }

        // Mascot character with Crossfade + blink overlay + breathing/float/squash-stretch
        Box(
            modifier =
                Modifier.fillMaxSize()
                    .graphicsLayer {
                        val b = breathScaleState.value
                        val e = enterScale.value
                        scaleX = b * e * squashX.value
                        scaleY = b * e * squashY.value
                        translationY = floatDpState.value * floatRangePx
                        rotationZ = swayRot.value
                        transformOrigin = TransformOrigin(0.5f, 0.92f)
                    }
                    .semantics {
                        contentDescription = effectiveMood.contentDesc
                        if (enableTapReaction || onTapped != null) role = Role.Button
                    }
                    .then(
                        if (enableTapReaction || onTapped != null) {
                            Modifier.clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                onClickLabel = "แตะทักทายเบต้า",
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (enableTapReaction) {
                                    val nowMs = System.currentTimeMillis()
                                    while (tapTimestamps.isNotEmpty() && nowMs - tapTimestamps.first() > 2000L) {
                                        tapTimestamps.removeFirst()
                                    }
                                    tapTimestamps.addLast(nowMs)

                                    if (tapTimestamps.size >= 5) {
                                        tapTimestamps.clear()
                                        tapMoodOverride = BetaMood.Blush
                                        bubbleText = BETA_BLUSH_EASTER_EGG
                                    } else if (tapMoodOverride != BetaMood.Blush) {
                                        tapMoodOverride = BetaMood.Surprised
                                        val pool = BETA_TAP_PHRASES.filter { it != bubbleText }
                                        bubbleText = pool[Random.nextInt(pool.size)]
                                    }
                                    tapSeq += 1

                                    if (!reduceMotion) {
                                        val count = Random.nextInt(5, 9) // 5..8 floating hearts
                                        heartParticles =
                                            List(count) { i ->
                                                HeartParticle(
                                                    startXFrac = 0.22f + (i / (count - 1).coerceAtLeast(1).toFloat()) * 0.56f + (Random.nextFloat() - 0.5f) * 0.12f,
                                                    startYFrac = 0.36f + Random.nextFloat() * 0.22f,
                                                    riseDp = 42f + Random.nextFloat() * 38f,
                                                    swayAmpDp = 7f + Random.nextFloat() * 10f,
                                                    swayFreq = 1.6f + Random.nextFloat() * 1.4f,
                                                    phase = Random.nextFloat() * (2f * PI.toFloat()),
                                                    sizeDp = 6.5f + Random.nextFloat() * 4.5f,
                                                    colorIndex = i % heartColors.size,
                                                )
                                            }
                                        scope.launch {
                                            heartBurstProgress.snapTo(0f)
                                            heartBurstProgress.animateTo(
                                                1f,
                                                tween(durationMillis = 1150, easing = FastOutSlowInEasing),
                                            )
                                        }
                                        scope.launch {
                                            squashX.animateTo(1.13f, tween(70, easing = FastOutSlowInEasing))
                                            squashX.animateTo(0.91f, tween(90, easing = FastOutSlowInEasing))
                                            squashX.animateTo(
                                                1f,
                                                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 420f),
                                            )
                                        }
                                        scope.launch {
                                            squashY.animateTo(0.87f, tween(70, easing = FastOutSlowInEasing))
                                            squashY.animateTo(1.09f, tween(90, easing = FastOutSlowInEasing))
                                            squashY.animateTo(
                                                1f,
                                                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 420f),
                                            )
                                        }
                                    }
                                }
                                onTapped?.invoke()
                            }
                        } else Modifier
                    ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Crossfade(
                targetState = effectiveMood,
                animationSpec = tween(durationMillis = if (reduceMotion) 100 else 200),
                label = "betaMoodCrossfade",
            ) { currentMood ->
                val mainBmp = remember(currentMood.resId, preloadDone) {
                    loadMascotBitmapSync(resources, currentMood.resId)
                }
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                    if (mainBmp != null) {
                        Image(
                            bitmap = mainBmp,
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    if (currentMood == BetaMood.Normal) {
                        val blinkBmp = remember(preloadDone) {
                            loadMascotBitmapSync(resources, R.drawable.beta_blink)
                        }
                        if (blinkBmp != null) {
                            Image(
                                bitmap = blinkBmp,
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier =
                                    Modifier.fillMaxSize().graphicsLayer {
                                        alpha = blinkAlpha.value
                                    },
                            )
                        }
                    }
                }
            }
        }

        // Twinkling 4-pointed sparkles ✦ & swaying floating hearts (stopped when reduceMotion == true)
        if (!reduceMotion && (sparklePhaseState != null || heartParticles.isNotEmpty())) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (sparklePhaseState != null) {
                    val phase = sparklePhaseState.value
                    for (sp in BETA_SPARKLES) {
                        val wave = (sin(phase + sp.phaseOffset) * 0.5f + 0.5f)
                        val alpha = 0.25f + 0.72f * wave
                        val rad = sp.sizeDp.dp.toPx() * (0.55f + 0.55f * wave)
                        drawFourPointStar(
                            path = fxPath,
                            cx = this.size.width * sp.xFrac,
                            cy = this.size.height * sp.yFrac,
                            radius = rad,
                        )
                        drawPath(
                            path = fxPath,
                            color = sparkleColors[sp.colorIndex].copy(alpha = alpha),
                        )
                    }
                }

                val p = heartBurstProgress.value
                if (p < 0.995f && heartParticles.isNotEmpty()) {
                    val fadeAlpha = (1f - p).coerceIn(0f, 1f)
                    for (hp in heartParticles) {
                        val cx =
                            this.size.width * hp.startXFrac +
                                sin(p * 2f * PI.toFloat() * hp.swayFreq + hp.phase) * hp.swayAmpDp.dp.toPx()
                        val cy = this.size.height * hp.startYFrac - p * hp.riseDp.dp.toPx()
                        val r = hp.sizeDp.dp.toPx() * (0.75f + 0.35f * sin(p * PI.toFloat()))
                        drawHeartShape(path = fxPath, cx = cx, cy = cy, radius = r)
                        drawPath(
                            path = fxPath,
                            color = heartColors[hp.colorIndex].copy(alpha = fadeAlpha * 0.92f),
                        )
                    }
                }
            }
        }

        // Cute floating speech bubble on tap / blush easter egg
        AnimatedVisibility(
            visible = bubbleText != null,
            enter =
                scaleIn(
                    initialScale = 0.72f,
                    animationSpec = BetaMotionSpec.fastSpatial(reduceMotion),
                ) + fadeIn(tween(140)),
            exit = scaleOut(targetScale = 0.8f, animationSpec = tween(140)) + fadeOut(tween(120)),
            modifier =
                Modifier.align(
                    if (speechBubbleAlignTopStart) Alignment.TopStart else Alignment.TopCenter
                )
                    .offset { IntOffset(if (speechBubbleAlignTopStart) (-24).dp.roundToPx() else 0, 2.dp.roundToPx()) },
        ) {
            val bubbleShape = RoundedCornerShape(BetaRadius.lg)
            Box(
                modifier =
                    Modifier.widthIn(max = 186.dp)
                        .clip(bubbleShape)
                        .background(t.surfaceRaised, bubbleShape)
                        .border(1.dp, t.accent.copy(alpha = 0.55f), bubbleShape)
                        .padding(horizontal = BetaSpacing.sm, vertical = 6.dp)
            ) {
                Text(
                    text = bubbleText.orEmpty(),
                    color = t.ink,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Chat Avatar with Rotating MaterialShapes.Cookie9Sided Backdrop
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BetaCookieAvatar(
    isTyping: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 84.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val t = telemetry
    val reduceMotion = BetaThemeTokens.reduceMotion
    val cookiePolygon: RoundedPolygon = remember { MaterialShapes.Cookie9Sided }
    val cookiePath = remember { android.graphics.Path() }
    val cookieBounds = remember { FloatArray(4) }
    val rotState: State<Float> =
        if (reduceMotion || !isTyping) {
            remember { mutableFloatStateOf(0f) }
        } else {
            val inf = rememberInfiniteTransition(label = "cookieSpin")
            inf.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec =
                    infiniteRepeatable(
                        animation = tween(durationMillis = 7000, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart,
                    ),
                label = "cookieAngle",
            )
        }
    val cookieColor = t.accent.copy(alpha = if (isTyping) 0.42f else 0.24f)

    Box(
        modifier =
            modifier.size(size).drawBehind {
                cookiePolygon.toPath(cookiePath)
                cookiePolygon.calculateBounds(cookieBounds)
                val bw = (cookieBounds[2] - cookieBounds[0]).coerceAtLeast(0.01f)
                val bh = (cookieBounds[3] - cookieBounds[1]).coerceAtLeast(0.01f)
                val cx = (cookieBounds[0] + cookieBounds[2]) * 0.5f
                val cy = (cookieBounds[1] + cookieBounds[3]) * 0.5f
                val scale = (minOf(this.size.width, this.size.height) * 0.98f) / maxOf(bw, bh)
                val composePath = cookiePath.asComposePath()
                withTransform({
                    translate(left = this@drawBehind.size.width * 0.5f, top = this@drawBehind.size.height * 0.5f)
                    rotate(degrees = rotState.value, pivot = Offset.Zero)
                    scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
                    translate(left = -cx, top = -cy)
                }) {
                    drawPath(composePath, color = cookieColor)
                }
            },
        contentAlignment = Alignment.Center,
        content = content,
    )
}

// ---------------------------------------------------------------------------
// Drifting Sakura/Milk Flower Petals Particle Canvas (for Welcome Screen)
// ---------------------------------------------------------------------------

private data class PetalSpec(
    val xFrac: Float,
    val yOffset: Float,
    val speed: Float,
    val radiusDp: Float,
    val swayAmpDp: Float,
    val phase: Float,
    val alpha: Float,
    val colorIndex: Int,
)

@Composable
fun BetaFloatingPetalsCanvas(modifier: Modifier = Modifier) {
    val t = telemetry
    val reduceMotion = BetaThemeTokens.reduceMotion
    val petals = remember {
        val rng = Random(2026)
        List(16) {
            PetalSpec(
                xFrac = rng.nextFloat(),
                yOffset = rng.nextFloat(),
                speed = 0.7f + rng.nextFloat() * 0.65f,
                radiusDp = 3.5f + rng.nextFloat() * 4.5f,
                swayAmpDp = 10f + rng.nextFloat() * 14f,
                phase = rng.nextFloat() * (2f * PI.toFloat()),
                alpha = 0.24f + rng.nextFloat() * 0.30f,
                colorIndex = rng.nextInt(3),
            )
        }
    }
    val driftState: State<Float> =
        if (reduceMotion) {
            remember { mutableFloatStateOf(0.25f) }
        } else {
            val inf = rememberInfiniteTransition(label = "petals")
            inf.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec =
                    infiniteRepeatable(
                        animation = tween(durationMillis = 15000, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart,
                    ),
                label = "petalPhase",
            )
        }
    val palette = remember(t.dark) {
        if (t.dark) {
            listOf(Color(0xFFFF9EC4), Color(0xFFD6C2FF), Color(0xFFAAD8FF))
        } else {
            listOf(Color(0xFFFFB2D0), Color(0xFFD8C2FF), Color(0xFFFFFFFF))
        }
    }
    val petalPath = remember { Path() }

    Canvas(modifier = modifier) {
        val p = driftState.value
        val w = size.width
        val h = size.height
        for (spec in petals) {
            val yFrac = (spec.yOffset + p * spec.speed) % 1f
            val y = yFrac * (h + 24.dp.toPx()) - 12.dp.toPx()
            val sway = sin(p * 2f * PI.toFloat() * 2f + spec.phase) * spec.swayAmpDp.dp.toPx()
            val x = spec.xFrac * w + sway
            val r = spec.radiusDp.dp.toPx()
            val rotDeg = (p * 360f * spec.speed + spec.phase * 40f) % 360f
            val baseCol = palette[spec.colorIndex]
            petalPath.reset()
            petalPath.moveTo(0f, -r)
            petalPath.cubicTo(r * 0.9f, -r * 0.4f, r * 0.85f, r * 0.7f, 0f, r)
            petalPath.cubicTo(-r * 0.85f, r * 0.7f, -r * 0.9f, -r * 0.4f, 0f, -r)
            petalPath.close()
            withTransform({
                translate(left = x, top = y)
                rotate(degrees = rotDeg, pivot = Offset.Zero)
            }) {
                drawPath(path = petalPath, color = baseCol.copy(alpha = spec.alpha))
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Konfetti Celebration Overlay (Heart, Star, Paw DrawableShapes in Pink/Blue/Lavender)
// ---------------------------------------------------------------------------

@Composable
fun BetaKonfettiOverlay(
    burstKey: Int,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = BetaThemeTokens.reduceMotion
    if (burstKey <= 0 || reduceMotion) return
    val context = LocalContext.current
    val shapes =
        remember(context) {
            listOf(R.drawable.confetti_heart, R.drawable.confetti_star, R.drawable.confetti_paw)
                .mapNotNull { id ->
                    ContextCompat.getDrawable(context, id)?.mutate()?.let { drawable ->
                        ImageUtil.loadDrawable(drawable, tint = true, applyAlpha = true)
                    }
                }
                .ifEmpty { listOf(Shape.Circle) }
        }
    val party =
        remember(burstKey, shapes) {
            listOf(
                Party(
                    speed = 8f,
                    maxSpeed = 28f,
                    damping = 0.9f,
                    spread = 360,
                    colors =
                        listOf(
                            0xFFFF6FA5.toInt(), // Strawberry pink
                            0xFFFF9EC4.toInt(), // Soft pink
                            0xFF8CCBFF.toInt(), // Baby blue
                            0xFFD6EEFF.toInt(), // Pale baby blue
                            0xFFC3A6FF.toInt(), // Lavender
                            0xFFE9DEFF.toInt(), // Soft lavender
                        ),
                    shapes = shapes,
                    position = Position.Relative(0.5, 0.25),
                    emitter = Emitter(duration = 1200, TimeUnit.MILLISECONDS).max(60),
                )
            )
        }
    androidx.compose.runtime.key(burstKey) {
        KonfettiView(
            modifier = modifier,
            parties = party,
        )
    }
}
