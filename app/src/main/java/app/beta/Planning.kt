package app.beta

import android.app.AlarmManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.*
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.*
import app.beta.ui.components.BetaCard
import app.beta.ui.components.BetaCategoryDonutChart
import app.beta.ui.components.BetaChip
import app.beta.ui.components.BetaDieCutSticker
import app.beta.ui.components.BetaEmptyState
import app.beta.ui.components.BetaOdometerMoneyText
import app.beta.ui.components.BetaSegmentedControl
import app.beta.ui.components.BetaSkeletonCard
import app.beta.ui.motion.BetaAnimatedCheckmark
import app.beta.ui.motion.BetaBreathingAura
import app.beta.ui.motion.BetaCountdownRing
import app.beta.ui.motion.BetaMiniConfettiBurst
import app.beta.ui.motion.BetaMotionDuration
import app.beta.ui.motion.BetaMotionEasing
import app.beta.ui.motion.BetaMotionSpec
import app.beta.ui.motion.BetaStrikethroughText
import app.beta.ui.motion.BetaTransitions
import app.beta.ui.motion.betaAnimateItem
import app.beta.ui.motion.betaSmoothContentSize
import app.beta.ui.motion.betaStaggeredItem
import app.beta.ui.motion.pressScale
import app.beta.ui.theme.BetaRadius
import app.beta.ui.theme.BetaSpacing
import app.beta.ui.theme.BetaThemeTokens
import app.beta.ui.theme.BetaTouchTarget
import java.time.*
import kotlin.math.abs
import kotlinx.coroutines.*
import kotlinx.serialization.json.*

