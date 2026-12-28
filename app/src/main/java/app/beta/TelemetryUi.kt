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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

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

val DarkTelemetry =
    TelemetryPalette(
        dark = true,
        bg = Color(0xFF0C0E12),
        surface = Color(0xFF151820),
        surfaceRaised = Color(0xFF1D222D),
        glass = Color(0xD91E232E),
        border = Color(0xFF2B3140),
        borderSubtle = Color(0xFF1E232E),
        ink = Color(0xFFF4F6FA),
        muted = Color(0xFF939DB0),
        accent = Color(0xFFFF3B1D),
        accentSoft = Color(0x2EFF3B1D),
        lime = Color(0xFFC6FF33),
        limeSoft = Color(0x26C6FF33),
        amber = Color(0xFFFFB020),
        amberSoft = Color(0x29FFB020),
        onAccent = Color(0xFFFFFFFF),
        onLime = Color(0xFF0C0E12),
    )

val LightTelemetry =
    TelemetryPalette(
        dark = false,
        bg = Color(0xFFF3F4F7),
        surface = Color(0xFFFFFFFF),
        surfaceRaised = Color(0xFFEAEDF3),
        glass = Color(0xEBFFFFFF),
        border = Color(0xFFD5DBE6),
        borderSubtle = Color(0xFFE5E9F0),
        ink = Color(0xFF11151E),
        muted = Color(0xFF596377),
        accent = Color(0xFFD92B11),
        accentSoft = Color(0x1FD92B11),
        lime = Color(0xFF19873C),
        limeSoft = Color(0x1F19873C),
        amber = Color(0xFFB86E00),
        amberSoft = Color(0x22B86E00),
        onAccent = Color(0xFFFFFFFF),
        onLime = Color(0xFFFFFFFF),
    )

val LocalTelemetry = staticCompositionLocalOf { DarkTelemetry }

val telemetry: TelemetryPalette
    @Composable get() = LocalTelemetry.current

@Composable
fun TelemetryCard(
    modifier: Modifier = Modifier,
    accentBorder: Color? = null,
    padding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val t = telemetry
    val shape = RoundedCornerShape(16.dp)
    val bgBrush =
        if (t.dark)
            Brush.verticalGradient(listOf(t.surfaceRaised.copy(alpha = 0.72f), t.surface))
        else Brush.verticalGradient(listOf(t.surface, t.surface))
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(shape)
                .background(bgBrush, shape)
                .border(1.dp, accentBorder ?: t.border, shape)
                .padding(padding),
        verticalArrangement = Arrangement.spacedBy(10.dp),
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
    val t = telemetry
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by
        animateFloatAsState(
            if (pressed) 0.93f else 1f,
            spring(dampingRatio = 0.65f, stiffness = 500f),
            label = "glassPress",
        )
    val shape = RoundedCornerShape(11.dp)
    Box(
        modifier =
            modifier
                .size(42.dp)
                .scale(scale)
                .clip(shape)
                .background(t.glass, shape)
                .border(1.dp, t.border, shape)
                .clickable(
                    interactionSource = source,
                    indication = null,
                    onClickLabel = description,
                    onClick = onClick,
                )
                .semantics {
                    contentDescription = description
                    role = Role.Button
                },
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides t.ink, content = content)
    }
}

