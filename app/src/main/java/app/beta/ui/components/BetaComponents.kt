package app.beta.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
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
import androidx.compose.ui.unit.dp
import app.beta.Celebrate
import app.beta.telemetry
import app.beta.ui.motion.BetaMotionDuration
import app.beta.ui.motion.BetaMotionEasing
import app.beta.ui.motion.BetaMotionSpec
import app.beta.ui.motion.betaErrorShake
import app.beta.ui.theme.BetaRadius
import app.beta.ui.theme.BetaSpacing
import app.beta.ui.theme.BetaThemeTokens
import app.beta.ui.theme.BetaTouchTarget

// ---------------------------------------------------------------------------
// Internal tactile press scale helper (GPU-only graphicsLayer, Reduce Motion safe)
// ---------------------------------------------------------------------------

@Composable
internal fun rememberPressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.96f,
): Float {
    val reduceMotion = BetaThemeTokens.reduceMotion
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by
        animateFloatAsState(
            targetValue = if (pressed && !reduceMotion) pressedScale else 1f,
            animationSpec = BetaMotionSpec.tactileSpring(reduceMotion),
            label = "betaPressScale",
        )
    return scale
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
    val haptic = LocalHapticFeedback.current
    val source = remember { MutableInteractionSource() }
    val scale = rememberPressScale(source, pressedScale = 0.96f)

    Button(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = BetaTouchTarget.buttonHeight)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                },
        enabled = enabled,
        interactionSource = source,
        shape = RoundedCornerShape(BetaRadius.md),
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
    val haptic = LocalHapticFeedback.current
    val source = remember { MutableInteractionSource() }
    val scale = rememberPressScale(source, pressedScale = 0.96f)

    OutlinedButton(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = BetaTouchTarget.buttonHeight)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                },
        enabled = enabled,
        interactionSource = source,
        shape = RoundedCornerShape(BetaRadius.md),
        border = BorderStroke(1.dp, if (enabled) t.border else t.borderSubtle),
        colors =
            ButtonDefaults.outlinedButtonColors(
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
    val haptic = LocalHapticFeedback.current
    val source = remember { MutableInteractionSource() }
    val scale = rememberPressScale(source, pressedScale = 0.96f)

    TextButton(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        modifier =
            modifier
                .defaultMinSize(minWidth = BetaTouchTarget.min, minHeight = BetaTouchTarget.min)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                },
        enabled = enabled,
        interactionSource = source,
        shape = RoundedCornerShape(BetaRadius.sm),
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
    val haptic = LocalHapticFeedback.current
    val source = remember { MutableInteractionSource() }
    val scale = rememberPressScale(source, pressedScale = 0.94f)
    val shape = RoundedCornerShape(BetaRadius.sm)

    Box(
        modifier =
            modifier
                .size(BetaTouchTarget.iconButton)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(shape)
                .background(containerColor, shape)
                .border(1.dp, t.border, shape)
                .clickable(
                    enabled = enabled,
                    interactionSource = source,
                    indication = null,
                    onClickLabel = contentDescription,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    },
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
// Card (16dp consistent radius, optional interactive press feedback)
// ---------------------------------------------------------------------------

@Composable
fun BetaCard(
    modifier: Modifier = Modifier,
    accentBorder: Color? = null,
    shape: Shape = RoundedCornerShape(BetaRadius.md),
    padding: PaddingValues = PaddingValues(BetaSpacing.md),
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val t = telemetry
    val haptic = LocalHapticFeedback.current
    val source = remember { MutableInteractionSource() }
    val scale = if (onClick != null) rememberPressScale(source, pressedScale = 0.98f) else 1f

    val bgBrush =
        if (t.dark) {
            Brush.verticalGradient(listOf(t.surfaceRaised.copy(alpha = 0.72f), t.surface))
        } else {
            Brush.verticalGradient(listOf(t.surface, t.surface))
        }

    val interactiveModifier =
        if (onClick != null) {
            Modifier.graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clickable(
                    interactionSource = source,
                    indication = null,
                    onClickLabel = onClickLabel,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    },
                )
        } else {
            Modifier
        }

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .then(interactiveModifier)
                .clip(shape)
                .background(bgBrush, shape)
                .border(1.dp, accentBorder ?: t.border, shape)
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

@Composable
fun BetaChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingText: String? = null,
) {
    val t = telemetry
    val sem = BetaThemeTokens.semantic
    val reduceMotion = BetaThemeTokens.reduceMotion
    val haptic = LocalHapticFeedback.current
    val source = remember { MutableInteractionSource() }
    val scale = rememberPressScale(source, pressedScale = 0.96f)
    val bg by
        animateColorAsState(
            targetValue = if (selected) t.accentSoft else t.surfaceRaised,
            animationSpec = BetaMotionSpec.enterTween(reduceMotion, BetaMotionDuration.short),
            label = "chipBg",
        )
    val border by
        animateColorAsState(
            targetValue = if (selected) t.accent.copy(alpha = 0.75f) else t.border,
            animationSpec = BetaMotionSpec.enterTween(reduceMotion, BetaMotionDuration.short),
            label = "chipBorder",
        )
    val fg by
        animateColorAsState(
            targetValue = if (selected) sem.accentText else t.ink,
            animationSpec = BetaMotionSpec.enterTween(reduceMotion, BetaMotionDuration.short),
            label = "chipFg",
        )
    val shape = RoundedCornerShape(BetaRadius.sm)

    Box(
        modifier =
            modifier
                .heightIn(min = BetaTouchTarget.chipHeight)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(shape)
                .background(bg, shape)
                .border(1.dp, border, shape)
                .clickable(
                    interactionSource = source,
                    indication = null,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    },
                )
                .semantics {
                    role = Role.RadioButton
                    this.selected = selected
                }
                .padding(horizontal = BetaSpacing.sm + 2.dp, vertical = BetaSpacing.xs),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BetaSpacing.xxs),
        ) {
            if (!leadingText.isNullOrBlank()) {
                Text(
                    text = leadingText,
                    color = fg,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
            Text(
                text = label,
                color = fg,
                style =
                    MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BetaChipGroup(
    labels: List<String>,
    selected: String = "",
    modifier: Modifier = Modifier,
    onSelect: (String) -> Unit,
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(BetaSpacing.xs),
        verticalArrangement = Arrangement.spacedBy(BetaSpacing.xs),
    ) {
        labels.forEach { label ->
            BetaChip(
                label = label,
                selected = selected == label,
                onClick = { onSelect(label) },
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Segmented Control (sliding spring pill, >= 48dp touch height, 200% font safe)
// ---------------------------------------------------------------------------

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
    val haptic = LocalHapticFeedback.current
    val compact = LocalDensity.current.fontScale >= 1.5f
    if (compact) {
        BetaChipGroup(labels, selected, modifier, onSelect)
        return
    }

    val selectedIndex = labels.indexOf(selected).coerceAtLeast(0)
    val outerShape = RoundedCornerShape(BetaRadius.sm + 2.dp)
    val pillShape = RoundedCornerShape(BetaRadius.sm - 2.dp)

    BoxWithConstraints(
        modifier =
            modifier
                .fillMaxWidth()
                .height(BetaTouchTarget.min)
                .clip(outerShape)
                .background(t.surfaceRaised, outerShape)
                .border(1.dp, t.borderSubtle, outerShape)
                .padding(BetaSpacing.xxs)
    ) {
        val segmentWidth = maxWidth / labels.size
        val indicatorOffset by
            animateDpAsState(
                targetValue = segmentWidth * selectedIndex,
                animationSpec = BetaMotionSpec.smoothSpring(reduceMotion),
                label = "segIndicatorOffset",
            )

        if (selected in labels) {
            Box(
                modifier =
                    Modifier.offset(x = indicatorOffset)
                        .width(segmentWidth)
                        .fillMaxHeight()
                        .clip(pillShape)
                        .background(t.accent, pillShape)
            )
        }

        Row(modifier = Modifier.fillMaxSize()) {
            labels.forEach { label ->
                val isSelected = label == selected
                val fg by
                    animateColorAsState(
                        targetValue = if (isSelected) t.onAccent else t.muted,
                        animationSpec =
                            BetaMotionSpec.enterTween(reduceMotion, BetaMotionDuration.short),
                        label = "segLabelFg",
                    )
                Box(
                    modifier =
                        Modifier.weight(1f)
                            .fillMaxHeight()
                            .clip(pillShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(label)
                                },
                            )
                            .semantics {
                                role = Role.Tab
                                this.selected = isSelected
                            }
                            .padding(horizontal = BetaSpacing.xs),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        color = fg,
                        style =
                            MaterialTheme.typography.labelMedium.copy(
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
        shape = RoundedCornerShape(topStart = BetaRadius.sheet, topEnd = BetaRadius.sheet),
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
    val haptic = LocalHapticFeedback.current
    AlertDialog(
        onDismissRequest = onDismissRequest,
        shape = RoundedCornerShape(BetaRadius.xl),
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
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onConfirm()
                },
                enabled = confirmEnabled,
                modifier = Modifier.heightIn(min = BetaTouchTarget.min),
                shape = RoundedCornerShape(BetaRadius.sm),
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
// Snackbar / Status Banner (semantic tone, Undo >= 48dp, error shake)
// ---------------------------------------------------------------------------

enum class BetaBannerTone {
    Info,
    Success,
    Error,
}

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
    val haptic = LocalHapticFeedback.current

    val accentColor =
        when (tone) {
            BetaBannerTone.Success -> sem.success
            BetaBannerTone.Error -> sem.error
            BetaBannerTone.Info -> t.accent
        }

    val errorShakeTrigger =
        if (message.isNotEmpty() && tone == BetaBannerTone.Error) message else null

    AnimatedVisibility(
        visible = message.isNotEmpty(),
        modifier = modifier,
        enter =
            if (reduceMotion) fadeIn(tween(BetaMotionDuration.reducedFade))
            else
                slideInVertically(
                    tween(BetaMotionDuration.medium, easing = BetaMotionEasing.EmphasizedEnter)
                ) { -it / 2 } +
                    fadeIn(
                        tween(BetaMotionDuration.short, easing = BetaMotionEasing.EmphasizedEnter)
                    ),
        exit =
            if (reduceMotion) fadeOut(tween(BetaMotionDuration.reducedFade))
            else
                slideOutVertically(
                    tween(BetaMotionDuration.short, easing = BetaMotionEasing.EmphasizedExit)
                ) { -it / 2 } +
                    fadeOut(
                        tween(BetaMotionDuration.short, easing = BetaMotionEasing.EmphasizedExit)
                    ),
    ) {
        val shape = RoundedCornerShape(BetaRadius.md)
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .betaErrorShake(errorShakeTrigger)
                    .padding(horizontal = BetaSpacing.md, vertical = BetaSpacing.xs)
                    .clip(shape)
                    .background(if (tone == BetaBannerTone.Error) sem.errorContainer else t.surfaceRaised, shape)
                    .border(1.dp, accentColor.copy(alpha = 0.6f), shape)
                    .padding(start = BetaSpacing.sm, end = BetaSpacing.xxs, top = BetaSpacing.xxs, bottom = BetaSpacing.xxs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BetaSpacing.xs),
        ) {
            Box(
                Modifier.width(3.dp)
                    .height(28.dp)
                    .clip(RoundedCornerShape(BetaRadius.pill))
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
                            .clip(RoundedCornerShape(BetaRadius.sm))
                            .background(t.accentSoft)
                            .border(1.dp, t.accent.copy(alpha = 0.45f), RoundedCornerShape(BetaRadius.sm))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onUndo()
                            }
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
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onDismiss()
                },
                modifier = Modifier.size(BetaTouchTarget.min),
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

// ---------------------------------------------------------------------------
// EmptyState (gentle breathing visual + encouraging Thai copy + optional CTA)
// ---------------------------------------------------------------------------

@Composable
fun BetaEmptyState(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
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

    BetaCard(
        modifier = modifier,
        padding = PaddingValues(horizontal = BetaSpacing.lg, vertical = BetaSpacing.lg),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(BetaSpacing.sm),
        ) {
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
// ---------------------------------------------------------------------------

@Composable
fun rememberBetaShimmerBrush(): Brush {
    val sem = BetaThemeTokens.semantic
    val reduceMotion = BetaThemeTokens.reduceMotion
    if (reduceMotion) {
        return remember(sem.shimmerBase) {
            Brush.linearGradient(listOf(sem.shimmerBase, sem.shimmerBase))
        }
    }
    val transition = rememberInfiniteTransition(label = "betaShimmer")
    val translate by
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
    return Brush.linearGradient(
        colors = listOf(sem.shimmerBase, sem.shimmerHighlight, sem.shimmerBase),
        start = Offset(translate, 0f),
        end = Offset(translate + 360f, 180f),
    )
}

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