@OptIn(ExperimentalMaterial3Api::class)
fun LazyListScope.planner(
    d: Desk,
    b: Obj,
    now: LocalDateTime,
    planDate: String?,
    model: ReadModel,
) {
    val visible = planDate ?: now.toLocalDate().toString()
    item("calendar") {
        Box(Modifier.betaStaggeredItem(0, "plan-cal")) {
            Schedule(d, model, now, visible)
        }
    }
    val start = dateKey(visible).atStartOfDay()
    val rows = model.days[start.toLocalDate()].orEmpty()
    val undoneCount = rows.count { it.text("done") != "true" }

    if (rows.isEmpty()) {
        item("clear") {
            Box(Modifier.betaStaggeredItem(1, "plan-empty-$visible")) {
                BetaEmptyState(
                    title = "ยังไม่มีนัดในวันนี้",
                    subtitle = "มาจดแผนหรือนัดสำคัญไว้ให้เบต้าช่วยเตือนกันค่ะ",
                    actionLabel = "＋  เพิ่มงานหรือนัด",
                    onAction = { d.addMeeting.value = true },
                    unclippedIllustration = true,
                    illustration = {
                        BetaDieCutSticker(
                            resId = chibiIds.getValue("beta_plan_0"),
                            contentDescription = "เบต้าสติกเกอร์หน้าวางแผน",
                            size = 104.dp,
                        )
                    },
                )
            }
        }
    }

    itemsIndexed(rows, key = { _, it -> "event" + it.text("id") }) { idx, e ->
        val t = telemetry
        val sem = BetaThemeTokens.semantic
        val reduceMotion = BetaThemeTokens.reduceMotion
        val haptic = LocalHapticFeedback.current
        val scope = rememberCoroutineScope()
        var changing by rememberSaveable { mutableStateOf(false) }
        var confettiTrigger by remember { mutableIntStateOf(0) }
        val isDone = e.text("done") == "true"
        val isCollision = e.text("id") in model.collisions
        val minsLeft = Duration.between(now, e.start()).toMinutes()
        val showRing = !isDone && minsLeft in 1L..120L

        fun proposeDone() {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            if (!isDone && undoneCount == 1) confettiTrigger += 1
            d.proposeEdit { book ->
                val next = book.upsert("appointments", e.change("done" to JsonPrimitive(true)))
                Proposal("เสร็จแล้ว • " + e.text("title"), next)
            }
        }

        fun proposeDelete() {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            d.proposeEdit { book ->
                val next = book.withRows("appointments", book.rows("appointments") - e)
                Proposal("ลบนัด • " + e.text("title"), next)
            }
        }

        val dismissState = rememberSwipeToDismissBoxState()

        Box(
            modifier =
                betaAnimateItem()
                    .fillMaxWidth()
                    .betaStaggeredItem(1 + idx, "plan-ev-" + e.text("id"))
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().betaSmoothContentSize(),
                verticalArrangement = Arrangement.spacedBy(BetaSpacing.xs),
            ) {
                if (e.start() < start) Tag("ต่อจากวันก่อน")

                SwipeToDismissBox(
                    state = dismissState,
                    onDismiss = { target ->
                        when (target) {
                            SwipeToDismissBoxValue.StartToEnd -> proposeDone()
                            SwipeToDismissBoxValue.EndToStart -> proposeDelete()
                            SwipeToDismissBoxValue.Settled -> Unit
                        }
                        scope.launch { dismissState.reset() }
                    },
                    backgroundContent = {
                        val direction = dismissState.dismissDirection
                        val swipeColorState =
                            animateColorAsState(
                                targetValue =
                                    when (direction) {
                                        SwipeToDismissBoxValue.StartToEnd -> sem.successContainer
                                        SwipeToDismissBoxValue.EndToStart -> sem.errorContainer
                                        else -> Color.Transparent
                                    },
                                animationSpec =
                                    BetaMotionSpec.enterTween(reduceMotion, BetaMotionDuration.short),
                                label = "swipeBg",
                            )
                        val align =
                            if (direction == SwipeToDismissBoxValue.StartToEnd) Alignment.CenterStart
                            else Alignment.CenterEnd
                        val shape = RoundedCornerShape(BetaRadius.md)
                        Box(
                            modifier =
                                Modifier.fillMaxSize()
                                    .clip(shape)
                                    .drawBehind {
                                        val r = BetaRadius.md.toPx()
                                        drawRoundRect(
                                            color = swipeColorState.value,
                                            cornerRadius = CornerRadius(r, r),
                                        )
                                    }
                                    .padding(horizontal = BetaSpacing.lg),
                            contentAlignment = align,
                        ) {
                            if (direction != SwipeToDismissBoxValue.Settled) {
                                Icon(
                                    imageVector =
                                        if (direction == SwipeToDismissBoxValue.StartToEnd)
                                            Icons.Outlined.Check
                                        else Icons.Outlined.Delete,
                                    contentDescription =
                                        if (direction == SwipeToDismissBoxValue.StartToEnd) "เสร็จแล้ว"
                                        else "ลบนัด",
                                    tint =
                                        if (direction == SwipeToDismissBoxValue.StartToEnd)
                                            sem.success
                                        else sem.error,
                                    modifier =
                                        Modifier.size(24.dp).graphicsLayer {
                                            val dragPx = runCatching { abs(dismissState.requireOffset()) }.getOrDefault(0f)
                                            val s = (0.72f + (dragPx / 180f).coerceIn(0f, 0.55f))
                                            scaleX = s
                                            scaleY = s
                                        },
                                )
                            }
                        }
                    },
                ) {
                    val cardSrc = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                    BetaCard(
                        containerColor = sem.lavenderContainer,
                        accentBorder =
                            when {
                                isCollision -> sem.warning.copy(alpha = 0.7f)
                                isDone -> sem.success.copy(alpha = 0.5f)
                                showRing -> t.accent.copy(alpha = 0.55f)
                                else -> null
                            },
                        padding = PaddingValues(horizontal = BetaSpacing.sm + 2.dp, vertical = BetaSpacing.sm),
                        onClick = { changing = !changing },
                        onClickLabel = "แก้ไขนัด ${e.text("title")}",
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(BetaSpacing.sm),
                        ) {
                            // Checkmark completion button (>=48dp touch target)
                            Box(
                                modifier =
                                    Modifier.size(BetaTouchTarget.min)
                                        .pressScale(cardSrc, 0.96f)
                                        .clip(CircleShape)
                                        .clickable(
                                            interactionSource = cardSrc,
                                            indication = null,
                                            onClickLabel = if (isDone) "ทำเสร็จแล้ว" else "ทำเครื่องหมายเสร็จ",
                                        ) {
                                            if (!isDone) proposeDone()
                                        },
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier =
                                        Modifier.size(28.dp)
                                            .clip(CircleShape)
                                            .background(if (isDone) sem.successContainer else t.surfaceRaised)
                                            .border(
                                                1.5.dp,
                                                if (isDone) sem.success else t.border,
                                                CircleShape,
                                            ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    BetaAnimatedCheckmark(
                                        checked = isDone,
                                        size = 18.dp,
                                        color = sem.success,
                                    )
                                }
                            }

                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(BetaSpacing.xs),
                                ) {
                                    Text(
                                        e.text("startTime"),
                                        color = sem.accentText,
                                        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                    )
                                    val cat = e.text("category")
                                    if (cat.isNotBlank()) {
                                        Text(
                                            cat,
                                            color = t.muted,
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                    }
                                }
                                BetaStrikethroughText(
                                    text = e.text("title"),
                                    struck = isDone,
                                    color = t.ink,
                                    struckColor = t.muted,
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                if (isCollision) {
                                    Text(
                                        "เวลาชนกัน • แตะนัดเพื่อย้าย",
                                        color = sem.warning,
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                }
                            }

                            if (showRing) {
                                BetaCountdownRing(
                                    fraction = (1f - minsLeft / 120f).coerceIn(0.05f, 1f),
                                    size = 44.dp,
                                    strokeWidth = 3.5.dp,
                                    color = if (minsLeft <= 15L) t.accent else sem.warning,
                                ) {
                                    Text(
                                        "${minsLeft}น",
                                        color = t.ink,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    )
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = changing,
                    enter = BetaTransitions.panelEnter(reduceMotion),
                    exit = BetaTransitions.panelExit(reduceMotion),
                ) {
                    BetaCard(padding = PaddingValues(BetaSpacing.md)) {
                        EventForm(d, now, e, e.text("date"))
                        Choices(listOf("เสร็จแล้ว", "ลบนัด")) { s ->
                            if (s == "ลบนัด") proposeDelete() else proposeDone()
                        }
                    }
                }
            }

            BetaMiniConfettiBurst(
                trigger = confettiTrigger,
                modifier = Modifier.matchParentSize(),
            )
        }
    }

    item("alarms") {
        BetaCard(modifier = Modifier.betaStaggeredItem(2 + rows.size, "plan-alarms")) {
            model.meetings
                .firstOrNull { it.row.text("title") == "เปลี่ยนท่า" && it.start > now }
                ?.row
                ?.let { next ->
                    val min = Duration.between(now, next.start()).toMinutes()
                    LiveBadge("พักเปลี่ยนท่าอีก $min นาที • ${next.text("startTime")}", active = true)
                }
            Link("เตือนเปลี่ยนท่าใน 30 นาที") {
                d.proposeEdit { book ->
                    propose(
                        IntentItem.Event(
                            "เปลี่ยนท่า",
                            LocalDateTime.now().plusMinutes(30).withNano(0),
                            length = 1,
                        ),
                        book,
                        now,
                    )
                }
            }
            AlarmPanel(d, now)
        }
    }

    itemsIndexed(b.rows("alarms"), key = { _, it -> "alarm" + it.text("id") }) { idx, alarm ->
        val t = telemetry
        val reduceMotion = BetaThemeTokens.reduceMotion
        val haptic = LocalHapticFeedback.current
        val enabled = alarm.text("enabled") == "true"
        val expired = alarm.number("once") in 1..System.currentTimeMillis()
        val isOn = enabled && !expired
        BetaCard(
            modifier =
                betaAnimateItem()
                    .betaStaggeredItem(idx, "alarm-card-" + alarm.text("id")),
            accentBorder = if (isOn) t.accent.copy(alpha = 0.45f) else null,
            padding = PaddingValues(horizontal = BetaSpacing.md, vertical = BetaSpacing.sm),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(BetaSpacing.sm),
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        alarm.text("time"),
                        color = if (isOn) t.ink else t.muted,
                        style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                    )
                    Text(
                        alarm.text("label") +
                            " • " +
                            (if (alarm["days"].toString() == "[]") "ครั้งเดียว"
                            else "วัน " + alarm["days"]),
                        color = t.muted,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Link("ลบ") {
                    d.proposeEdit { book ->
                        Proposal(
                            "ลบปลุก " + alarm.text("time"),
                            book.withRows("alarms", book.rows("alarms") - alarm),
                        )
                    }
                }
                Switch(
                    checked = isOn,
                    onCheckedChange = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        d.proposeEdit { book ->
                            val updated =
                                Obj(alarm - "once").change("enabled" to JsonPrimitive(!enabled || expired))
                            Proposal("เปลี่ยนนาฬิกา " + alarm.text("time"), book.upsert("alarms", updated))
                        }
                    },
                    modifier =
                        Modifier.semantics {
                            contentDescription = (if (isOn) "ปิด" else "เปิด") + "ปลุก " + alarm.text("time")
                        },
                    colors =
                        SwitchDefaults.colors(
                            checkedThumbColor = t.onAccent,
                            checkedTrackColor = t.accent,
                        ),
                )
            }
        }
    }

    item("export") {
        val save =
            rememberLauncherForActivityResult(CreateDocument("text/calendar")) {
                it?.let { uri -> d.export(uri, "", true) }
            }
        BetaCard(padding = PaddingValues(horizontal = BetaSpacing.md, vertical = BetaSpacing.xs)) {
            Link("ส่งออกนัดที่ยังเปิดอยู่เป็น .ics") { save.launch("beta-calendar.ics") }
        }
    }
}

@Composable
private fun Schedule(d: Desk, model: ReadModel, now: LocalDateTime, date: String) {
    val t = telemetry
    val reduceMotion = BetaThemeTokens.reduceMotion
    val haptic = LocalHapticFeedback.current
    val selected = dateKey(date)
    val weekStart = selected.minusDays(selected.dayOfWeek.value - 1L)
    var add by rememberSaveable { mutableStateOf(false) }
    val start by d.addMeeting.collectAsStateWithLifecycle()
    LaunchedEffect(start) {
        if (start) {
            add = true
            d.addMeeting.value = false
        }
    }
    val status by d.alarms.collectAsStateWithLifecycle()
    val columns =
        if (
            LocalConfiguration.current.screenWidthDp < 360 ||
                LocalDensity.current.fontScale > 1.35f
        )
            4
        else 7

    BetaCard(modifier = Modifier.betaSmoothContentSize()) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Link("‹  7 วัน") { d.setting("viewDate", selected.minusWeeks(1).toString()) }
            AnimatedContent(
                targetState = thaiDate(selected),
                transitionSpec = {
                    if (reduceMotion) {
                        fadeIn(tween(BetaMotionDuration.reducedFade)) togetherWith
                            fadeOut(tween(BetaMotionDuration.reducedFade))
                    } else {
                        fadeIn(tween(BetaMotionDuration.short)) togetherWith
                            fadeOut(tween(BetaMotionDuration.short))
                    }
                },
                label = "planDateLabel",
            ) { label ->
                Tag(label)
            }
            Link("7 วัน  ›") { d.setting("viewDate", selected.plusWeeks(1).toString()) }
        }

        // Swipeable HorizontalPager week strip (center page = current week's Monday)
        val anchorWeekStart = remember {
            now.toLocalDate().minusDays(now.toLocalDate().dayOfWeek.value - 1L)
        }
        val centerPage = 520
        val targetPage =
            (centerPage + java.time.temporal.ChronoUnit.WEEKS.between(anchorWeekStart, weekStart).toInt())
                .coerceIn(0, centerPage * 2)
        val pagerState = rememberPagerState(initialPage = targetPage, pageCount = { centerPage * 2 + 1 })
        val scope = rememberCoroutineScope()

        LaunchedEffect(targetPage) {
            if (pagerState.currentPage != targetPage) {
                pagerState.animateScrollToPage(targetPage)
            }
        }
        LaunchedEffect(pagerState.settledPage) {
            val deltaWeeks = pagerState.settledPage - centerPage
            val settledWeekStart = anchorWeekStart.plusWeeks(deltaWeeks.toLong())
            if (settledWeekStart != weekStart) {
                val dayOffset = selected.dayOfWeek.value - 1L
                d.setting("viewDate", settledWeekStart.plusDays(dayOffset).toString())
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth(),
            key = { page -> page },
        ) { page ->
            val currentWeekStart = anchorWeekStart.plusWeeks((page - centerPage).toLong())
            if (columns == 7) {
                val selectedDayIndex =
                    Duration.between(
                            currentWeekStart.atStartOfDay(),
                            selected.atStartOfDay(),
                        )
                        .toDays()
                        .toInt()
                        .coerceIn(0, 6)
                val selectedInThisWeek = selected in currentWeekStart..currentWeekStart.plusDays(6)
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val cellWidth = maxWidth / 7
                    val indicatorOffset =
                        animateDpAsState(
                            targetValue = cellWidth * selectedDayIndex,
                            animationSpec = BetaMotionSpec.smoothSpring(reduceMotion),
                            label = "dayCircleSlide",
                        )
                    // Gliding date selection pill (shown when selected date belongs to this week)
                    if (selectedInThisWeek) {
                        Box(
                            modifier =
                                Modifier.offset { IntOffset(indicatorOffset.value.roundToPx(), 0) }
                                    .width(cellWidth)
                                    .height(64.dp)
                                    .padding(horizontal = 2.dp)
                                    .clip(RoundedCornerShape(BetaRadius.md))
                                    .background(t.accent)
                        )
                    }
                    Row(Modifier.fillMaxWidth()) {
                        (0..6).forEach { i ->
                            val day = currentWeekStart.plusDays(i.toLong())
                            val pick = day == selected
                            val textColorState =
                                animateColorAsState(
                                    targetValue = if (pick) t.onAccent else t.ink,
                                    animationSpec =
                                        BetaMotionSpec.enterTween(reduceMotion, BetaMotionDuration.short),
                                    label = "dayTextColor",
                                )
                            val dayLabelStyle = MaterialTheme.typography.labelSmall
                            val dayNumStyle = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum")
                            Column(
                                Modifier.weight(1f)
                                    .height(64.dp)
                                    .semantics {
                                        contentDescription = thaiDate(day)
                                        this.selected = pick
                                    }
                                    .clip(RoundedCornerShape(BetaRadius.md))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        d.setting("viewDate", day.toString())
                                    }
                                    .padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                BasicText(
                                    text = listOf("จ", "อ", "พ", "พฤ", "ศ", "ส", "อา")[i],
                                    style = dayLabelStyle,
                                    color = { if (pick) textColorState.value else t.muted },
                                )
                                BasicText(
                                    text = day.dayOfMonth.toString(),
                                    style = dayNumStyle,
                                    color = { textColorState.value },
                                )
                                Spacer(
                                    Modifier.padding(top = 3.dp)
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (day in model.days) {
                                                if (pick) t.onAccent else t.accent
                                            } else Color.Transparent
                                        )
                                )
                            }
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(BetaSpacing.xs)) {
                    for (line in (0..6).chunked(columns)) Row(Modifier.fillMaxWidth()) {
                        line.forEach { i ->
                            val day = currentWeekStart.plusDays(i.toLong())
                            val pick = day == selected
                            val bgState =
                                animateColorAsState(
                                    targetValue = if (pick) t.accent else Color.Transparent,
                                    animationSpec =
                                        BetaMotionSpec.enterTween(reduceMotion, BetaMotionDuration.short),
                                    label = "compactDayBg",
                                )
                            val fg = if (pick) t.onAccent else t.ink
                            Column(
                                Modifier.weight(1f)
                                    .heightIn(min = BetaTouchTarget.min)
                                    .semantics {
                                        contentDescription = thaiDate(day)
                                        this.selected = pick
                                    }
                                    .clip(RoundedCornerShape(BetaRadius.md))
                                    .drawBehind {
                                        val r = BetaRadius.md.toPx()
                                        drawRoundRect(
                                            color = bgState.value,
                                            cornerRadius = CornerRadius(r, r),
                                        )
                                    }
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        d.setting("viewDate", day.toString())
                                    }
                                    .padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(listOf("จ", "อ", "พ", "พฤ", "ศ", "ส", "อา")[i], color = fg)
                                Text(day.dayOfMonth.toString(), fontWeight = FontWeight.Bold, color = fg)
                                Spacer(
                                    Modifier.padding(top = 3.dp)
                                        .size(5.dp)
                                        .background(
                                            if (day in model.days) fg else Color.Transparent,
                                            CircleShape,
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Tag(status)
            if (selected != now.toLocalDate()) {
                Link("กลับวันปัจจุบัน") { d.setting("viewDate", now.toLocalDate().toString()) }
            }
        }

        Action(if (add) "ปิดฟอร์ม" else "＋  เพิ่มงานหรือนัด") { add = !add }

        AnimatedVisibility(
            visible = add,
            enter = BetaTransitions.panelEnter(reduceMotion),
            exit = BetaTransitions.panelExit(reduceMotion),
        ) {
            key(date) { EventForm(d, now, null, date) }
        }

        SectionHeader("กำหนดการ")
    }
}

@Composable
private fun EventForm(d: Desk, now: LocalDateTime, e: Obj?, date: String) {
    val t = telemetry
    val reduceMotion = BetaThemeTokens.reduceMotion
    var title by
        if (e == null) draft(d, "event-" + date)
        else rememberSaveable(e) { mutableStateOf(e.text("title")) }
    var day by rememberSaveable { mutableStateOf(date) }
    var time by rememberSaveable { mutableStateOf(e?.text("startTime") ?: "09:00") }
    var length by rememberSaveable {
        mutableStateOf(
            e?.let { Duration.between(it.start(), it.end()).toMinutes().toString() } ?: "30"
        )
    }
    var before by rememberSaveable {
        mutableStateOf(e?.number("remindBeforeMins")?.toString() ?: "0")
    }
    var note by rememberSaveable { mutableStateOf(e?.text("note").orEmpty()) }
    var repeat by rememberSaveable { mutableStateOf("ครั้งเดียว") }
    var category by rememberSaveable { mutableStateOf(e?.text("category") ?: "นัด") }
    var showAdvanced by rememberSaveable(e) { mutableStateOf(e != null) }

    val arrowRotationState =
        animateFloatAsState(
            targetValue = if (showAdvanced) 180f else 0f,
            animationSpec = BetaMotionSpec.enterTween(reduceMotion, BetaMotionDuration.short),
            label = "eventAdvArrow",
        )

    Column(
        modifier = Modifier.fillMaxWidth().betaSmoothContentSize(),
        verticalArrangement = Arrangement.spacedBy(BetaSpacing.sm),
    ) {
        if (e == null)
            Choices(listOf("งาน", "นัด", "เวร", "ฝึก", "เตือน"), category) { category = it }
        Entry("ชื่อกิจกรรม", title) { title = it }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(BetaSpacing.xs)) {
            Box(Modifier.weight(1.3f)) { Entry("วันที่ ค.ศ. YYYY-MM-DD", day) { day = it } }
            Box(Modifier.weight(1f)) { Entry("เริ่ม HH:mm", time) { time = it } }
        }

        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .heightIn(min = BetaTouchTarget.min)
                    .clip(RoundedCornerShape(BetaRadius.sm))
                    .background(t.surfaceRaised)
                    .border(1.dp, t.borderSubtle, RoundedCornerShape(BetaRadius.sm))
                    .clickable { showAdvanced = !showAdvanced }
                    .padding(horizontal = BetaSpacing.sm),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "รายละเอียดเพิ่มเติม (ระยะเวลา • เตือน • ทำซ้ำ)",
                color = t.muted,
                style = MaterialTheme.typography.labelMedium,
            )
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowDown,
                contentDescription = if (showAdvanced) "ย่อรายละเอียด" else "ขยายรายละเอียด",
                tint = t.muted,
                modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = arrowRotationState.value },
            )
        }

        AnimatedVisibility(
            visible = showAdvanced,
            enter = BetaTransitions.panelEnter(reduceMotion),
            exit = BetaTransitions.panelExit(reduceMotion),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(BetaSpacing.sm)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(BetaSpacing.xs)) {
                    Box(Modifier.weight(1f)) { Entry("ระยะเวลา (นาที)", length) { length = it } }
                    Box(Modifier.weight(1f)) { Entry("เตือนล่วงหน้า (นาที)", before) { before = it } }
                }
                Entry("หมายเหตุ", note) { note = it }
                if (e == null)
                    Choices(listOf("ครั้งเดียว", "ทุกวัน 7 วัน", "ทุกสัปดาห์ 4 ครั้ง"), repeat) {
                        repeat = it
                    }
            }
        }

        Action(if (e == null) "ตรวจนัด" else "ตรวจเวลาใหม่") {
            d.proposeEdit(if (e == null) "event-" + date else null) { b ->
                val event =
                    IntentItem.Event(
                        title,
                        dateKey(day).atTime(timeKey(time)),
                        e,
                        category,
                        length.toLong(),
                    )
                val offsets =
                    when (repeat) {
                        "ทุกวัน 7 วัน" -> (0..6).toList()
                        "ทุกสัปดาห์ 4 ครั้ง" -> listOf(0, 7, 14, 21)
                        else -> listOf(0)
                    }
                val lead = before.toLong().also { require(it in 0L..525600L) }
                var model = b
                val summaries =
                    offsets.map { offset ->
                        val change =
                            propose(
                                event.copy(start = event.start.plusDays(offset.toLong())),
                                model,
                                now,
                            )
                        val row =
                            change.next
                                .rows("appointments")
                                .last()
                                .change(
                                    "remindBeforeMins" to JsonPrimitive(lead),
                                    "note" to JsonPrimitive(note),
                                )
                        model = model.upsert("appointments", row)
                        change.summary
                    }
                Proposal(summaries.joinToString("\n") + " • เตือนก่อน $lead นาที", model)
            }
        }
    }
}