@Composable
fun LiveBadge(
    label: String,
    active: Boolean = true,
    color: Color = telemetry.accent,
    modifier: Modifier = Modifier,
) {
    val t = telemetry
    val transition = rememberInfiniteTransition(label = "livePulse")
    val pulse by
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
    Row(
        modifier =
            modifier
                .clip(RoundedCornerShape(8.dp))
                .background(if (active) color.copy(alpha = 0.16f) else t.surfaceRaised)
                .border(
                    1.dp,
                    if (active) color.copy(alpha = 0.42f) else t.border,
                    RoundedCornerShape(8.dp),
                )
                .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            Modifier.size(7.dp)
                .clip(CircleShape)
                .background(if (active) color.copy(alpha = pulse) else t.muted)
        )
        Text(
            label,
            color = if (active) color else t.muted,
            fontSize = 11.sp,
            lineHeight = 15.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.7.sp,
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
    val compact = LocalDensity.current.fontScale >= 1.5f
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            label,
            color = t.muted,
            fontSize = 11.sp,
            lineHeight = 15.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp,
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
                    (fadeIn(tween(180)) + slideInVertically { it / 4 }) togetherWith
                        (fadeOut(tween(140)) + slideOutVertically { -it / 4 })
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
                            large && compact -> 30.sp
                            large -> 38.sp
                            compact -> 22.sp
                            else -> 26.sp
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
                    lineHeight = if (large) 20.sp else 17.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(bottom = if (large) 4.dp else 2.dp),
                    maxLines = 1,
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
    val t = telemetry
    val shape = RoundedCornerShape(12.dp)
    val compact = LocalDensity.current.fontScale >= 1.5f
    if (compact) {
        Choices(labels, selected, onSelect)
        return
    }
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(shape)
                .background(t.surfaceRaised, shape)
                .border(1.dp, t.borderSubtle, shape)
                .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        labels.forEach { label ->
            val isSelected = label == selected
            val bg by
                animateColorAsState(
                    if (isSelected) t.accent else Color.Transparent,
                    tween(180),
                    label = "segBg",
                )
            val fg by
                animateColorAsState(
                    if (isSelected) t.onAccent else t.muted,
                    tween(180),
                    label = "segFg",
                )
            Box(
                modifier =
                    Modifier.weight(1f)
                        .heightIn(min = 38.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(bg)
                        .clickable { onSelect(label) }
                        .padding(horizontal = 8.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    color = fg,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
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
    footer: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val t = telemetry
    val shape = RoundedCornerShape(20.dp)
    val largeFont = LocalDensity.current.fontScale >= 1.5f
    val cardBg =
        if (t.dark)
            Brush.linearGradient(
                colors = listOf(Color(0xFF1A1E28), Color(0xFF12151C), Color(0xFF191318)),
                start = Offset(0f, 0f),
                end = Offset(900f, 600f),
            )
        else
            Brush.linearGradient(
                colors = listOf(Color(0xFFFFFFFF), Color(0xFFF6F2EE)),
                start = Offset(0f, 0f),
                end = Offset(900f, 600f),
            )
    Column(
        modifier =
            Modifier.fillMaxWidth()
                .clip(shape)
                .background(cardBg, shape)
                .border(1.dp, t.border, shape)
    ) {
        Box(modifier = Modifier.fillMaxWidth().heightIn(min = if (largeFont) 140.dp else 172.dp)) {
            // Subtle racing telemetry radial glow behind Beta's portrait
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
                // Crisp subtle telemetry grid line
                drawLine(
                    color = t.border.copy(alpha = 0.45f),
                    start = Offset(16.dp.toPx(), size.height - 1.dp.toPx()),
                    end = Offset(size.width - 16.dp.toPx(), size.height - 1.dp.toPx()),
                    strokeWidth = 1.dp.toPx(),
                )
            }

            // Beta portrait blended smoothly on the right (Style B)
            Box(
                modifier =
                    Modifier.align(Alignment.BottomEnd)
                        .padding(end = 6.dp)
                        .width(if (largeFont) 92.dp else 142.dp)
                        .aspectRatio(0.9f),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Avatar(page, slot, if (largeFont) 92 else 142, onPortraitClick)
                // Bottom gradient vignette blending Beta into the card surface like a driver card
                Box(
                    Modifier.fillMaxWidth()
                        .height(48.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Transparent,
                                    (if (t.dark) Color(0xFF14171F) else Color(0xFFF8F5F2))
                                        .copy(alpha = 0.88f),
                                )
                            )
                        )
                )
            }

            // Left content column
            Column(
                modifier =
                    Modifier.fillMaxWidth(if (largeFont) 0.72f else 0.63f)
                        .align(Alignment.CenterStart)
                        .padding(start = 16.dp, top = 16.dp, bottom = 16.dp, end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LiveBadge(badge, active = true, color = accentColor)
                Text(
                    title,
                    color = t.ink,
                    fontSize = if (largeFont) 18.sp else 21.sp,
                    lineHeight = if (largeFont) 25.sp else 29.sp,
                    fontWeight = FontWeight.Bold,
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        subtitle,
                        color = t.muted,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                    )
                }
                if (actionLabel != null && onAction != null) {
                    Spacer(Modifier.height(2.dp))
                    Row(
                        modifier =
                            Modifier.clip(RoundedCornerShape(10.dp))
                                .background(t.glass)
                                .border(1.dp, t.border, RoundedCornerShape(10.dp))
                                .clickable(onClick = onAction)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            actionLabel,
                            color = t.ink,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text("→", color = accentColor, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        if (footer != null) {
            Column(
                modifier =
                    Modifier.fillMaxWidth()
                        .background(if (t.dark) Color(0xFF11141B) else t.surfaceRaised.copy(alpha = 0.55f))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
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
    val t = telemetry
    AnimatedVisibility(
        visible = status.isNotEmpty(),
        enter = slideInVertically(tween(220)) { -it / 2 } + fadeIn(tween(180)),
        exit = slideOutVertically(tween(180)) { -it / 2 } + fadeOut(tween(140)),
    ) {
        val shape = RoundedCornerShape(14.dp)
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .clip(shape)
                    .background(t.surfaceRaised, shape)
                    .border(1.dp, t.accent.copy(alpha = 0.55f), shape)
                    .padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                Modifier.width(3.dp)
                    .height(28.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(t.accent)
            )
            if (canUndo && LocalDensity.current.fontScale < 1.5f) {
                Celebrate(page, slot, revision)
            }
            Text(
                status,
                color = t.ink,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
            )
            if (canUndo) {
                Box(
                    modifier =
                        Modifier.clip(RoundedCornerShape(9.dp))
                            .background(t.accentSoft)
                            .border(1.dp, t.accent.copy(alpha = 0.45f), RoundedCornerShape(9.dp))
                            .clickable(onClick = onUndo)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        "ย้อนกลับ",
                        color = if (t.dark) Color(0xFFFF8A75) else t.accent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            IconButton(onClick = onDismiss, modifier = Modifier.size(34.dp)) {
                Icon(closeIcon, "ปิด", tint = t.muted, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
fun WorkoutCircuitTrack(
    stations: List<String>,
    completed: List<Boolean>,
    activeIndex: Int,
    modifier: Modifier = Modifier,
) {
    val t = telemetry
    val doneCount = completed.count { it }
    val targetFraction =
        when {
            stations.size <= 1 -> if (doneCount > 0) 1f else 0f
            doneCount >= stations.size -> 1f
            doneCount == 0 -> 0f
            else -> (activeIndex.coerceIn(0, stations.lastIndex).toFloat() / stations.lastIndex.toFloat())
        }
    val animatedProgress by
        animateFloatAsState(
            targetValue = targetFraction,
            animationSpec = spring(dampingRatio = 0.8f, stiffness = 220f),
            label = "trackProgress",
        )
    val pulseTransition = rememberInfiniteTransition(label = "nodePulse")
    val haloScale by
        pulseTransition.animateFloat(
            initialValue = 1f,
            targetValue = 1.9f,
            animationSpec =
                infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Restart),
            label = "haloScale",
        )
    val haloAlpha by
        pulseTransition.animateFloat(
            initialValue = 0.55f,
            targetValue = 0f,
            animationSpec =
                infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Restart),
            label = "haloAlpha",
        )

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier =
                Modifier.fillMaxWidth()
                    .height(142.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (t.dark) Color(0xFF0E1117) else t.surfaceRaised)
                    .border(1.dp, t.borderSubtle, RoundedCornerShape(14.dp))
                    .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val cy = h * 0.52f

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
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.1.sp,
                )
                Text(
                    "$doneCount / ${stations.size} SECTORS",
                    color = if (doneCount == stations.size && stations.isNotEmpty()) t.lime else t.ink,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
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
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                    )
                    Text(
                        stations[activeIndex],
                        color = t.ink,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun TelemetryBottomBar(
    roots: List<String>,
    active: String,
    labels: List<String>,
    onSelect: (String) -> Unit,
) {
    val t = telemetry
    Column(
        modifier = Modifier.fillMaxWidth().background(t.surface)
    ) {
        HorizontalDivider(color = t.border, thickness = 1.dp)
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            roots.forEachIndexed { idx, key ->
                val isSelected = active == key
                val tint by
                    animateColorAsState(
                        if (isSelected) t.accent else t.muted,
                        tween(180),
                        label = "navTint",
                    )
                Column(
                    modifier =
                        Modifier.weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelect(key) }
                            .semantics {
                                role = Role.Tab
                                selected = isSelected
                            }
                            .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        Modifier.width(if (isSelected) 22.dp else 0.dp)
                            .height(2.5.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(t.accent)
                    )
                    NavVectorIcon(key, tint, Modifier.size(22.dp))
                    Text(
                        labels[idx],
                        color = if (isSelected) t.ink else t.muted,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun NavVectorIcon(route: String, tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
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
    val smoothFraction by
        animateFloatAsState(
            fraction.coerceIn(0f, 1f),
            tween(220, easing = LinearEasing),
            label = "ringProgress",
        )
    Box(modifier = modifier.size(210.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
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
            modifier = Modifier.padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                timeText,
                color = t.ink,
                fontSize = 44.sp,
                lineHeight = 48.sp,
                fontWeight = FontWeight.Bold,
                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
            )
            Text(
                subtitle,
                color = t.muted,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
