package app.beta

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.beta.ui.components.BetaBannerTone
import app.beta.ui.components.BetaCard
import app.beta.ui.components.BetaIconButton
import app.beta.ui.components.BetaSegmentedControl
import app.beta.ui.components.BetaSnackbarBanner
import app.beta.ui.motion.BetaMotionDuration
import app.beta.ui.motion.BetaMotionEasing
import app.beta.ui.motion.BetaMotionSpec
import app.beta.ui.motion.pressScale
import app.beta.ui.theme.BetaDarkFallbackPalette
import app.beta.ui.theme.BetaLightFallbackPalette
import app.beta.ui.theme.BetaRadius
import app.beta.ui.theme.BetaShapeTokens
import app.beta.ui.theme.BetaSpacing
import app.beta.ui.theme.BetaThemeTokens
import app.beta.ui.theme.BetaTouchTarget
import app.beta.ui.theme.CatEarPillShape
import app.beta.ui.theme.premiumCard
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeChild
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.innerShadow
import androidx.compose.ui.unit.IntOffset

@Immutable
data class TelemetryPalette(
    val dark: Boolean,
    val bg: Color,
    val surface: Color,
    val surfaceRaised: Color,
    val glass: Color,
    val border: Color,
    val borderSubtle: Color,
    val ink: Color,
    val muted: Color,
    val accent: Color,
    val accentSoft: Color,
    val lime: Color,
    val limeSoft: Color,
    val amber: Color,
    val amberSoft: Color,
    val onAccent: Color,
    val onLime: Color,
)

val DarkTelemetry: TelemetryPalette get() = BetaDarkFallbackPalette

val LightTelemetry: TelemetryPalette get() = BetaLightFallbackPalette

val LocalTelemetry = staticCompositionLocalOf { BetaDarkFallbackPalette }

val telemetry: TelemetryPalette
    @Composable get() = LocalTelemetry.current

@Composable
fun TelemetryCard(
    modifier: Modifier = Modifier,
    accentBorder: Color? = null,
    containerColor: Color? = null,
    padding: PaddingValues = PaddingValues(BetaSpacing.md),
    content: @Composable ColumnScope.() -> Unit,
) {
    BetaCard(
        modifier = modifier,
        accentBorder = accentBorder,
        containerColor = containerColor,
        padding = padding,
        content = content,
    )
}

@Composable
fun GlassIconButton(
    onClick: () -> Unit,
    description: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    BetaIconButton(
        onClick = onClick,
        contentDescription = description,
        modifier = modifier,
        content = content,
    )
}