@Composable
private fun AlarmPanel(d: Desk, now: LocalDateTime) {
    val t = telemetry
    val reduceMotion = BetaThemeTokens.reduceMotion
    var time by draft(d, "wake", "07:00")
    var days by rememberSaveable { mutableStateOf("") }
    val context = LocalContext.current
    val permission = rememberLauncherForActivityResult(RequestPermission()) { d.refresh() }
    var bedside by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier = Modifier.fillMaxWidth().betaSmoothContentSize(),
        verticalArrangement = Arrangement.spacedBy(BetaSpacing.xs),
    ) {
        HorizontalDivider(color = t.borderSubtle)
        Title("นาฬิกาปลุก")
        Text(
            "แจ้งเตือนในเครื่อง • เสียงขึ้นกับช่องแจ้งเตือนและระบบ",
            color = t.muted,
            style = MaterialTheme.typography.bodySmall,
        )
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(BetaSpacing.xs),
        ) {
            if (Build.VERSION.SDK_INT >= 33)
                BetaChip(
                    label = "อนุญาตแจ้งเตือน",
                    selected = false,
                    onClick = { permission.launch(android.Manifest.permission.POST_NOTIFICATIONS) },
                )
            if (
                Build.VERSION.SDK_INT >= 31 &&
                    !context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
            )
                BetaChip(
                    label = "ตั้งสิทธิ์เตือนตรงเวลา",
                    selected = false,
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(
                                    Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                    Uri.parse("package:" + context.packageName),
                                )
                            )
                        }
                    },
                )
        }
        var createAlarm by rememberSaveable { mutableStateOf(false) }
        Link(if (createAlarm) "ปิดฟอร์มปลุก" else "＋  ตั้งปลุกครั้งเดียวหรือซ้ำ") {
            createAlarm = !createAlarm
        }
        AnimatedVisibility(
            visible = createAlarm,
            enter = BetaTransitions.panelEnter(reduceMotion),
            exit = BetaTransitions.panelExit(reduceMotion),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(BetaSpacing.sm)) {
                Entry("เวลา HH:mm", time) { time = it }
                Tag(if (days.isBlank()) "ครั้งเดียว" else "ปลุกซ้ำ")
                val labels = listOf("อา", "จ", "อ", "พ", "พฤ", "ศ", "ส")
                Choices(labels.mapIndexed { i, s -> if (i.toString() in days) "✓ $s" else s }) { s ->
                    val i = labels.indexOf(s.removePrefix("✓ ")).toString()
                    days = if (i in days) days.replace(i, "") else days + i
                }
                Action("ตรวจเวลาปลุก") {
                    d.proposeEdit { book ->
                        val tVal = timeKey(time)
                        val row = buildJsonObject {
                            put("id", opId())
                            put("time", time)
                            put("label", "ปลุก")
                            put("enabled", true)
                            put("days", JsonArray(days.map { JsonPrimitive(it.digitToInt()) }))
                            if (days.isEmpty()) {
                                var next = now.with(tVal)
                                if (next <= LocalDateTime.now()) next = next.plusDays(1)
                                put(
                                    "once",
                                    next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
                                )
                            }
                        }
                        Proposal(
                            "ปลุก $time " + days.map { labels[it.digitToInt()] }.joinToString(),
                            book.upsert("alarms", row),
                        )
                    }
                }
            }
        }
        Link(if (bedside) "ปิดข้างเตียง" else "นาฬิกาข้างเตียง") { bedside = !bedside }
        if (bedside)
            androidx.compose.ui.window.Dialog(
                onDismissRequest = { bedside = false },
                properties =
                    androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
            ) {
                val view = LocalView.current
                DisposableEffect(view) {
                    val old = view.keepScreenOn
                    view.keepScreenOn = true
                    onDispose { view.keepScreenOn = old }
                }
                Column(
                    Modifier.fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF140E1C), Color(0xFF1E1626), Color(0xFF140E1C))
                            )
                        )
                        .safeDrawingPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(BetaSpacing.lg),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(BetaSpacing.md, Alignment.CenterVertically),
                ) {
                    LiveBadge("BEDSIDE MODE • เปิดหน้าจอค้างไว้", active = true, color = t.accent)
                    BetaBreathingAura(
                        thinking = false,
                        modifier = Modifier.size(136.dp),
                        accentColor = t.accent,
                    ) {
                        Portrait("plan", slot(Clock.systemDefaultZone()), 116)
                    }
                    Text(
                        thaiDate(now.toLocalDate()),
                        color = Color(0xFFD4BDD0),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    val size =
                        (minOf(76f, LocalConfiguration.current.screenWidthDp / 4.4f) /
                                LocalDensity.current.fontScale)
                            .sp
                    Text(
                        now.toLocalTime().toString().take(5),
                        fontFamily = FontFamily.Monospace,
                        fontSize = size,
                        lineHeight = size * 1.4f,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFF6E9F0),
                    )
                    Action("ปิดข้างเตียง") { bedside = false }
                }
            }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
