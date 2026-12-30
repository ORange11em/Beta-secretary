package app.beta.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import app.beta.R
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import app.beta.Celebrate
import app.beta.telemetry
import app.beta.ui.motion.BetaMotionDuration
import app.beta.ui.motion.BetaMotionSpec
import app.beta.ui.motion.betaErrorShake
import app.beta.ui.motion.pressScale
import app.beta.ui.theme.BetaRadius
import app.beta.ui.theme.BetaShapeTokens
import app.beta.ui.theme.BetaSpacing
import app.beta.ui.theme.BetaThemeTokens
import app.beta.ui.theme.BetaTouchTarget
import app.beta.ui.theme.coloredButtonShadow
import app.beta.ui.theme.premiumCard
import kotlin.math.roundToInt

// ---------------------------------------------------------------------------
// Internal tactile press scale helper (GPU-only graphicsLayer, Reduce Motion safe)
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun rememberPressScaleState(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.96f,
    enabled: Boolean = true,
): State<Float> {
    val reduceMotion = BetaThemeTokens.reduceMotion
    val haptic = LocalHapticFeedback.current
    val pressed by interactionSource.collectIsPressedAsState()
    LaunchedEffect(pressed, enabled) {
        if (pressed && enabled) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }
    return animateFloatAsState(
        targetValue = if (pressed && enabled && !reduceMotion) pressedScale else 1f,
        animationSpec = BetaMotionSpec.fastSpatial(reduceMotion),
        label = "betaPressScale",
    )
}

// ---------------------------------------------------------------------------
// Buttons (all >= 48dp touch targets, spring scale 0.96f + subtle haptics)
// ---------------------------------------------------------------------------

@Composable
fun BetaPrimaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    containerColor: Color = telemetry.accent,
    contentColor: Color = telemetry.onAccent,
) {
    val source = remember { MutableInteractionSource() }
    val scaleState = rememberPressScaleState(source, pressedScale = 0.96f, enabled = enabled)
    val shape = BetaShapeTokens.button

    Button(
        onClick = onClick,
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = BetaTouchTarget.buttonHeight)
                .graphicsLayer {
                    val s = scaleState.value
                    scaleX = s
                    scaleY = s
                }
                .coloredButtonShadow(
                    color = containerColor,
                    shape = shape,
                    enabled = enabled,
                    pressScaleProvider = { scaleState.value },
                ),
        enabled = enabled,
        interactionSource = source,
        shape = shape,
        colors =
            ButtonDefaults.buttonColors(
                containerColor = containerColor,
                contentColor = contentColor,
                disabledContainerColor = telemetry.surfaceRaised,
                disabledContentColor = telemetry.muted,
            ),
        contentPadding = PaddingValues(horizontal = BetaSpacing.md, vertical = BetaSpacing.sm),
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(BetaSpacing.xs))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun BetaOutlinedButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
) {
    val t = telemetry
    val source = remember { MutableInteractionSource() }
    val shape = BetaShapeTokens.button

    OutlinedButton(
        onClick = onClick,
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = BetaTouchTarget.buttonHeight)
                .pressScale(source, pressedScale = 0.96f, enabled = enabled),
        enabled = enabled,
        interactionSource = source,
        shape = shape,
        border = BorderStroke(1.dp, if (enabled) t.border else t.borderSubtle),
        colors =
            ButtonDefaults.outlinedButtonColors(
                containerColor = t.surface.copy(alpha = 0.65f),
                contentColor = t.ink,
                disabledContentColor = t.muted,
            ),
        contentPadding = PaddingValues(horizontal = BetaSpacing.md, vertical = BetaSpacing.sm),
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(BetaSpacing.xs))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun BetaTextButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = BetaThemeTokens.semantic.accentText,
) {
    val source = remember { MutableInteractionSource() }

    TextButton(
        onClick = onClick,
        modifier =
            modifier
                .defaultMinSize(minWidth = BetaTouchTarget.min, minHeight = BetaTouchTarget.min)
                .pressScale(source, pressedScale = 0.96f, enabled = enabled),
        enabled = enabled,
        interactionSource = source,
        shape = BetaShapeTokens.button,
        colors =
            ButtonDefaults.textButtonColors(
                contentColor = color,
                disabledContentColor = telemetry.muted,
            ),
        contentPadding = PaddingValues(horizontal = BetaSpacing.sm, vertical = BetaSpacing.xs),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun BetaIconButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = telemetry.glass,
    contentColor: Color = telemetry.ink,
    content: @Composable () -> Unit,
) {
    val t = telemetry
    val source = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(BetaRadius.button)

    Box(
        modifier =
            modifier
                .size(BetaTouchTarget.iconButton)
                .pressScale(source, pressedScale = 0.96f, enabled = enabled)
                .clip(shape)
                .background(containerColor, shape)
                .border(0.75.dp, t.border, shape)
                .clickable(
                    enabled = enabled,
                    interactionSource = source,
                    indication = null,
                    onClickLabel = contentDescription,
                    onClick = onClick,
                )
                .semantics {
                    this.contentDescription = contentDescription
                    role = Role.Button
                },
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor, content = content)
    }
}