@Composable
fun LiveBadge(
    label: String,
    active: Boolean = true,
    color: Color = telemetry.accent,
    modifier: Modifier = Modifier,
) {
    val t = telemetry
    val reduceMotion = BetaThemeTokens.reduceMotion
    val pulseState: State<Float> =
        if (!active || reduceMotion) {
            remember { mutableFloatStateOf(1f) }
        } else {
            val transition = rememberInfiniteTransition(label = "livePulse")
            transition.animateFloat(
                initialValue = 0.35f,
                targetValue = 1f,
                animationSpec =
                    infiniteRepeatable(
                        animation = tween(900, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse,
                    ),
                label = "dotAlpha",
            )
        }
    val badgeShape = RoundedCornerShape(BetaRadius.sm)
    val labelColor =
        if (!active) t.muted
        else if (color == t.accent) BetaThemeTokens.semantic.accentText
        else color
    Row(
        modifier =
            modifier
                .clip(badgeShape)
                .background(if (active) color.copy(alpha = 0.16f) else t.surfaceRaised)
                .border(
                    1.dp,
                    if (active) color.copy(alpha = 0.42f) else t.border,
                    badgeShape,
                )
                .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            Modifier.size(7.dp)
                .graphicsLayer { alpha = if (active) pulseState.value else 1f }
                .clip(CircleShape)
                .background(if (active) color else t.muted)
        )
        Text(
            label,
            color = labelColor,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun TelemetryStat(
    label: String,
    value: String,
    unit: String = "",
    modifier: Modifier = Modifier,
    valueColor: Color = telemetry.ink,
    large: Boolean = false,
) {
    val t = telemetry
    val reduceMotion = BetaThemeTokens.reduceMotion
    val compact =
        LocalDensity.current.fontScale >= 1.5f ||
            androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp <= 380
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            label,
            color = t.muted,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            AnimatedContent(
                targetState = value,
                transitionSpec = {
                    if (reduceMotion) {
                        fadeIn(tween(BetaMotionDuration.reducedFade)) togetherWith
                            fadeOut(tween(BetaMotionDuration.reducedFade))
                    } else {
                        (fadeIn(
                            tween(
                                BetaMotionDuration.short,
                                easing = BetaMotionEasing.EmphasizedEnter,
                            )
                        ) +
                            slideInVertically(
                                tween(
                                    BetaMotionDuration.medium,
                                    easing = BetaMotionEasing.EmphasizedEnter,
                                )
                            ) { it / 4 }) togetherWith
                            (fadeOut(
                                tween(
                                    BetaMotionDuration.short,
                                    easing = BetaMotionEasing.EmphasizedExit,
                                )
                            ) +
                                slideOutVertically(
                                    tween(
                                        BetaMotionDuration.short,
                                        easing = BetaMotionEasing.EmphasizedExit,
                                    )
                                ) { -it / 4 })
                    }
                },
                label = "statValue",
            ) { v ->
                Text(
                    v,
                    color = valueColor,
                    fontSize =
                        when {
                            large && compact -> 26.sp
                            large -> 34.sp
                            compact -> 18.sp
                            else -> 22.sp
                        },
                    lineHeight =
                        when {
                            large && compact -> 38.sp
                            large -> 48.sp
                            compact -> 27.sp
                            else -> 33.sp
                        },
                    fontWeight = FontWeight.Bold,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (unit.isNotBlank()) {
                Text(
                    unit,
                    color = t.muted,
                    fontSize = if (large) 14.sp else 12.sp,
                    lineHeight = if (large) 22.sp else 19.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(bottom = if (large) 6.dp else 4.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun TelemetrySegmented(
    labels: List<String>,
    selected: String,
    modifier: Modifier = Modifier,
    onSelect: (String) -> Unit,
) {
    BetaSegmentedControl(
        labels = labels,
        selected = selected,
        modifier = modifier,
        onSelect = onSelect,
    )
}

@Composable
fun BetaHeroCard(
    page: String,
    slot: Int,
    badge: String,
    title: String,
    subtitle: String = "",
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    onPortraitClick: () -> Unit,
    accentColor: Color = telemetry.accent,
    modifier: Modifier = Modifier,
    footer: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val t = telemetry
    val shape = BetaShapeTokens.card
    val largeFont = LocalDensity.current.fontScale >= 1.5f
    val cardBg =
        if (t.dark)
            Brush.linearGradient(
                colors = listOf(t.surfaceRaised, t.surface),
                start = Offset(0f, 0f),
                end = Offset(900f, 600f),
            )
        else
            Brush.linearGradient(
                colors = listOf(t.surface, t.surfaceRaised.copy(alpha = 0.65f)),
                start = Offset(0f, 0f),
                end = Offset(900f, 600f),
            )
    Column(
        modifier =
            modifier.fillMaxWidth()
                .premiumCard(
                    shape = shape,
                    elevationLevel = BetaThemeTokens.elevation.level2,
                    containerBrush = cardBg,
                )
    ) {
        Box(modifier = Modifier.fillMaxWidth().heightIn(min = if (largeFont) 148.dp else 180.dp)) {
            Canvas(Modifier.matchParentSize()) {
                drawRect(
                    brush =
                        Brush.radialGradient(
                            colors =
                                listOf(
                                    accentColor.copy(alpha = if (t.dark) 0.24f else 0.14f),
                                    Color.Transparent,
                                ),
                            center = Offset(size.width * 0.78f, size.height * 0.48f),
                            radius = size.width * 0.55f,
                        )
                )
                drawLine(
                    color = t.border.copy(alpha = 0.45f),
                    start = Offset(16.dp.toPx(), size.height - 1.dp.toPx()),
                    end = Offset(size.width - 16.dp.toPx(), size.height - 1.dp.toPx()),
                    strokeWidth = 0.75.dp.toPx(),
                )
            }

            Box(
                modifier =
                    Modifier.align(Alignment.BottomEnd)
                        .padding(end = 6.dp)
                        .width(if (largeFont) 92.dp else 142.dp)
                        .aspectRatio(0.9f),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Avatar(page, slot, if (largeFont) 92 else 142, onPortraitClick)
                Box(
                    Modifier.fillMaxWidth()
                        .height(48.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Transparent,
                                    t.surface.copy(alpha = 0.88f),
                                )
                            )
                        )
                )
            }

            Column(
                modifier =
                    Modifier.fillMaxWidth(if (largeFont) 0.72f else 0.63f)
                        .align(Alignment.CenterStart)
                        .padding(
                            start = BetaSpacing.md,
                            top = BetaSpacing.md,
                            bottom = BetaSpacing.md,
                            end = BetaSpacing.xs,
                        ),
                verticalArrangement = Arrangement.spacedBy(BetaSpacing.xs),
            ) {
                LiveBadge(badge, active = true, color = accentColor)
                Text(
                    title,
                    color = t.ink,
                    style =
                        if (largeFont) MaterialTheme.typography.titleMedium
                        else MaterialTheme.typography.headlineSmall,
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        subtitle,
                        color = t.muted,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                if (actionLabel != null && onAction != null) {
                    Spacer(Modifier.height(BetaSpacing.xxs))
                    val pillShape = BetaShapeTokens.chip
                    val ctaSource = remember { MutableInteractionSource() }
                    Row(
                        modifier =
                            Modifier.heightIn(min = BetaTouchTarget.min)
                                .pressScale(ctaSource, pressedScale = 0.96f)
                                .clip(pillShape)
                                .background(t.glass, pillShape)
                                .border(0.75.dp, t.border, pillShape)
                                .clickable(
                                    interactionSource = ctaSource,
                                    indication = null,
                                    onClick = onAction,
                                )
                                .padding(horizontal = BetaSpacing.md, vertical = BetaSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            actionLabel,
                            color = t.ink,
                            style = MaterialTheme.typography.labelMedium,
                        )
                        Text(
                            "→",
                            color = BetaThemeTokens.semantic.accentText,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }
            }
        }
        if (footer != null) {
            Column(
                modifier =
                    Modifier.fillMaxWidth()
                        .background(if (t.dark) t.bg.copy(alpha = 0.55f) else t.surfaceRaised.copy(alpha = 0.45f))
                        .padding(horizontal = BetaSpacing.md, vertical = BetaSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(BetaSpacing.sm),
                content = footer,
            )
        }
    }
}

@Composable
fun TelemetryStatusBanner(
    status: String,
    canUndo: Boolean,
    page: String,
    slot: Int,
    revision: Long,
    onUndo: () -> Unit,
    onDismiss: () -> Unit,
    closeIcon: ImageVector,
) {
    val tone =
        when {
            canUndo -> BetaBannerTone.Success
            status.contains("ไม่ได้") ||
                status.contains("ไม่สำเร็จ") ||
                status.contains("ไม่ถูกต้อง") ||
                status.contains("ไม่พบ") ||
                status.contains("ตรวจ") ||
                status.contains("เกินโควตา") ||
                status.contains("หมดอายุ") ||
                status.contains("ไม่มี") -> BetaBannerTone.Error
            else -> BetaBannerTone.Info
        }
    BetaSnackbarBanner(
        message = status,
        canUndo = canUndo,
        page = page,
        slot = slot,
        revision = revision,
        onUndo = onUndo,
        onDismiss = onDismiss,
        tone = tone,
        closeIcon = closeIcon,
    )
}

@Composable
fun WorkoutCircuitTrack(
    stations: List<String>,
    completed: List<Boolean>,
    activeIndex: Int,
    modifier: Modifier = Modifier,
) {
    val t = telemetry
    val reduceMotion = BetaThemeTokens.reduceMotion
    val doneCount = completed.count { it }
    val targetFraction =
        when {
            stations.size <= 1 -> if (doneCount > 0) 1f else 0f
            doneCount >= stations.size -> 1f
            doneCount == 0 -> 0f
            else -> (activeIndex.coerceIn(0, stations.lastIndex).toFloat() / stations.lastIndex.toFloat())
        }
    val animatedProgressState =
        animateFloatAsState(
            targetValue = targetFraction,
            animationSpec = BetaMotionSpec.smoothSpring(reduceMotion),
            label = "trackProgress",
        )
    val haloScaleState: State<Float>
    val haloAlphaState: State<Float>
    if (reduceMotion) {
        haloScaleState = remember { mutableFloatStateOf(1.25f) }
        haloAlphaState = remember { mutableFloatStateOf(0.25f) }
    } else {
        val pulseTransition = rememberInfiniteTransition(label = "nodePulse")
        haloScaleState =
            pulseTransition.animateFloat(
                initialValue = 1f,
                targetValue = 1.9f,
                animationSpec =
                    infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Restart),
                label = "haloScale",
            )
        haloAlphaState =
            pulseTransition.animateFloat(
                initialValue = 0.55f,
                targetValue = 0f,
                animationSpec =
                    infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Restart),
                label = "haloAlpha",
            )
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier =
                Modifier.fillMaxWidth()
                    .height(142.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (t.dark) t.bg else t.surfaceRaised)
                    .border(1.dp, t.borderSubtle, RoundedCornerShape(14.dp))
                    .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val cy = h * 0.52f
                val animatedProgress = animatedProgressState.value
                val haloScale = haloScaleState.value
                val haloAlpha = haloAlphaState.value

                // Subtle telemetry crosshair grid
                val gridColor = t.border.copy(alpha = if (t.dark) 0.28f else 0.45f)
                for (i in 1..3) {
                    val x = w * i / 4f
                    drawLine(gridColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1.dp.toPx())
                }
                drawLine(gridColor, Offset(0f, cy), Offset(w, cy), strokeWidth = 1.dp.toPx())

                // Motorsport S-curve circuit path
                val count = stations.size.coerceAtLeast(2)
                val pts =
                    List(count) { idx ->
                        val frac = idx.toFloat() / (count - 1).toFloat()
                        val x = w * (0.08f + frac * 0.84f)
                        val wave = sin(frac * PI * 2.0).toFloat()
                        val y = cy - wave * (h * 0.28f)
                        Offset(x, y)
                    }

                val fullPath = Path().apply {
                    moveTo(pts.first().x, pts.first().y)
                    for (i in 0 until pts.lastIndex) {
                        val p0 = pts[i]
                        val p1 = pts[i + 1]
                        val midX = (p0.x + p1.x) / 2f
                        cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                    }
                }

                // Base racing line
                drawPath(
                    path = fullPath,
                    color = t.muted.copy(alpha = 0.35f),
                    style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round),
                )
                drawPath(
                    path = fullPath,
                    color = t.ink.copy(alpha = if (t.dark) 0.55f else 0.25f),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                )

                // Active / completed telemetry segments
                if (animatedProgress > 0f) {
                    val measure = PathMeasure()
                    measure.setPath(fullPath, false)
                    val activePath = Path()
                    measure.getSegment(0f, measure.length * animatedProgress, activePath, true)
                    drawPath(
                        path = activePath,
                        color = t.accent.copy(alpha = 0.32f),
                        style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round),
                    )
                    drawPath(
                        path = activePath,
                        color = t.accent,
                        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
                    )
                }

                // Station nodes
                pts.forEachIndexed { idx, pt ->
                    val isDone = completed.getOrNull(idx) == true
                    val isActive = idx == activeIndex && !isDone
                    if (isActive) {
                        drawCircle(
                            color = t.accent.copy(alpha = haloAlpha),
                            radius = 12.dp.toPx() * haloScale,
                            center = pt,
                        )
                    }
                    val fill =
                        when {
                            isDone -> t.lime
                            isActive -> t.accent
                            else -> t.surfaceRaised
                        }
                    val stroke =
                        when {
                            isDone -> t.lime
                            isActive -> t.ink
                            else -> t.muted
                        }
                    drawCircle(color = fill, radius = 9.dp.toPx(), center = pt)
                    drawCircle(
                        color = stroke,
                        radius = 9.dp.toPx(),
                        center = pt,
                        style = Stroke(width = 2.dp.toPx()),
                    )
                    if (isDone) {
                        drawCircle(color = t.onLime, radius = 3.dp.toPx(), center = pt)
                    }
                }
            }

            // Corner telemetry captions
            Row(
                modifier = Modifier.fillMaxWidth().align(Alignment.TopStart),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "SESSION TRACK",
                    color = t.muted,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "$doneCount / ${stations.size} SECTORS",
                    color = if (doneCount == stations.size && stations.isNotEmpty()) t.lime else t.ink,
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    maxLines = 1,
                )
            }
            if (activeIndex in stations.indices) {
                Row(
                    modifier = Modifier.align(Alignment.BottomStart),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        "S${activeIndex + 1}",
                        color = t.accent,
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        maxLines = 1,
                    )
                    Text(
                        stations[activeIndex],
                        color = t.ink,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TelemetryBottomBar(
    roots: List<String>,
    active: String,
    labels: List<String>,
    onSelect: (String) -> Unit,
    hazeState: HazeState? = null,
    modifier: Modifier = Modifier,
) {
    if (roots.isEmpty()) return
    val t = telemetry
    val sem = BetaThemeTokens.semantic
    val elev = BetaThemeTokens.elevation.level3
    val reduceMotion = BetaThemeTokens.reduceMotion
    val density = LocalDensity.current
    val activeIdx = roots.indexOf(active).coerceAtLeast(0)
    val liftPx = with(density) { 2.5.dp.toPx() }
    val capsuleShape = BetaShapeTokens.floatingBar
    val pillShape = BetaShapeTokens.chip

    val blurModifier =
        if (hazeState != null) {
            Modifier.hazeChild(
                state = hazeState,
                style =
                    HazeStyle(
                        backgroundColor = t.surface,
                        tint = HazeTint(t.surface.copy(alpha = if (t.dark) 0.64f else 0.72f)),
                        blurRadius = 22.dp,
                        noiseFactor = 0.03f,
                    ),
            )
        } else {
            Modifier.background(t.surface.copy(alpha = if (t.dark) 0.88f else 0.92f), capsuleShape)
        }

    val borderBrush =
        if (t.dark) {
            Brush.verticalGradient(
                listOf(
                    sem.peachGlow.copy(alpha = 0.28f),
                    t.border.copy(alpha = 0.55f),
                )
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.92f),
                    t.border.copy(alpha = 0.75f),
                )
            )
        }

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        BoxWithConstraints(
            modifier =
                Modifier.fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .dropShadow(capsuleShape) {
                        radius = if (t.dark) (elev.blurRadius * 1.1f).toPx() else elev.blurRadius.toPx()
                        spread = if (t.dark) 0.5.dp.toPx() else 0f
                        offset = if (t.dark) Offset.Zero else Offset(0f, elev.offsetY.toPx())
                        color = if (t.dark) sem.peachGlow else sem.shadowTint
                        alpha = if (t.dark) elev.darkGlowAlpha else elev.lightAlpha
                    }
                    .clip(capsuleShape)
                    .then(blurModifier)
                    .innerShadow(capsuleShape) {
                        radius = 2.dp.toPx()
                        offset = Offset(0f, 1.dp.toPx())
                        color = sem.innerHighlight
                        alpha = if (t.dark) 0.14f else 0.80f
                    }
                    .border(0.75.dp, borderBrush, capsuleShape)
                    .padding(horizontal = 6.dp, vertical = 6.dp)
        ) {
            val slotWidth = maxWidth / roots.size
            val slotWidthPx = with(density) { slotWidth.toPx() }
            val indicatorOffsetPx =
                animateFloatAsState(
                    targetValue = slotWidthPx * activeIdx,
                    animationSpec = BetaMotionSpec.defaultSpatial(reduceMotion),
                    label = "floatingNavPillX",
                )

            val catEarPillShape = remember { CatEarPillShape(earHeight = 6.dp, earWidth = 11.dp) }
            // Gliding cat-ear frosted pill indicator behind the active tab
            Box(
                modifier =
                    Modifier.offset {
                            IntOffset(indicatorOffsetPx.value.roundToInt(), (-3).dp.roundToPx())
                        }
                        .width(slotWidth)
                        .height(60.dp)
                        .clip(catEarPillShape)
                        .background(t.accentSoft, catEarPillShape)
                        .border(1.dp, t.accent.copy(alpha = 0.48f), catEarPillShape)
            )

            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                roots.forEachIndexed { idx, key ->
                    val isSelected = active == key
                    val source = remember(key) { MutableInteractionSource() }
                    val tintState =
                        animateColorAsState(
                            targetValue = if (isSelected) t.accent else t.muted,
                            animationSpec = BetaMotionSpec.fastEffects(reduceMotion),
                            label = "navTint",
                        )
                    // Expressive icon bounce when selected
                    val bounceScale = remember(key) { Animatable(if (isSelected) 1.05f else 1f) }
                    val bounceSpec = BetaMotionSpec.fastSpatial<Float>(reduceMotion)
                    val settleSpec = BetaMotionSpec.defaultSpatial<Float>(reduceMotion)
                    LaunchedEffect(isSelected, reduceMotion) {
                        if (reduceMotion) {
                            bounceScale.snapTo(1f)
                        } else if (isSelected) {
                            bounceScale.animateTo(1.20f, bounceSpec)
                            bounceScale.animateTo(1.06f, settleSpec)
                        } else {
                            bounceScale.animateTo(1f, settleSpec)
                        }
                    }
                    val iconLiftState =
                        animateFloatAsState(
                            targetValue = if (isSelected && !reduceMotion) -liftPx else 0f,
                            animationSpec = BetaMotionSpec.fastSpatial(reduceMotion),
                            label = "navIconLift",
                        )
                    Column(
                        modifier =
                            Modifier.weight(1f)
                                .heightIn(min = BetaTouchTarget.min)
                                .pressScale(source, pressedScale = 0.96f)
                                .clip(pillShape)
                                .clickable(
                                    interactionSource = source,
                                    indication = null,
                                    onClick = { onSelect(key) },
                                )
                                .semantics {
                                    role = Role.Tab
                                    selected = isSelected
                                }
                                .padding(horizontal = 4.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Box(
                            modifier =
                                Modifier.graphicsLayer {
                                    val s = bounceScale.value
                                    scaleX = s
                                    scaleY = s
                                    translationY = iconLiftState.value
                                }
                        ) {
                            NavVectorIcon(key, { tintState.value }, Modifier.size(21.dp))
                        }
                        Text(
                            labels[idx],
                            color = if (isSelected) t.ink else t.muted,
                            style =
                                MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NavVectorIcon(route: String, tint: Color, modifier: Modifier = Modifier) {
    NavVectorIcon(route, tintProvider = { tint }, modifier = modifier)
}

@Composable
fun NavVectorIcon(route: String, tintProvider: () -> Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val tint = tintProvider()
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (route) {
            "today" -> {
                val p = Path().apply {
                    moveTo(w * 0.16f, h * 0.46f)
                    lineTo(w * 0.50f, h * 0.16f)
                    lineTo(w * 0.84f, h * 0.46f)
                    moveTo(w * 0.25f, h * 0.42f)
                    lineTo(w * 0.25f, h * 0.84f)
                    lineTo(w * 0.75f, h * 0.84f)
                    lineTo(w * 0.75f, h * 0.42f)
                }
                drawPath(p, tint, style = stroke)
                drawLine(tint, Offset(w * 0.44f, h * 0.84f), Offset(w * 0.44f, h * 0.62f), stroke.width)
                drawLine(tint, Offset(w * 0.56f, h * 0.84f), Offset(w * 0.56f, h * 0.62f), stroke.width)
            }
            "plan" -> {
                drawRoundRect(
                    tint,
                    topLeft = Offset(w * 0.16f, h * 0.24f),
                    size = Size(w * 0.68f, h * 0.60f),
                    cornerRadius = CornerRadius(3.dp.toPx()),
                    style = stroke,
                )
                drawLine(tint, Offset(w * 0.16f, h * 0.43f), Offset(w * 0.84f, h * 0.43f), stroke.width)
                drawLine(tint, Offset(w * 0.34f, h * 0.14f), Offset(w * 0.34f, h * 0.30f), stroke.width)
                drawLine(tint, Offset(w * 0.66f, h * 0.14f), Offset(w * 0.66f, h * 0.30f), stroke.width)
                drawCircle(tint, radius = 1.8.dp.toPx(), center = Offset(w * 0.38f, h * 0.62f))
                drawCircle(tint, radius = 1.8.dp.toPx(), center = Offset(w * 0.62f, h * 0.62f))
            }
            "care" -> {
                // Telemetry heartbeat / pulse icon
                val p = Path().apply {
                    moveTo(w * 0.12f, h * 0.54f)
                    lineTo(w * 0.30f, h * 0.54f)
                    lineTo(w * 0.40f, h * 0.24f)
                    lineTo(w * 0.56f, h * 0.78f)
                    lineTo(w * 0.68f, h * 0.44f)
                    lineTo(w * 0.76f, h * 0.54f)
                    lineTo(w * 0.88f, h * 0.54f)
                }
                drawPath(p, tint, style = stroke)
            }
            else -> {
                // Proper wallet icon for "การเงิน" (replaces ShoppingCart!)
                drawRoundRect(
                    tint,
                    topLeft = Offset(w * 0.14f, h * 0.24f),
                    size = Size(w * 0.72f, h * 0.54f),
                    cornerRadius = CornerRadius(3.5.dp.toPx()),
                    style = stroke,
                )
                drawRoundRect(
                    tint,
                    topLeft = Offset(w * 0.58f, h * 0.43f),
                    size = Size(w * 0.28f, h * 0.18f),
                    cornerRadius = CornerRadius(2.dp.toPx()),
                    style = stroke,
                )
                drawCircle(tint, radius = 1.5.dp.toPx(), center = Offset(w * 0.69f, h * 0.52f))
            }
        }
    }
}

@Composable
fun CircularTelemetryTimer(
    fraction: Float,
    timeText: String,
    subtitle: String,
    accent: Color = telemetry.accent,
    modifier: Modifier = Modifier,
) {
    val t = telemetry
    val reduceMotion = BetaThemeTokens.reduceMotion
    val fontScale = LocalDensity.current.fontScale
    val timerFontSp = (44f / fontScale.coerceAtLeast(1f).coerceAtMost(1.85f)).coerceAtLeast(24f).sp
    val smoothFractionState =
        animateFloatAsState(
            targetValue = fraction.coerceIn(0f, 1f),
            animationSpec = BetaMotionSpec.enterTween(reduceMotion, 220),
            label = "ringProgress",
        )
    Box(modifier = modifier.size(210.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val smoothFraction = smoothFractionState.value
            val strokeW = 10.dp.toPx()
            val inset = strokeW / 2f + 6.dp.toPx()
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            val topLeft = Offset(inset, inset)

            // Subtle telemetry tick marks around outer ring
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerR = size.minDimension / 2f
            for (i in 0 until 36) {
                val angle = (i * 10.0 - 90.0) * PI / 180.0
                val inner = outerR - if (i % 3 == 0) 6.dp.toPx() else 3.dp.toPx()
                val sx = center.x + (inner * cos(angle)).toFloat()
                val sy = center.y + (inner * sin(angle)).toFloat()
                val ex = center.x + (outerR * cos(angle)).toFloat()
                val ey = center.y + (outerR * sin(angle)).toFloat()
                drawLine(
                    t.border.copy(alpha = if (i % 3 == 0) 0.75f else 0.35f),
                    Offset(sx, sy),
                    Offset(ex, ey),
                    strokeWidth = 1.2.dp.toPx(),
                )
            }

            drawArc(
                color = t.surfaceRaised,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Round),
            )
            drawArc(
                color = accent.copy(alpha = 0.25f),
                startAngle = -90f,
                sweepAngle = 360f * smoothFraction,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeW + 6.dp.toPx(), cap = StrokeCap.Round),
            )
            drawArc(
                color = accent,
                startAngle = -90f,
                sweepAngle = 360f * smoothFraction,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Round),
            )
        }
        Column(
            modifier = Modifier.padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                timeText,
                color = t.ink,
                fontSize = timerFontSp,
                lineHeight = timerFontSp * 1.15f,
                fontWeight = FontWeight.Bold,
                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                maxLines = 1,
                softWrap = false,
            )
            Text(
                subtitle,
                color = t.muted,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