fun LazyListScope.finance(
    d: Desk,
    b: Obj,
    now: LocalDateTime,
    prefs: Prefs,
    model: ReadModel,
    filter: MoneyFilter,
    balance: Balance?,
) {
    val valid = filter.valid
    val period = filter.period
    val category = filter.category
    val filtered = balance?.rows.orEmpty()

    item("totals") {
        val t = telemetry
        val sem = BetaThemeTokens.semantic
        val reduceMotion = BetaThemeTokens.reduceMotion
        var query by draft(d, "search")
        var show by rememberSaveable { mutableStateOf(false) }
        val plus = balance?.plus ?: 0L
        val minus = balance?.minus ?: 0L
        val net = plus - minus

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(BetaSpacing.sm),
        ) {
            // Summary Hero Card
            BetaCard(
                modifier = Modifier.betaStaggeredItem(0, "fin-summary").betaSmoothContentSize(),
                containerColor = sem.lavenderContainer,
                accentBorder = if (balance != null && net < 0) sem.error.copy(alpha = 0.45f) else null,
            ) {
                BetaSegmentedControl(
                    labels = listOf("วันนี้", "เดือนนี้", "ทั้งหมด", "เลือกช่วง"),
                    selected = period,
                    onSelect = { d.setting("period", it) },
                )
                AnimatedVisibility(
                    visible = period == "เลือกช่วง",
                    enter = BetaTransitions.panelEnter(reduceMotion),
                    exit = BetaTransitions.panelExit(reduceMotion),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(BetaSpacing.xs)) {
                        var a by draft(d, "from")
                        var z by draft(d, "until")
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(BetaSpacing.xs),
                        ) {
                            Box(Modifier.weight(1f)) { Entry("จาก YYYY-MM-DD", a) { a = it } }
                            Box(Modifier.weight(1f)) { Entry("ถึง YYYY-MM-DD", z) { z = it } }
                        }
                        if (!valid) {
                            Text(
                                "ระบุช่วงวันที่ให้ครบ",
                                color = sem.warning,
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                }

                Tag("สุทธิ • $period")
                if (balance == null) {
                    BetaSkeletonCard(lines = 2)
                } else {
                    BetaOdometerMoneyText(
                        amountSatang = net,
                        color =
                            when {
                                net > 0L -> sem.success
                                net < 0L -> sem.error
                                else -> t.ink
                            },
                        style = MaterialTheme.typography.displaySmall,
                    )
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(BetaSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TelemetryStat(
                            label = "รายรับ",
                            value = money(plus),
                            unit = "฿",
                            valueColor = sem.success,
                            modifier = Modifier.weight(1f),
                        )
                        Box(Modifier.width(1.dp).height(34.dp).background(t.border))
                        TelemetryStat(
                            label = "รายจ่าย",
                            value = money(minus),
                            unit = "฿",
                            valueColor = sem.accentText,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                Action(if (show) "ปิดฟอร์ม" else "＋  บันทึกรายการ") { show = !show }
                val initialFormKey = remember { prefs["financeForm"] }
                var recentFinanceSaved by remember { mutableStateOf(false) }
                LaunchedEffect(prefs["financeForm"]) {
                    if (prefs["financeForm"] != initialFormKey && !prefs["financeForm"].isNullOrBlank()) {
                        recentFinanceSaved = true
                        delay(1400L)
                        recentFinanceSaved = false
                    }
                }
                AnimatedVisibility(
                    visible = show,
                    enter = BetaTransitions.panelEnter(reduceMotion),
                    exit = BetaTransitions.panelExit(reduceMotion),
                ) {
                    key(prefs["financeForm"]) {
                        MoneyForm(d, null, now, recentSaveSuccess = recentFinanceSaved)
                    }
                }
            }

            // Category Donut Chart (progressive drawArc sweep on screen entrance)
            if (balance != null && filtered.isNotEmpty()) {
                BetaCategoryDonutChart(
                    rows = filtered,
                    modifier = Modifier.betaStaggeredItem(1, "fin-donut"),
                )
            }

            // Search & Filter Card
            BetaCard(
                modifier = Modifier.betaStaggeredItem(2, "fin-filter").betaSmoothContentSize(),
                padding = PaddingValues(BetaSpacing.md),
            ) {
                Entry("ค้นหารายการ", query) { query = it }
                Choices(listOf("ทุกหมวด") + model.categories, category) { d.setting("filter", it) }
                Tag("พบ ${filtered.size} รายการ • ปัดซ้ายลบ • ปัดขวาแก้ไข")
            }
        }
    }

    if (balance == null) {
        item("fin-loading") { BetaSkeletonCard(lines = 3) }
    } else if (filtered.isEmpty()) {
        item("fin-empty") {
            val hasFilter =
                filter.category != "ทุกหมวด" || prefs["search"].orEmpty().isNotBlank() || filter.period != "ทั้งหมด"
            Box(Modifier.betaStaggeredItem(2, "fin-empty-box")) {
                BetaEmptyState(
                    title = "ไม่พบรายการในช่วงที่เลือก",
                    subtitle =
                        if (hasFilter) "ลองล้างตัวกรองหรือสลับช่วงเวลาเพื่อดูรายการอื่นค่ะ"
                        else "เริ่มบันทึกรายรับ-รายจ่ายหรืออ่านสลิปจากปุ่มด้านบนได้เลยค่ะ",
                    actionLabel = if (hasFilter) "แสดงทั้งหมด" else null,
                    onAction =
                        if (hasFilter) {
                            {
                                d.setting("period", "ทั้งหมด")
                                d.setting("filter", "ทุกหมวด")
                                d.setting("search", "")
                            }
                        } else null,
                    illustration = {
                        BetaDieCutSticker(
                            resId = chibiIds.getValue("beta_finance_0"),
                            contentDescription = "เบต้าสติกเกอร์หน้าการเงิน",
                            size = 100.dp,
                        )
                    },
                )
            }
        }
    }

    itemsIndexed(filtered, key = { idx, it -> "tx-" + it.text("id").ifBlank { idx.toString() } }) { idx, row ->
        val t = telemetry
        val sem = BetaThemeTokens.semantic
        val reduceMotion = BetaThemeTokens.reduceMotion
        val haptic = LocalHapticFeedback.current
        val scope = rememberCoroutineScope()
        var detail by rememberSaveable { mutableStateOf(false) }
        var editing by rememberSaveable { mutableStateOf(false) }
        val isExpense = row.text("type") == "expense"

        fun proposeDeleteRow() {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            d.proposeEdit { book ->
                Proposal(
                    "ลบ " + money(row.number("amount")) + " บาท",
                    book.withRows("financeEntries", book.rows("financeEntries") - row),
                )
            }
        }

        val dismissState = rememberSwipeToDismissBoxState()

        Box(
            modifier =
                betaAnimateItem()
                    .fillMaxWidth()
                    .betaStaggeredItem(2 + idx, "fin-row-" + row.text("id"))
        ) {
            SwipeToDismissBox(
                state = dismissState,
                onDismiss = { target ->
                    when (target) {
                        SwipeToDismissBoxValue.EndToStart -> proposeDeleteRow()
                        SwipeToDismissBoxValue.StartToEnd -> {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            detail = true
                            editing = true
                        }
                        SwipeToDismissBoxValue.Settled -> Unit
                    }
                    scope.launch { dismissState.reset() }
                },
                backgroundContent = {
                    val direction = dismissState.dismissDirection
                    val swipeColorState =
                        animateColorAsState(
                            targetValue =
                                when (direction) {
                                    SwipeToDismissBoxValue.StartToEnd -> sem.successContainer
                                    SwipeToDismissBoxValue.EndToStart -> sem.errorContainer
                                    else -> Color.Transparent
                                },
                            animationSpec = BetaMotionSpec.enterTween(reduceMotion, BetaMotionDuration.short),
                            label = "finSwipeBg",
                        )
                    val align =
                        if (direction == SwipeToDismissBoxValue.StartToEnd) Alignment.CenterStart
                        else Alignment.CenterEnd
                    val shape = RoundedCornerShape(BetaRadius.md)
                    Box(
                        modifier =
                            Modifier.fillMaxSize()
                                .clip(shape)
                                .drawBehind {
                                    val r = BetaRadius.md.toPx()
                                    drawRoundRect(
                                        color = swipeColorState.value,
                                        cornerRadius = CornerRadius(r, r),
                                    )
                                }
                                .padding(horizontal = BetaSpacing.lg),
                        contentAlignment = align,
                    ) {
                        if (direction != SwipeToDismissBoxValue.Settled) {
                            Icon(
                                imageVector =
                                    if (direction == SwipeToDismissBoxValue.StartToEnd) Icons.Outlined.Edit
                                    else Icons.Outlined.Delete,
                                contentDescription =
                                    if (direction == SwipeToDismissBoxValue.StartToEnd) "แก้ไขรายการ"
                                    else "ลบรายการ",
                                tint =
                                    if (direction == SwipeToDismissBoxValue.StartToEnd) sem.success
                                    else sem.error,
                                modifier =
                                    Modifier.size(24.dp).graphicsLayer {
                                        val dragPx = runCatching { abs(dismissState.requireOffset()) }.getOrDefault(0f)
                                        val s = (0.72f + (dragPx / 180f).coerceIn(0f, 0.55f))
                                        scaleX = s
                                        scaleY = s
                                    },
                            )
                        }
                    }
                },
            ) {
                BetaCard(
                    modifier = Modifier.betaSmoothContentSize(),
                    containerColor = sem.lavenderContainer,
                    padding = PaddingValues(BetaSpacing.md),
                    onClick = { detail = !detail },
                    onClickLabel = "ดูรายละเอียดรายการ ${row.text("category")}",
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(BetaSpacing.sm),
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                row.text("date") + " • " + row.text("time"),
                                color = t.muted,
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            )
                            Text(
                                row.text("category") +
                                    row.text("note").takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty(),
                                color = t.ink,
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                        Text(
                            (if (isExpense) "−" else "+") + money(row.number("amount")),
                            color = if (isExpense) sem.accentText else sem.success,
                            style =
                                MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum",
                                ),
                        )
                    }

                    AnimatedVisibility(
                        visible = detail,
                        enter = BetaTransitions.panelEnter(reduceMotion),
                        exit = BetaTransitions.panelExit(reduceMotion),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(BetaSpacing.xs)) {
                            HorizontalDivider(color = t.borderSubtle)
                            val meta =
                                listOf("sender", "recipient", "reference")
                                    .map { row.text(it) }
                                    .filter { it.isNotBlank() }
                                    .joinToString(" • ")
                            if (meta.isNotBlank()) {
                                Text(meta, color = t.muted, style = MaterialTheme.typography.bodySmall)
                            }
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Link(if (editing) "ปิดการแก้ไข" else "แก้ไขรายการ") { editing = !editing }
                                Link("ลบรายการ") { proposeDeleteRow() }
                            }
                            AnimatedVisibility(
                                visible = editing,
                                enter = BetaTransitions.panelEnter(reduceMotion),
                                exit = BetaTransitions.panelExit(reduceMotion),
                            ) {
                                key(row) { MoneyForm(d, row, now) }
                            }
                        }
                    }
                }
            }
        }
    }
}