// ---------------------------------------------------------------------------
// Card (24dp cozy stationery card with dropShadow, hairline border, innerShadow)
// ---------------------------------------------------------------------------

@Composable
fun BetaCard(
    modifier: Modifier = Modifier,
    accentBorder: Color? = null,
    containerColor: Color? = null,
    shape: Shape = BetaShapeTokens.card,
    padding: PaddingValues = PaddingValues(BetaSpacing.md),
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val source = remember { MutableInteractionSource() }

    val interactiveModifier =
        if (onClick != null) {
            Modifier.pressScale(source, pressedScale = 0.96f)
        } else {
            Modifier
        }

    val clickModifier =
        if (onClick != null) {
            Modifier.clickable(
                interactionSource = source,
                indication = null,
                onClickLabel = onClickLabel,
                onClick = onClick,
            )
        } else {
            Modifier
        }

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .then(interactiveModifier)
                .premiumCard(
                    shape = shape,
                    elevationLevel = BetaThemeTokens.elevation.level2,
                    accentBorder = accentBorder,
                    containerColor = containerColor,
                )
                .then(clickModifier)
                .padding(padding),
        verticalArrangement = Arrangement.spacedBy(BetaSpacing.sm),
        content = content,
    )
}

// ---------------------------------------------------------------------------
// TextField (Thai-safe typography, unified border/container, error/helper support)
// ---------------------------------------------------------------------------

@Composable
fun BetaTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    supportingText: String? = null,
    isError: Boolean = false,
    singleLine: Boolean = false,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 6,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    val t = telemetry
    val sem = BetaThemeTokens.semantic

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp),
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = t.ink),
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        placeholder =
            placeholder?.let {
                {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = t.muted,
                    )
                }
            },
        supportingText =
            supportingText?.let {
                {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isError) sem.error else t.muted,
                    )
                }
            },
        isError = isError,
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        visualTransformation = visualTransformation,
        trailingIcon = trailingIcon,
        shape = RoundedCornerShape(BetaRadius.sm + 2.dp),
        colors =
            OutlinedTextFieldDefaults.colors(
                focusedBorderColor = t.accent,
                unfocusedBorderColor = t.border,
                errorBorderColor = sem.error,
                focusedContainerColor = t.surface,
                unfocusedContainerColor = t.surface,
                errorContainerColor = t.surface,
                focusedTextColor = t.ink,
                unfocusedTextColor = t.ink,
                focusedLabelColor = sem.accentText,
                unfocusedLabelColor = t.muted,
                errorLabelColor = sem.error,
                cursorColor = t.accent,
            ),
    )
}

// ---------------------------------------------------------------------------
// Chip & ChipGroup (>= 48dp touch height, animated selection + press feedback)
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BetaChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingText: String? = null,
    drawOwnSelection: Boolean = true,
) {
    val t = telemetry
    val sem = BetaThemeTokens.semantic
    val reduceMotion = BetaThemeTokens.reduceMotion
    val source = remember { MutableInteractionSource() }
    val effectsSpec = BetaMotionSpec.fastEffects<Color>(reduceMotion)
    val bgState =
        animateColorAsState(
            targetValue =
                when {
                    selected && drawOwnSelection -> t.accentSoft
                    selected && !drawOwnSelection -> Color.Transparent
                    else -> t.surfaceRaised.copy(alpha = 0.78f)
                },
            animationSpec = effectsSpec,
            label = "chipBg",
        )
    val borderState =
        animateColorAsState(
            targetValue =
                when {
                    selected && drawOwnSelection -> t.accent.copy(alpha = 0.72f)
                    selected && !drawOwnSelection -> Color.Transparent
                    else -> t.border
                },
            animationSpec = effectsSpec,
            label = "chipBorder",
        )
    val fgState =
        animateColorAsState(
            targetValue = if (selected) sem.accentText else t.ink,
            animationSpec = effectsSpec,
            label = "chipFg",
        )
    val shape = BetaShapeTokens.chip
    val textStyle =
        MaterialTheme.typography.labelMedium.copy(
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    val leadingStyle = MaterialTheme.typography.labelMedium

    Box(
        modifier =
            modifier
                .heightIn(min = BetaTouchTarget.chipHeight)
                .pressScale(source, pressedScale = 0.96f)
                .clip(shape)
                .drawBehind {
                    val r = size.height / 2f
                    val cr = CornerRadius(r, r)
                    drawRoundRect(color = bgState.value, cornerRadius = cr)
                    val sw = 0.75.dp.toPx()
                    drawRoundRect(
                        color = borderState.value,
                        topLeft = Offset(sw / 2f, sw / 2f),
                        size = Size(size.width - sw, size.height - sw),
                        cornerRadius = cr,
                        style = Stroke(width = sw),
                    )
                }
                .clickable(
                    interactionSource = source,
                    indication = null,
                    onClick = onClick,
                )
                .semantics {
                    role = Role.RadioButton
                    this.selected = selected
                }
                .padding(horizontal = BetaSpacing.md, vertical = BetaSpacing.xs),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BetaSpacing.xxs),
        ) {
            if (!leadingText.isNullOrBlank()) {
                BasicText(
                    text = leadingText,
                    style = leadingStyle,
                    color = { fgState.value },
                )
            }
            BasicText(
                text = label,
                style = textStyle,
                color = { fgState.value },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BetaChipGroup(
    labels: List<String>,
    selected: String = "",
    modifier: Modifier = Modifier,
    onSelect: (String) -> Unit,
) {
    val t = telemetry
    val reduceMotion = BetaThemeTokens.reduceMotion
    val density = LocalDensity.current
    val bounds = remember { mutableStateMapOf<String, Rect>() }
    val targetRect = bounds[selected]
    val spatialSpec = BetaMotionSpec.fastSpatial<Float>(reduceMotion)
    val hasSharedPill = selected.isNotEmpty() && selected in labels && targetRect != null

    val animX =
        animateFloatAsState(
            targetValue = targetRect?.left ?: 0f,
            animationSpec = spatialSpec,
            label = "chipPillX",
        )
    val animY =
        animateFloatAsState(
            targetValue = targetRect?.top ?: 0f,
            animationSpec = spatialSpec,
            label = "chipPillY",
        )
    val animW =
        animateFloatAsState(
            targetValue = targetRect?.width ?: 0f,
            animationSpec = spatialSpec,
            label = "chipPillW",
        )
    val animH =
        animateFloatAsState(
            targetValue = targetRect?.height ?: 0f,
            animationSpec = spatialSpec,
            label = "chipPillH",
        )
    val pillAlpha =
        animateFloatAsState(
            targetValue = if (hasSharedPill) 1f else 0f,
            animationSpec = BetaMotionSpec.fastEffects(reduceMotion),
            label = "chipPillAlpha",
        )

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .drawBehind {
                    val a = pillAlpha.value.coerceIn(0f, 1f)
                    if (a > 0.01f) {
                        val w = animW.value.coerceAtLeast(1f)
                        val h = animH.value.coerceAtLeast(1f)
                        val topLeft = Offset(animX.value, animY.value)
                        val sz = androidx.compose.ui.geometry.Size(w, h)
                        val corner = androidx.compose.ui.geometry.CornerRadius(h / 2f, h / 2f)
                        drawRoundRect(
                            color = t.accentSoft.copy(alpha = t.accentSoft.alpha * a),
                            topLeft = topLeft,
                            size = sz,
                            cornerRadius = corner,
                        )
                        drawRoundRect(
                            color = t.accent.copy(alpha = 0.72f * a),
                            topLeft = topLeft,
                            size = sz,
                            cornerRadius = corner,
                            style =
                                androidx.compose.ui.graphics.drawscope.Stroke(
                                    width = 1.dp.toPx()
                                ),
                        )
                    }
                }
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(BetaSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(BetaSpacing.xs),
        ) {
            labels.forEach { label ->
                val isSelected = selected == label
                BetaChip(
                    label = label,
                    selected = isSelected,
                    drawOwnSelection = !hasSharedPill,
                    modifier =
                        Modifier.onGloballyPositioned { coords ->
                            val pos = coords.positionInParent()
                            val sz = coords.size.toSize()
                            val next = Rect(pos, sz)
                            if (bounds[label] != next) {
                                bounds[label] = next
                            }
                        },
                    onClick = { onSelect(label) },
                )
            }
        }
    }
    @Suppress("UNUSED_EXPRESSION") density
}

// ---------------------------------------------------------------------------
// Segmented Control (sliding spring pill, >= 48dp touch height, 200% font safe)
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BetaSegmentedControl(
    labels: List<String>,
    selected: String,
    modifier: Modifier = Modifier,
    onSelect: (String) -> Unit,
) {
    if (labels.isEmpty()) return
    val t = telemetry
    val reduceMotion = BetaThemeTokens.reduceMotion
    val density = LocalDensity.current
    val compact = density.fontScale >= 1.5f
    if (compact) {
        BetaChipGroup(labels, selected, modifier, onSelect)
        return
    }

    val selectedIndex = labels.indexOf(selected).coerceAtLeast(0)
    val outerShape = BetaShapeTokens.chip
    val pillShape = BetaShapeTokens.chip

    BoxWithConstraints(
        modifier =
            modifier
                .fillMaxWidth()
                .height(BetaTouchTarget.min)
                .clip(outerShape)
                .background(t.surfaceRaised, outerShape)
                .border(0.75.dp, t.borderSubtle, outerShape)
                .padding(BetaSpacing.xxs)
    ) {
        val segmentWidth = maxWidth / labels.size
        val segmentWidthPx = with(density) { segmentWidth.toPx() }
        val indicatorOffsetPx =
            animateFloatAsState(
                targetValue = segmentWidthPx * selectedIndex,
                animationSpec = BetaMotionSpec.fastSpatial(reduceMotion),
                label = "segIndicatorOffsetPx",
            )

        if (selected in labels) {
            Box(
                modifier =
                    Modifier.offset {
                            IntOffset(indicatorOffsetPx.value.roundToInt(), 0)
                        }
                        .width(segmentWidth)
                        .fillMaxHeight()
                        .coloredButtonShadow(
                            color = t.accent,
                            shape = pillShape,
                            enabled = true,
                        )
                        .clip(pillShape)
                        .background(t.accent, pillShape)
            )
        }

        Row(modifier = Modifier.fillMaxSize()) {
            labels.forEach { label ->
                val isSelected = label == selected
                val source = remember(label) { MutableInteractionSource() }
                val fgState =
                    animateColorAsState(
                        targetValue = if (isSelected) t.onAccent else t.muted,
                        animationSpec = BetaMotionSpec.fastEffects(reduceMotion),
                        label = "segLabelFg",
                    )
                val segTextStyle =
                    MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                Box(
                    modifier =
                        Modifier.weight(1f)
                            .fillMaxHeight()
                            .pressScale(source, pressedScale = 0.96f)
                            .clip(pillShape)
                            .clickable(
                                interactionSource = source,
                                indication = null,
                                onClick = { onSelect(label) },
                            )
                            .semantics {
                                role = Role.Tab
                                this.selected = isSelected
                            }
                            .padding(horizontal = BetaSpacing.xs),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        text = label,
                        style = segTextStyle,
                        color = { fgState.value },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// BottomSheet (28dp top corners, themed drag handle, accessible close button)
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BetaBottomSheet(
    onDismissRequest: () -> Unit,
    title: String? = null,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    content: @Composable ColumnScope.() -> Unit,
) {
    val t = telemetry
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        shape = BetaShapeTokens.sheetTop,
        containerColor = t.surface,
        contentColor = t.ink,
        dragHandle = {
            BottomSheetDefaults.DragHandle(color = t.border)
        },
    ) {
        Column(
            modifier =
                Modifier.fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(
                        start = BetaSpacing.md,
                        end = BetaSpacing.md,
                        bottom = BetaSpacing.lg,
                    ),
            verticalArrangement = Arrangement.spacedBy(BetaSpacing.sm),
        ) {
            if (!title.isNullOrBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = t.ink,
                        modifier = Modifier.weight(1f),
                    )
                    BetaIconButton(
                        onClick = onDismissRequest,
                        contentDescription = "ปิด",
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
            content()
        }
    }
}

// ---------------------------------------------------------------------------
// Dialog (24dp corners, consistent Thai typography and WCAG AA actions)
// ---------------------------------------------------------------------------

@Composable
fun BetaDialog(
    onDismissRequest: () -> Unit,
    title: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    confirmEnabled: Boolean = true,
    dismissLabel: String? = null,
    onDismiss: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val t = telemetry
    val confirmSource = remember { MutableInteractionSource() }
    val confirmScale = rememberPressScaleState(confirmSource, pressedScale = 0.96f, enabled = confirmEnabled)
    AlertDialog(
        onDismissRequest = onDismissRequest,
        shape = BetaShapeTokens.card,
        containerColor = t.surface,
        titleContentColor = t.ink,
        textContentColor = t.ink,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = t.ink,
            )
        },
        text = content,
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = confirmEnabled,
                interactionSource = confirmSource,
                modifier =
                    Modifier.heightIn(min = BetaTouchTarget.min)
                        .graphicsLayer {
                            val s = confirmScale.value
                            scaleX = s
                            scaleY = s
                        }
                        .coloredButtonShadow(
                            color = t.accent,
                            shape = BetaShapeTokens.button,
                            enabled = confirmEnabled,
                            pressScaleProvider = { confirmScale.value },
                        ),
                shape = BetaShapeTokens.button,
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = t.accent,
                        contentColor = t.onAccent,
                    ),
            ) {
                Text(confirmLabel, style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton =
            dismissLabel?.let { label ->
                {
                    BetaTextButton(
                        label = label,
                        onClick = { (onDismiss ?: onDismissRequest)() },
                    )
                }
            },
    )
}

// ---------------------------------------------------------------------------
// Custom Top Slide-Down App Toast (replaces Toast.makeText with AnimatedVisibility)
// ---------------------------------------------------------------------------

enum class BetaBannerTone {
    Info,
    Success,
    Error,
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BetaSnackbarBanner(
    message: String,
    canUndo: Boolean,
    page: String,
    slot: Int,
    revision: Long,
    onUndo: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    tone: BetaBannerTone = BetaBannerTone.Info,
    closeIcon: ImageVector = Icons.Outlined.Close,
) {
    val t = telemetry
    val sem = BetaThemeTokens.semantic
    val reduceMotion = BetaThemeTokens.reduceMotion

    val accentColor =
        when (tone) {
            BetaBannerTone.Success -> sem.success
            BetaBannerTone.Error -> sem.error
            BetaBannerTone.Info -> t.accent
        }

    val errorShakeTrigger =
        if (message.isNotEmpty() && tone == BetaBannerTone.Error) message else null

    val spatialEnter = BetaMotionSpec.defaultSpatial<IntOffset>(reduceMotion)
    val effectsEnter = BetaMotionSpec.defaultEffects<Float>(reduceMotion)
    val effectsExit = BetaMotionSpec.fastEffects<Float>(reduceMotion)

    AnimatedVisibility(
        visible = message.isNotEmpty(),
        modifier = modifier,
        enter =
            if (reduceMotion) fadeIn(tween(BetaMotionDuration.reducedFade))
            else
                slideInVertically(animationSpec = spatialEnter) { -it - 48 } +
                    fadeIn(animationSpec = effectsEnter),
        exit =
            if (reduceMotion) fadeOut(tween(BetaMotionDuration.reducedFade))
            else
                slideOutVertically(animationSpec = spatialEnter) { -it - 48 } +
                    fadeOut(animationSpec = effectsExit),
    ) {
        val shape = BetaShapeTokens.toast
        val undoSource = remember { MutableInteractionSource() }
        val toastBg =
            if (tone == BetaBannerTone.Error) {
                Brush.verticalGradient(listOf(sem.errorContainer, sem.errorContainer))
            } else null
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .betaErrorShake(errorShakeTrigger)
                    .padding(horizontal = BetaSpacing.md, vertical = BetaSpacing.xs)
                    .premiumCard(
                        shape = shape,
                        elevationLevel = BetaThemeTokens.elevation.level3,
                        accentBorder = accentColor.copy(alpha = 0.65f),
                        containerBrush = toastBg,
                    )
                    .padding(
                        start = BetaSpacing.sm,
                        end = BetaSpacing.xxs,
                        top = BetaSpacing.xxs + 2.dp,
                        bottom = BetaSpacing.xxs + 2.dp,
                    ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BetaSpacing.xs),
        ) {
            Box(
                Modifier.width(4.dp)
                    .height(28.dp)
                    .clip(BetaShapeTokens.chip)
                    .background(accentColor)
            )
            if (canUndo && LocalDensity.current.fontScale < 1.5f) {
                Celebrate(page, slot, revision)
            }
            Text(
                text = message,
                color = t.ink,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
            )
            if (canUndo) {
                Box(
                    modifier =
                        Modifier.heightIn(min = BetaTouchTarget.min)
                            .pressScale(undoSource, pressedScale = 0.96f)
                            .clip(BetaShapeTokens.chip)
                            .background(t.accentSoft, BetaShapeTokens.chip)
                            .border(0.75.dp, t.accent.copy(alpha = 0.50f), BetaShapeTokens.chip)
                            .clickable(
                                interactionSource = undoSource,
                                indication = null,
                                onClick = onUndo,
                            )
                            .padding(horizontal = BetaSpacing.sm, vertical = BetaSpacing.xs),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "ย้อนกลับ",
                        color = sem.accentText,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(BetaTouchTarget.min).pressScale(pressedScale = 0.94f),
            ) {
                Icon(
                    imageVector = closeIcon,
                    contentDescription = "ปิด",
                    tint = t.muted,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

/**
 * Top-overlay wrapper for [BetaSnackbarBanner] that glides down over screen content
 * beneath the status bar without shifting list scroll position.
 */
@Composable
fun BetaTopToastOverlay(
    message: String,
    canUndo: Boolean,
    page: String,
    slot: Int,
    revision: Long,
    onUndo: () -> Unit,
    onDismiss: () -> Unit,
    tone: BetaBannerTone = BetaBannerTone.Info,
    closeIcon: ImageVector = Icons.Outlined.Close,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxWidth().statusBarsPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        BetaSnackbarBanner(
            message = message,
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
}

// ---------------------------------------------------------------------------
// EmptyState (gentle breathing visual + encouraging Thai copy + optional CTA)
// ---------------------------------------------------------------------------

private val dieCutStickerCache = ConcurrentHashMap<Int, ImageBitmap>()

private fun buildDieCutStickerBitmap(resources: Resources, resId: Int): ImageBitmap? {
    dieCutStickerCache[resId]?.let { return it }
    val src = BitmapFactory.decodeResource(resources, resId) ?: return null
    val borderPx = 8
    val padPx = 18
    val outW = src.width + padPx * 2
    val outH = src.height + padPx * 2
    val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(out)

    val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        colorFilter =
            PorterDuffColorFilter(
                android.graphics.Color.argb(24, 61, 36, 51),
                PorterDuff.Mode.SRC_IN,
            )
    }
    for ((ox, oy) in listOf(0f to 5f, -2f to 6f, 2f to 6f, 0f to 8f)) {
        canvas.drawBitmap(src, padPx + ox, padPx + oy, shadowPaint)
    }

    val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        colorFilter = PorterDuffColorFilter(android.graphics.Color.WHITE, PorterDuff.Mode.SRC_IN)
    }
    for (ring in listOf(borderPx.toFloat(), borderPx * 0.5f)) {
        for (k in 0 until 16) {
            val angle = k * (2.0 * PI / 16.0)
            canvas.drawBitmap(
                src,
                padPx + (cos(angle) * ring).toFloat(),
                padPx + (sin(angle) * ring).toFloat(),
                whitePaint,
            )
        }
    }

    canvas.drawBitmap(src, padPx.toFloat(), padPx.toFloat(), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
    return out.asImageBitmap().also { dieCutStickerCache.putIfAbsent(resId, it) }
}

/**
 * Renders any Beta sprite as a cute die-cut vinyl sticker with a thick white contour border
 * and soft plum-tinted shadow. Cached per drawable resource ID.
 */
@Composable
fun BetaDieCutSticker(
    resId: Int = R.drawable.chibi_today_0,
    contentDescription: String? = null,
    size: Dp = 96.dp,
    modifier: Modifier = Modifier,
) {
    val resources = LocalContext.current.resources
    var bitmap by remember(resId) { mutableStateOf(dieCutStickerCache[resId]) }
    LaunchedEffect(resId, resources) {
        if (bitmap == null) {
            bitmap = withContext(Dispatchers.IO) { buildDieCutStickerBitmap(resources, resId) }
        }
    }
    val bmp = bitmap
    if (bmp != null) {
        Image(
            bitmap = bmp,
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = modifier.size(size),
        )
    } else {
        Spacer(modifier.size(size))
    }
}

@Composable
fun BetaEmptyState(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    unclippedIllustration: Boolean = true,
    illustration: (@Composable () -> Unit)? = null,
) {
    val t = telemetry
    val reduceMotion = BetaThemeTokens.reduceMotion
    val floatScaleState: State<Float> =
        if (reduceMotion) {
            remember { mutableFloatStateOf(1f) }
        } else {
            val transition = rememberInfiniteTransition(label = "emptyFloat")
            transition.animateFloat(
                initialValue = 0.97f,
                targetValue = 1.03f,
                animationSpec =
                    infiniteRepeatable(
                        animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse,
                    ),
                label = "emptyScale",
            )
        }
    val floatYState: State<Float> =
        if (reduceMotion) {
            remember { mutableFloatStateOf(0f) }
        } else {
            val transition = rememberInfiniteTransition(label = "emptyFloatY")
            transition.animateFloat(
                initialValue = -4f,
                targetValue = 4f,
                animationSpec =
                    infiniteRepeatable(
                        animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse,
                    ),
                label = "emptyY",
            )
        }
    val oneDpPx = with(LocalDensity.current) { 1.dp.toPx() }

    BetaCard(
        modifier = modifier,
        padding = PaddingValues(horizontal = BetaSpacing.lg, vertical = BetaSpacing.lg),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(BetaSpacing.sm),
        ) {
            if (unclippedIllustration) {
                Box(
                    modifier =
                        Modifier.graphicsLayer {
                            translationY = floatYState.value * oneDpPx
                            val s = floatScaleState.value
                            scaleX = s
                            scaleY = s
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (illustration != null) {
                        illustration()
                    } else {
                        BetaDieCutSticker(
                            resId = R.drawable.chibi_today_0,
                            contentDescription = null,
                            size = 96.dp,
                        )
                    }
                }
            } else {
                Box(
                    modifier =
                        Modifier.size(64.dp)
                            .graphicsLayer {
                                val s = floatScaleState.value
                                scaleX = s
                                scaleY = s
                            }
                            .clip(CircleShape)
                            .background(t.accentSoft)
                            .border(1.dp, t.accent.copy(alpha = 0.35f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (illustration != null) {
                        illustration()
                    } else {
                        Box(
                            Modifier.size(18.dp)
                                .clip(CircleShape)
                                .background(t.accent)
                        )
                    }
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = t.ink,
                textAlign = TextAlign.Center,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = t.muted,
                textAlign = TextAlign.Center,
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(BetaSpacing.xxs))
                BetaPrimaryButton(label = actionLabel, onClick = onAction)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Skeleton Shimmer (replaces spinners for loading states; Reduce Motion safe)
// Note: shimmer animation reads are kept strictly inside BetaSkeletonBox.drawBehind.
// ---------------------------------------------------------------------------

@Composable
fun BetaSkeletonBox(
    modifier: Modifier = Modifier,
    height: Dp = 20.dp,
    radius: Dp = BetaRadius.sm,
) {
    val sem = BetaThemeTokens.semantic
    val reduceMotion = BetaThemeTokens.reduceMotion
    val colors = remember(sem.shimmerBase, sem.shimmerHighlight) {
        listOf(sem.shimmerBase, sem.shimmerHighlight, sem.shimmerBase)
    }
    val translateState: State<Float>? =
        if (reduceMotion) {
            null
        } else {
            val transition = rememberInfiniteTransition(label = "betaShimmer")
            transition.animateFloat(
                initialValue = -300f,
                targetValue = 900f,
                animationSpec =
                    infiniteRepeatable(
                        animation = tween(durationMillis = 1200, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart,
                    ),
                label = "shimmerTranslate",
            )
        }
    Box(
        modifier =
            modifier
                .height(height)
                .clip(RoundedCornerShape(radius))
                .drawBehind {
                    if (translateState == null) {
                        drawRect(color = sem.shimmerBase)
                    } else {
                        val x = translateState.value
                        drawRect(
                            brush =
                                Brush.linearGradient(
                                    colors = colors,
                                    start = Offset(x, 0f),
                                    end = Offset(x + 360f, 180f),
                                )
                        )
                    }
                }
    )
}

@Composable
fun BetaSkeletonCard(
    modifier: Modifier = Modifier,
    lines: Int = 3,
) {
    BetaCard(modifier = modifier) {
        BetaSkeletonBox(modifier = Modifier.fillMaxWidth(0.38f), height = 14.dp)
        BetaSkeletonBox(modifier = Modifier.fillMaxWidth(0.75f), height = 24.dp)
        repeat((lines - 1).coerceAtLeast(0)) { idx ->
            BetaSkeletonBox(
                modifier = Modifier.fillMaxWidth(if (idx % 2 == 0) 0.92f else 0.64f),
                height = 14.dp,
            )
        }
    }
}

@Composable
fun BetaSkeletonScreen(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(BetaSpacing.md),
        verticalArrangement = Arrangement.spacedBy(BetaSpacing.md),
    ) {
        BetaSkeletonBox(modifier = Modifier.fillMaxWidth(0.45f), height = 28.dp)
        BetaSkeletonCard(lines = 3)
        BetaSkeletonCard(lines = 2)
        BetaSkeletonCard(lines = 2)
    }
}

// ---------------------------------------------------------------------------
// Collapsing Header (nestedScroll driven, layout/layer-phase updates only)
// ---------------------------------------------------------------------------

/**
 * Tracks collapse progress (`0f` = expanded, `maxCollapsePx` = collapsed) from a nested
 * scrolling list without triggering recomposition on every scroll pixel.
 * Only consumes downward-drag expansion (`available.y > 0f`) while collapsed so
 * `PullToRefreshBox` still receives pull gestures cleanly at the top of the list.
 */
@Stable
class BetaCollapsingHeaderState(
    val maxCollapsePx: Float,
) {
    private val _collapseOffsetPx = mutableFloatStateOf(0f)

    val collapseOffsetPx: Float
        get() = _collapseOffsetPx.floatValue

    val collapseFraction: Float
        get() =
            if (maxCollapsePx <= 0f) 0f
            else (_collapseOffsetPx.floatValue / maxCollapsePx).coerceIn(0f, 1f)

    fun expand() {
        _collapseOffsetPx.floatValue = 0f
    }

    val nestedScrollConnection: NestedScrollConnection =
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val delta = available.y
                val current = _collapseOffsetPx.floatValue
                return when {
                    delta < 0f && current < maxCollapsePx -> {
                        val next = (current - delta).coerceIn(0f, maxCollapsePx)
                        val consumedY = current - next
                        _collapseOffsetPx.floatValue = next
                        Offset(0f, consumedY)
                    }
                    delta > 0f && current > 0f -> {
                        val next = (current - delta).coerceIn(0f, maxCollapsePx)
                        val consumedY = current - next
                        _collapseOffsetPx.floatValue = next
                        Offset(0f, consumedY)
                    }
                    else -> Offset.Zero
                }
            }
        }
}

@Composable
fun rememberBetaCollapsingHeaderState(
    resetKey: Any? = null,
    maxCollapseDp: Dp = 20.dp,
): BetaCollapsingHeaderState {
    val maxCollapsePx = with(LocalDensity.current) { maxCollapseDp.toPx() }
    val state = remember(maxCollapsePx) { BetaCollapsingHeaderState(maxCollapsePx) }
    LaunchedEffect(resetKey) {
        state.expand()
    }
    return state
}

/**
 * Reusable collapsing top header bar that shrinks smoothly on scroll by reading
 * [BetaCollapsingHeaderState.collapseOffsetPx] strictly inside `layout { }` and
 * `graphicsLayer { }` lambdas.
 */
@Composable
fun BetaCollapsingHeader(
    state: BetaCollapsingHeaderState,
    modifier: Modifier = Modifier,
    leading: @Composable () -> Unit = {},
    title: @Composable (collapseFractionProvider: () -> Float) -> Unit,
    trailing: @Composable () -> Unit = {},
) {
    val t = telemetry
    val expandedVPadding = BetaSpacing.sm
    val collapsedVPadding = BetaSpacing.xxs
    val density = LocalDensity.current
    val vPadDeltaPx = with(density) { (expandedVPadding - collapsedVPadding).toPx() }

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .drawBehind {
                    val f = state.collapseFraction
                    if (f > 0.05f) {
                        drawRect(color = t.bg.copy(alpha = (0.72f * f).coerceIn(0f, 0.85f)))
                    }
                }
                .layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints)
                    val shrink = (state.collapseFraction * vPadDeltaPx).roundToInt()
                    val height = (placeable.height - shrink).coerceAtLeast(
                        with(density) { BetaTouchTarget.min.roundToPx() }
                    )
                    layout(placeable.width, height) {
                        placeable.placeRelative(0, (height - placeable.height) / 2)
                    }
                }
    ) {
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .padding(horizontal = BetaSpacing.md, vertical = expandedVPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BetaSpacing.sm),
        ) {
            leading()
            Box(
                modifier =
                    Modifier.weight(1f).graphicsLayer {
                        val f = state.collapseFraction
                        val s = 1f - 0.14f * f
                        scaleX = s
                        scaleY = s
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                    }
            ) {
                title { state.collapseFraction }
            }
            trailing()
        }
        Box(
            modifier =
                Modifier.align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(0.75.dp)
                    .graphicsLayer { alpha = state.collapseFraction }
                    .background(t.borderSubtle)
        )
    }
}

