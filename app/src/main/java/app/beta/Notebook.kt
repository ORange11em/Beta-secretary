package app.beta

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Create
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.*
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.*
import app.beta.ui.components.BetaCard
import app.beta.ui.components.BetaChip
import app.beta.ui.components.BetaEmptyState
import app.beta.ui.components.BetaOutlinedButton
import app.beta.ui.components.BetaPrimaryButton
import app.beta.ui.components.BetaTextField
import app.beta.ui.motion.BetaBreathingAura
import app.beta.ui.motion.BetaCountdownRing
import app.beta.ui.motion.BetaMotionDuration
import app.beta.ui.motion.BetaMotionEasing
import app.beta.ui.motion.BetaMotionSpec
import app.beta.ui.motion.BetaStreamingText
import app.beta.ui.motion.BetaTransitions
import app.beta.ui.motion.BetaTypingDots
import app.beta.ui.motion.LocalThemeReveal
import app.beta.ui.motion.betaErrorShake
import app.beta.ui.motion.betaPressScale
import app.beta.ui.motion.betaSmoothContentSize
import app.beta.ui.motion.betaStaggeredItem
import app.beta.ui.theme.BetaRadius
import app.beta.ui.theme.BetaSpacing
import app.beta.ui.theme.BetaThemeTokens
import app.beta.ui.theme.BetaTouchTarget
import app.beta.ui.theme.BetaUiThemePrefs
import java.time.*
import kotlinx.coroutines.*
import kotlinx.serialization.json.*

typealias Prefs = Map<String, String>

@Composable
fun Stack(content: @Composable ColumnScope.() -> Unit) =
    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(BetaSpacing.sm),
        content = content,
    )

private data class WelcomeSlide(
    val badge: String,
    val title: String,
    val subtitle: String,
    val page: String,
)

fun LazyListScope.today(
    d: Desk,
    b: Obj,
    prefs: Prefs,
    now: LocalDateTime,
    slot: Int,
    go: Go,
    model: ReadModel,
) {
    val date = now.toLocalDate().toString()
    val day = b.day(date)
    val first = prefs["started"] != "1"
    val agenda = model.next(now)
    val primary = agenda.firstOrNull()
    if (first) {
        item("welcome-hero") {
            val t = telemetry
            val reduceMotion = BetaThemeTokens.reduceMotion
            val slides = remember {
                listOf(
                    WelcomeSlide(
                        badge = "BETA • สมุดนัดส่วนตัว",
                        title = "สวัสดีค่ะ เบต้าเอง",
                        subtitle = "มาจัดวันของเราให้ง่ายขึ้นกันนะคะ",
                        page = "today",
                    ),
                    WelcomeSlide(
                        badge = "PLAN & FINANCE",
                        title = "นัด เตือน และการเงิน",
                        subtitle = "เก็บทุกอย่างในเครื่อง และถามยืนยันก่อนบันทึกเสมอ",
                        page = "plan",
                    ),
                    WelcomeSlide(
                        badge = "WELLNESS & AI",
                        title = "โค้ชฝึกและสแกนอาหาร",
                        subtitle = "จับเวลาพัก อ่านฉลาก 7-11 และดูแลตัวเองครบในที่เดียว",
                        page = "workout",
                    ),
                )
            }
            val pagerState = rememberPagerState(pageCount = { slides.size })
            val shape = RoundedCornerShape(BetaRadius.xl)
            val largeFont = LocalDensity.current.fontScale >= 1.5f

            Column(
                Modifier.fillMaxWidth().padding(top = BetaSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(BetaSpacing.md),
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxWidth().betaStaggeredItem(0, "welcome-pager"),
                    pageSpacing = BetaSpacing.sm,
                ) { pageIdx ->
                    val slide = slides[pageIdx]
                    val pageOffset =
                        ((pagerState.currentPage - pageIdx) + pagerState.currentPageOffsetFraction)
                            .coerceIn(-1f, 1f)
                    val portraitShiftPx =
                        if (reduceMotion) 0f else with(LocalDensity.current) { (pageOffset * 28.dp.toPx()) }
                    val textShiftPx =
                        if (reduceMotion) 0f else with(LocalDensity.current) { (pageOffset * 14.dp.toPx()) }

                    Box(
                        Modifier.fillMaxWidth()
                            .heightIn(min = if (largeFont) 300.dp else 348.dp)
                            .clip(shape)
                            .background(
                                if (t.dark)
                                    Brush.verticalGradient(
                                        listOf(t.surfaceRaised, t.surface, t.bg)
                                    )
                                else
                                    Brush.verticalGradient(
                                        listOf(t.surface, t.surfaceRaised.copy(alpha = 0.7f))
                                    )
                            )
                            .border(1.dp, t.border, shape)
                    ) {
                        // Layer 1: Parallax radial glow background
                        Canvas(Modifier.matchParentSize()) {
                            val glowOffsetX = if (reduceMotion) 0f else -pageOffset * size.width * 0.22f
                            drawRect(
                                brush =
                                    Brush.radialGradient(
                                        listOf(
                                            t.accent.copy(alpha = if (t.dark) 0.28f else 0.14f),
                                            Color.Transparent,
                                        ),
                                        center =
                                            androidx.compose.ui.geometry.Offset(
                                                size.width * 0.5f + glowOffsetX,
                                                size.height * 0.42f,
                                            ),
                                        radius = size.width * 0.65f,
                                    )
                            )
                        }
                        Box(Modifier.align(Alignment.TopCenter).padding(top = 18.dp)) {
                            LiveBadge(slide.badge)
                        }
                        // Layer 2: Parallax Beta character
                        Box(
                            Modifier.align(Alignment.BottomCenter)
                                .padding(bottom = 64.dp)
                                .graphicsLayer { translationX = portraitShiftPx },
                            contentAlignment = Alignment.BottomCenter,
                        ) {
                            Avatar(slide.page, slot, if (largeFont) 172 else 216) { go("chat") }
                        }
                        Box(
                            Modifier.fillMaxWidth()
                                .height(152.dp)
                                .align(Alignment.BottomCenter)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Transparent,
                                            t.bg.copy(alpha = 0.96f),
                                        )
                                    )
                                )
                        )
                        // Layer 3: Foreground copy with gentle parallax
                        Column(
                            Modifier.align(Alignment.BottomCenter)
                                .graphicsLayer { translationX = textShiftPx }
                                .padding(horizontal = 20.dp, vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(BetaSpacing.xxs),
                        ) {
                            Text(
                                slide.title,
                                color = t.ink,
                                style = MaterialTheme.typography.displaySmall,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                slide.subtitle,
                                color = t.muted,
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }

                // Elastic expanding page indicator
                Row(
                    modifier = Modifier.fillMaxWidth().betaStaggeredItem(1, "welcome-dots"),
                    horizontalArrangement = Arrangement.spacedBy(BetaSpacing.xs, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(slides.size) { idx ->
                        val active = pagerState.currentPage == idx
                        val dotWidth by
                            animateDpAsState(
                                targetValue = if (active) 26.dp else 8.dp,
                                animationSpec = BetaMotionSpec.tactileSpring(reduceMotion),
                                label = "welcomeDotW",
                            )
                        val dotColor by
                            animateColorAsState(
                                targetValue = if (active) t.accent else t.border,
                                animationSpec =
                                    BetaMotionSpec.enterTween(reduceMotion, BetaMotionDuration.short),
                                label = "welcomeDotC",
                            )
                        Box(
                            Modifier.width(dotWidth)
                                .height(8.dp)
                                .clip(RoundedCornerShape(BetaRadius.pill))
                                .background(dotColor)
                        )
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth().betaStaggeredItem(2, "welcome-cta"),
                    verticalArrangement = Arrangement.spacedBy(BetaSpacing.sm),
                ) {
                    Action("เริ่มด้วยสมุดเปล่า") { d.setting("started", "1") }
                    BetaOutlinedButton("นำเข้าจาก Orange Fit", onClick = { go("backup") })
                    Text(
                        "เก็บข้อมูลในเครื่อง • ไม่มีบัญชีออนไลน์",
                        Modifier.fillMaxWidth(),
                        color = t.muted,
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
        return
    }

    item("hello") {
        val t = telemetry
        val haptic = LocalHapticFeedback.current
        val greeting =
            listOf("อรุณสวัสดิ์", "สวัสดี", "เย็นแล้ว", "พักกันเถอะ", "ราตรีสวัสดิ์")[slot] +
                prefs["name"].orEmpty().let { if (it.isNotBlank()) " $it" else "" } +
                "ค่ะ"
        val w = day.obj("workout")
        val progId = routine(now.toLocalDate(), w)
        val level = prefs["level"] ?: "ปานกลาง"
        val sets = when (level) { "หนัก" -> 4; "เบา" -> 2; else -> 3 }
        val ids = setIds(progId, sets)
        val checks = w.obj("checks")
        val doneChecks = ids.count { checks.text(it) == "true" }
        val waterText = day.text("waterMl").takeIf { it.isNotBlank() } ?: "0"
        val stepsText = day.text("steps").takeIf { it.isNotBlank() } ?: "—"

        Box(Modifier.betaStaggeredItem(0, "today-hero")) {
            BetaHeroCard(
                page = "today",
                slot = slot,
                badge = greeting,
                title =
                    if (primary == null) "วันนี้อยากเริ่มจากอะไรดีคะ"
                    else "เตรียมตัวสำหรับนัดถัดไปกันค่ะ",
                subtitle = "โปรแกรมวันนี้ • ${programs.getValue(progId)}",
                actionLabel = "คุยกับเบต้า",
                onAction = { go("chat") },
                onPortraitClick = { go("chat") },
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(BetaSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val waterSrc = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                    Box(
                        Modifier.weight(1f)
                            .heightIn(min = BetaTouchTarget.min)
                            .betaPressScale(waterSrc)
                            .clip(RoundedCornerShape(BetaRadius.sm))
                            .clickable(
                                interactionSource = waterSrc,
                                indication = null,
                                onClickLabel = "เปิดหน้าบันทึกน้ำดื่ม",
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                go("water")
                            }
                            .padding(vertical = BetaSpacing.xxs),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        TelemetryStat(
                            label = "น้ำดื่ม",
                            value = waterText,
                            unit = "มล.",
                        )
                    }
                    Box(Modifier.width(1.dp).height(38.dp).background(t.border))
                    val workoutSrc = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                    Box(
                        Modifier.weight(1f)
                            .heightIn(min = BetaTouchTarget.min)
                            .betaPressScale(workoutSrc)
                            .clip(RoundedCornerShape(BetaRadius.sm))
                            .clickable(
                                interactionSource = workoutSrc,
                                indication = null,
                                onClickLabel = "เปิดหน้าฝึก",
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                go("workout")
                            }
                            .padding(vertical = BetaSpacing.xxs),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        TelemetryStat(
                            label = programs.getValue(progId),
                            value = "$doneChecks/${ids.size}",
                            valueColor = if (doneChecks > 0 && doneChecks == ids.size) t.lime else t.ink,
                        )
                    }
                    Box(Modifier.width(1.dp).height(38.dp).background(t.border))
                    val stepsSrc = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                    Box(
                        Modifier.weight(1f)
                            .heightIn(min = BetaTouchTarget.min)
                            .betaPressScale(stepsSrc)
                            .clip(RoundedCornerShape(BetaRadius.sm))
                            .clickable(
                                interactionSource = stepsSrc,
                                indication = null,
                                onClickLabel = "เปิดหน้าสุขภาพ",
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                go("health")
                            }
                            .padding(vertical = BetaSpacing.xxs),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        TelemetryStat(
                            label = "ก้าวเดิน",
                            value = stepsText,
                        )
                    }
                }
            }
        }
    }

    item("focus") {
        val t = telemetry
        Box(Modifier.betaStaggeredItem(1, "today-focus")) {
            if (primary == null) {
                BetaEmptyState(
                    title = "ยังไม่มีนัดถัดไปในตอนนี้",
                    subtitle = "วางแผนงานหรือนัดหมายของวันนี้ไว้ให้เบต้าช่วยเตือนได้เลยค่ะ",
                    actionLabel = "＋  เพิ่มกิจกรรม",
                    onAction = {
                        d.setting("viewDate", date)
                        d.addMeeting.value = true
                        go("plan")
                    },
                )
            } else {
                val minsLeft = Duration.between(now, primary.start()).toMinutes()
                val showCountdown = minsLeft in 1L..120L
                val isNow = primary.start() <= now
                TelemetryCard(accentBorder = if (isNow || showCountdown) t.accent else null) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(BetaSpacing.xs),
                        ) {
                            LiveBadge(
                                if (isNow) "กำลังถึงเวลา"
                                else "นัดถัดไป • " + thaiDate(primary.start().toLocalDate()),
                                active = isNow || showCountdown,
                            )
                            TelemetryStat(
                                label = "TIME",
                                value = primary.text("startTime"),
                                large = true,
                            )
                        }
                        if (showCountdown) {
                            BetaCountdownRing(
                                fraction = (1f - minsLeft / 120f).coerceIn(0.05f, 1f),
                                size = 60.dp,
                                strokeWidth = 5.dp,
                                color = if (minsLeft <= 15L) t.accent else t.amber,
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        "$minsLeft",
                                        color = t.ink,
                                        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                    )
                                    Text(
                                        "นาที",
                                        color = t.muted,
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                }
                            }
                        }
                    }
                    Title(primary.text("title"))
                    Action("เปิดในตาราง") {
                        d.setting("viewDate", primary.text("date"))
                        go("plan")
                    }
                }
            }
        }
    }

    val upcoming = agenda.drop(1)
    itemsIndexed(upcoming, key = { _, it -> "next" + it.text("id") }) { idx, it ->
        Box(Modifier.animateItem().betaStaggeredItem(2 + idx, "today-up-" + it.text("id"))) {
            Timeline(it) {
                d.setting("viewDate", it.text("date"))
                go("plan")
            }
        }
    }

    item("pins") {
        val t = telemetry
        val haptic = LocalHapticFeedback.current
        val pins =
            prefs["pins"]?.split(",")?.filter { it in modules }
                ?: listOf("water", "workout", "food")
        Box(Modifier.betaStaggeredItem(2 + upcoming.size, "today-pins")) {
            TelemetryCard {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "ทางลัดของฉัน",
                        color = t.muted,
                        style = MaterialTheme.typography.labelSmall,
                    )
                    Link("จัดทางลัด") { go("profile") }
                }
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(BetaSpacing.xs),
                    verticalArrangement = Arrangement.spacedBy(BetaSpacing.xs),
                ) {
                    pins.forEach { key ->
                        val pinSrc = remember(key) { androidx.compose.foundation.interaction.MutableInteractionSource() }
                        val shape = RoundedCornerShape(BetaRadius.sm)
                        Box(
                            modifier =
                                Modifier.heightIn(min = BetaTouchTarget.min)
                                    .betaPressScale(pinSrc)
                                    .clip(shape)
                                    .background(t.surfaceRaised, shape)
                                    .border(1.dp, t.border, shape)
                                    .clickable(
                                        interactionSource = pinSrc,
                                        indication = null,
                                    ) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        go(key)
                                    }
                                    .padding(horizontal = BetaSpacing.md, vertical = BetaSpacing.sm),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                titles.getValue(key),
                                color = t.ink,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                }
                Text(
                    "น้ำดื่มวันนี้ • " +
                        (day.text("waterMl").takeIf { it.isNotBlank() }?.plus(" มล.")
                            ?: "ยังไม่ได้บันทึก"),
                    color = t.muted,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
fun Timeline(e: Obj, click: () -> Unit) {
    val t = telemetry
    val haptic = LocalHapticFeedback.current
    val source = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val shape = RoundedCornerShape(BetaRadius.md)
    Row(
        Modifier.fillMaxWidth()
            .heightIn(min = BetaTouchTarget.min)
            .betaPressScale(source, pressedScale = 0.98f)
            .clip(shape)
            .background(t.surface, shape)
            .border(1.dp, t.borderSubtle, shape)
            .clickable(
                interactionSource = source,
                indication = null,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    click()
                },
            )
            .padding(horizontal = BetaSpacing.md, vertical = BetaSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.widthIn(min = 72.dp)) {
            Text(
                e.text("startTime"),
                color = BetaThemeTokens.semantic.accentText,
                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
            )
            Text(e.text("date").drop(5), color = t.muted, style = MaterialTheme.typography.bodySmall)
        }
        Box(Modifier.width(3.dp).height(36.dp).background(t.accent, RoundedCornerShape(BetaRadius.pill)))
        Text(
            e.text("title"),
            Modifier.weight(1f).padding(start = BetaSpacing.md),
            color = t.ink,
            style = MaterialTheme.typography.titleMedium,
        )
    }
}

@Composable
fun Chat(
    d: Desk,
    b: Obj,
    prefs: Prefs,
    now: LocalDateTime,
    context: String,
    slot: Int,
    model: ReadModel,
) {
    val t = telemetry
    val reduceMotion = BetaThemeTokens.reduceMotion
    val haptic = LocalHapticFeedback.current
    val busy by d.busy.collectAsStateWithLifecycle()
    var message by draft(d, "chat")
    var operation by rememberSaveable { mutableStateOf(opId()) }
    val nearest = remember(model, now) { model.near(now) }
    val gap = nearest?.let { Duration.between(now, it.start()).toMinutes() }
    val latestReply = prefs["reply"] ?: "ยังไม่มีข้อความ"
    val hasReply = !prefs["reply"].isNullOrBlank()

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(BetaSpacing.sm),
    ) {
        // 1. Assistant Header Card with Breathing / Thinking Aura
        val hint =
            when {
                gap != null && gap in 6..60 ->
                    "ก่อนนัด ${nearest.text("startTime")} มี $gap นาที ยังไม่รวมเวลาเดินทาง จะยืดตัว 5 นาทีหรือพักก่อนดีคะ"
                context in listOf("food", "workout", "health", "progress") ->
                    when (context) {
                        "food" -> "พิมพ์ “กินแล้ว ข้าวต้ม 250 kcal” หรือถาม “อาหารวันนี้” ได้นะคะ"
                        "workout" -> "ลองถาม “การฝึกวันนี้” เพื่อดูตาราง Femboy ค่ะ"
                        "health" -> "พิมพ์ “เดินแล้ว 3000 ก้าว” เพื่อบันทึกยอดรวมวันนี้ค่ะ"
                        else -> "พิมพ์ “สรุปสัปดาห์” เพื่อทบทวนกันค่ะ"
                    }
                context == "finance" -> "พิมพ์ “จ่ายค่าเน็ตแล้ว 599 บาท” เพื่อร่างรายจ่ายได้ค่ะ"
                context == "plan" -> "ลองพิมพ์ “พรุ่งนี้เก้าโมงเตือนส่งงาน” ดูนะคะ"
                else -> "บอกเบต้าได้เลยค่ะ เช่น ดื่มน้ำไป 2 ขวด ขวดละ 600 มล."
            }

        BetaCard(
            modifier = Modifier.betaStaggeredItem(0, "chat-header"),
            accentBorder = if (busy) t.accent.copy(alpha = 0.65f) else null,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(BetaSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BetaBreathingAura(
                    thinking = busy,
                    modifier = Modifier.size(86.dp),
                    accentColor = t.accent,
                ) {
                    Box(
                        modifier =
                            Modifier.size(76.dp)
                                .clip(CircleShape)
                                .background(t.surfaceRaised),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        Portrait("chat", slot, 76)
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(BetaSpacing.xxs),
                ) {
                    LiveBadge(
                        label =
                            if (busy) "เบต้ากำลังประมวลผล..."
                            else "คำสั่งในเครื่อง • " + titles[context],
                        active = true,
                    )
                    Text(
                        text = hint,
                        color = t.ink,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            PushInbox()
        }

        // 2. Latest Reply Bubble (streaming word-by-word + 3-dot wave when thinking)
        Box(Modifier.fillMaxWidth().betaStaggeredItem(1, "chat-latest")) {
            val bubbleShape =
                RoundedCornerShape(
                    topStart = 4.dp,
                    topEnd = BetaRadius.lg,
                    bottomEnd = BetaRadius.lg,
                    bottomStart = BetaRadius.lg,
                )
            Column(
                modifier =
                    Modifier.fillMaxWidth()
                        .betaSmoothContentSize()
                        .clip(bubbleShape)
                        .background(t.surfaceRaised, bubbleShape)
                        .border(1.dp, t.border, bubbleShape)
                        .padding(BetaSpacing.md),
                verticalArrangement = Arrangement.spacedBy(BetaSpacing.xs),
            ) {
                Tag("กล่องข้อความ • คำตอบล่าสุด")
                AnimatedContent(
                    targetState = busy to latestReply,
                    transitionSpec = {
                        if (reduceMotion) {
                            fadeIn(tween(BetaMotionDuration.reducedFade)) togetherWith
                                fadeOut(tween(BetaMotionDuration.reducedFade))
                        } else {
                            (fadeIn(
                                tween(
                                    BetaMotionDuration.medium,
                                    easing = BetaMotionEasing.EmphasizedEnter,
                                )
                            ) +
                                slideInVertically(
                                    BetaMotionSpec.tactileSpring(false)
                                ) { it / 3 }) togetherWith
                                fadeOut(
                                    tween(
                                        BetaMotionDuration.short,
                                        easing = BetaMotionEasing.EmphasizedExit,
                                    )
                                )
                        }
                    },
                    label = "chatLatestReply",
                ) { (isThinking, replyText) ->
                    if (isThinking) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(BetaSpacing.sm),
                        ) {
                            BetaTypingDots(color = t.accent)
                            Text(
                                "กำลังตรวจสอบคำสั่ง...",
                                color = t.muted,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    } else if (hasReply) {
                        BetaStreamingText(
                            text = replyText,
                            streamKey = replyText,
                            color = t.ink,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    } else {
                        Text(
                            text = replyText,
                            color = t.muted,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }

        // 3. Auto-expanding Composer Card + Morphing Send Button
        BetaCard(
            modifier = Modifier.betaStaggeredItem(2, "chat-composer").betaSmoothContentSize(),
        ) {
            BetaTextField(
                label = "ข้อความถึงเบต้า",
                value = message,
                onValueChange = {
                    message = it
                    operation = opId()
                },
                minLines = 1,
                maxLines = 5,
            )

            val hasText = message.isNotBlank()
            val sendSrc = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    if (hasText) d.send(message, LocalDateTime.now(), operation = operation)
                },
                modifier =
                    Modifier.fillMaxWidth()
                        .heightIn(min = BetaTouchTarget.buttonHeight)
                        .betaPressScale(sendSrc),
                interactionSource = sendSrc,
                shape = RoundedCornerShape(BetaRadius.md),
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = if (hasText) t.accent else t.surfaceRaised,
                        contentColor = if (hasText) t.onAccent else t.ink,
                    ),
            ) {
                AnimatedContent(
                    targetState = hasText,
                    transitionSpec = {
                        if (reduceMotion) {
                            fadeIn(tween(BetaMotionDuration.reducedFade)) togetherWith
                                fadeOut(tween(BetaMotionDuration.reducedFade))
                        } else {
                            (scaleIn(
                                initialScale = 0.72f,
                                animationSpec =
                                    tween(
                                        BetaMotionDuration.short,
                                        easing = BetaMotionEasing.EmphasizedEnter,
                                    ),
                            ) + fadeIn(tween(BetaMotionDuration.short))) togetherWith
                                (scaleOut(
                                    targetScale = 0.72f,
                                    animationSpec = tween(BetaMotionDuration.short),
                                ) + fadeOut(tween(BetaMotionDuration.short)))
                        }
                    },
                    label = "sendMorph",
                ) { readyToSend ->
                    Icon(
                        imageVector =
                            if (readyToSend) Icons.AutoMirrored.Outlined.Send
                            else Icons.Outlined.Create,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(Modifier.width(BetaSpacing.xs))
                Text("ส่ง", style = MaterialTheme.typography.labelLarge)
            }

            AnimatedVisibility(
                visible = hasText,
                enter = BetaTransitions.panelEnter(reduceMotion),
                exit = BetaTransitions.panelExit(reduceMotion),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(BetaSpacing.xs)) {
                    ServiceButton(d, Feature.CHAT, message)
                    ServiceButton(d, Feature.SEARCH, message)
                }
            }

            Text(
                "การเงินและการเปลี่ยนนัดจะถามก่อนบันทึกเสมอ",
                color = t.muted,
                style = MaterialTheme.typography.bodySmall,
            )
        }

        // 4. Quick-Prompt Suggestion Chips
        BetaCard(
            modifier = Modifier.betaStaggeredItem(3, "chat-prompts"),
            padding = PaddingValues(BetaSpacing.sm + 2.dp),
        ) {
            Tag("คำสั่งด่วน")
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(BetaSpacing.xs),
                verticalArrangement = Arrangement.spacedBy(BetaSpacing.xs),
            ) {
                listOf("ตารางวันนี้", "สรุปสัปดาห์", "อาหารวันนี้", "ท่านั่งยังไง", "แต่งตัวยังไง")
                    .forEach { label ->
                        BetaChip(
                            label = label,
                            selected = false,
                            onClick = { d.send(label, LocalDateTime.now()) },
                        )
                    }
            }
        }
    }
}

@Composable
fun Profile(d: Desk, prefs: Prefs, go: Go) {
    val t = telemetry
    val sem = BetaThemeTokens.semantic
    val reduceMotion = BetaThemeTokens.reduceMotion
    val haptic = LocalHapticFeedback.current
    val ctx = LocalContext.current
    val themeReveal = LocalThemeReveal.current
    var name by draft(d, "name")
    var goal by draft(d, "goal")

    val themes = listOf("มืด", "สว่าง", "ระบบ")
    val currentTheme = prefs["theme"] ?: "มืด"
    var themeBarRect by remember { mutableStateOf<Rect?>(null) }

    val dynamicSupported = remember { BetaUiThemePrefs.isDynamicColorSupported() }
    val dynamicEnabled = BetaUiThemePrefs.isDynamicColorEnabled(ctx)
    var dynamicRowRect by remember { mutableStateOf<Rect?>(null) }

    var pinsExpanded by rememberSaveable { mutableStateOf(true) }
    var privacyExpanded by rememberSaveable { mutableStateOf(true) }
    val pinsChevron by
        animateFloatAsState(
            targetValue = if (pinsExpanded) 180f else 0f,
            animationSpec = BetaMotionSpec.tactileSpring(reduceMotion),
            label = "pinsChevron",
        )
    val privacyChevron by
        animateFloatAsState(
            targetValue = if (privacyExpanded) 180f else 0f,
            animationSpec = BetaMotionSpec.tactileSpring(reduceMotion),
            label = "privacyChevron",
        )

    Stack {
        // 1. Identity & Appearance Card (with Circular Reveal theme switch + Dynamic Color)
        BetaCard(modifier = Modifier.betaStaggeredItem(0, "profile-identity")) {
            LiveBadge(label = "PROFILE • สมุดส่วนตัวในเครื่อง", active = true)
            Title("สมุดของฉัน")
            Text(
                "กรอกเมื่ออยากให้เบต้าจำไว้ในเครื่อง ลบข้อความเพื่อลืมได้ค่ะ",
                color = t.muted,
                style = MaterialTheme.typography.bodySmall,
            )
            BetaTextField(
                label = "ชื่อเล่น",
                value = name,
                onValueChange = { name = it },
                singleLine = true,
            )
            BetaTextField(
                label = "เป้าหมาย",
                value = goal,
                onValueChange = { goal = it },
                minLines = 1,
                maxLines = 3,
            )
            Tag("ธีมหน้าจอ")
            Box(
                modifier =
                    Modifier.fillMaxWidth().onGloballyPositioned { coords ->
                        themeBarRect = coords.boundsInRoot()
                    }
            ) {
                TelemetrySegmented(themes, currentTheme) { chosen ->
                    if (chosen != currentTheme) {
                        val rect = themeBarRect
                        val origin =
                            if (rect != null) {
                                val idx = themes.indexOf(chosen).coerceAtLeast(0)
                                val fraction = (idx + 0.5f) / themes.size.toFloat()
                                Offset(rect.left + rect.width * fraction, rect.center.y)
                            } else null
                        themeReveal?.triggerReveal(origin, t.bg)
                        d.setting("theme", chosen)
                    }
                }
            }

            if (dynamicSupported) {
                Row(
                    modifier =
                        Modifier.fillMaxWidth()
                            .heightIn(min = BetaTouchTarget.min)
                            .onGloballyPositioned { coords ->
                                dynamicRowRect = coords.boundsInRoot()
                            }
                            .clip(RoundedCornerShape(BetaRadius.md))
                            .background(t.surfaceRaised)
                            .border(1.dp, t.borderSubtle, RoundedCornerShape(BetaRadius.md))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                themeReveal?.triggerReveal(dynamicRowRect?.center, t.bg)
                                BetaUiThemePrefs.setDynamicColorEnabled(ctx, !dynamicEnabled)
                            }
                            .padding(horizontal = BetaSpacing.md, vertical = BetaSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(BetaSpacing.sm),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "สีอัตโนมัติตามเครื่อง (Material You)",
                            color = t.ink,
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            "ปรับโทนสีจากภาพพื้นหลัง Android 12+",
                            color = t.muted,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Switch(
                        checked = dynamicEnabled,
                        onCheckedChange = { enabled ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            themeReveal?.triggerReveal(dynamicRowRect?.center, t.bg)
                            BetaUiThemePrefs.setDynamicColorEnabled(ctx, enabled)
                        },
                        modifier =
                            Modifier.semantics {
                                contentDescription = "สีอัตโนมัติตามเครื่อง Material You"
                            },
                    )
                }
            }

            BetaOutlinedButton(
                label = "ตู้เสื้อผ้า • ทุกลุค",
                onClick = { go("closet") },
            )
        }

        // 2. Pinned Shortcuts Accordion Card
        val pins = (prefs["pins"] ?: "water,workout,food").split(",").filter { it in modules }
        BetaCard(
            modifier = Modifier.betaStaggeredItem(1, "profile-pins").betaSmoothContentSize(),
        ) {
            Row(
                modifier =
                    Modifier.fillMaxWidth()
                        .heightIn(min = BetaTouchTarget.min)
                        .clip(RoundedCornerShape(BetaRadius.md))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            pinsExpanded = !pinsExpanded
                        },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(BetaSpacing.sm),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(BetaSpacing.xxs),
                ) {
                    LiveBadge(
                        label = "SHORTCUTS • ปักหมุด ${pins.size}/${modules.size}",
                        active = pins.isNotEmpty(),
                    )
                    Title("ทางลัดของฉัน")
                }
                Icon(
                    imageVector = Icons.Outlined.KeyboardArrowDown,
                    contentDescription = if (pinsExpanded) "ซ่อนทางลัดของฉัน" else "แสดงทางลัดของฉัน",
                    tint = t.muted,
                    modifier = Modifier.size(24.dp).graphicsLayer { rotationZ = pinsChevron },
                )
            }
            AnimatedVisibility(
                visible = pinsExpanded,
                enter = BetaTransitions.panelEnter(reduceMotion),
                exit = BetaTransitions.panelExit(reduceMotion),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(BetaSpacing.xs)) {
                    Text(
                        "ทางลัด • แตะเพื่อปักหรือเอาออก",
                        color = t.muted,
                        style = MaterialTheme.typography.bodySmall,
                    )
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(BetaSpacing.xs),
                        verticalArrangement = Arrangement.spacedBy(BetaSpacing.xs),
                    ) {
                        modules.forEach { key ->
                            val pinned = key in pins
                            BetaChip(
                                label = (if (pinned) "✓ " else "") + titles[key],
                                selected = pinned,
                                onClick = {
                                    d.setting(
                                        "pins",
                                        (if (pinned) pins - key else pins + key).joinToString(","),
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }

        // 3. Privacy & Quick Logging Accordion Card
        val rememberHistory = prefs["history"] == "1"
        val quick = prefs["quick"] == "1"
        BetaCard(
            modifier = Modifier.betaStaggeredItem(2, "profile-privacy").betaSmoothContentSize(),
        ) {
            Row(
                modifier =
                    Modifier.fillMaxWidth()
                        .heightIn(min = BetaTouchTarget.min)
                        .clip(RoundedCornerShape(BetaRadius.md))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            privacyExpanded = !privacyExpanded
                        },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(BetaSpacing.sm),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(BetaSpacing.xxs),
                ) {
                    LiveBadge(
                        label = if (rememberHistory) "PRIVACY • เก็บประวัติในเครื่อง" else "PRIVACY • ไม่เก็บประวัติ",
                        active = rememberHistory,
                        color = if (rememberHistory) sem.success else t.accent,
                    )
                    Title("ความเป็นส่วนตัว")
                }
                Icon(
                    imageVector = Icons.Outlined.KeyboardArrowDown,
                    contentDescription = if (privacyExpanded) "ซ่อนความเป็นส่วนตัว" else "แสดงความเป็นส่วนตัว",
                    tint = t.muted,
                    modifier = Modifier.size(24.dp).graphicsLayer { rotationZ = privacyChevron },
                )
            }
            AnimatedVisibility(
                visible = privacyExpanded,
                enter = BetaTransitions.panelEnter(reduceMotion),
                exit = BetaTransitions.panelExit(reduceMotion),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(BetaSpacing.sm)) {
                    Row(
                        modifier =
                            Modifier.fillMaxWidth()
                                .heightIn(min = BetaTouchTarget.min)
                                .clip(RoundedCornerShape(BetaRadius.md))
                                .background(t.surfaceRaised)
                                .border(1.dp, t.borderSubtle, RoundedCornerShape(BetaRadius.md))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    d.setting("history", if (rememberHistory) "0" else "1")
                                }
                                .padding(horizontal = BetaSpacing.md, vertical = BetaSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(BetaSpacing.sm),
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                if (rememberHistory) "ปิดการเก็บประวัติคำสั่ง" else "เก็บประวัติคำสั่งในเครื่อง",
                                color = t.ink,
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                "บันทึกข้อความและคำตอบไว้เฉพาะในเครื่องนี้",
                                color = t.muted,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        Switch(
                            checked = rememberHistory,
                            onCheckedChange = { enabled ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                d.setting("history", if (enabled) "1" else "0")
                            },
                            modifier =
                                Modifier.semantics {
                                    contentDescription = "เก็บประวัติคำสั่งในเครื่อง"
                                },
                        )
                    }
                    Tag("รูปแบบการบันทึกน้ำดื่ม")
                    TelemetrySegmented(
                        labels = listOf("ถามทุกครั้ง", "บันทึกน้ำด่วน"),
                        selected = if (quick) "บันทึกน้ำด่วน" else "ถามทุกครั้ง",
                    ) {
                        d.setting("quick", if (it == "ถามทุกครั้ง") "0" else "1")
                    }
                }
            }
        }

        // 4 & 5. Gemini Vision + AI & Push Server Settings Cards
        ServiceSettings(d, prefs)

        // 6. Backup & Transfer Card
        BetaCard(modifier = Modifier.betaStaggeredItem(5, "profile-backup")) {
            LiveBadge(label = "BACKUP & TRANSFER", active = false)
            Title("สำรองและย้ายข้อมูล")
            Text(
                "ส่งออกเป็นไฟล์ JSON หรือเข้ารหัส AES ไว้เก็บเอง และนำเข้าข้อมูลจากเครื่องเดิมได้ทุกเมื่อ",
                color = t.muted,
                style = MaterialTheme.typography.bodySmall,
            )
            BetaPrimaryButton(
                label = "สำรองและย้ายข้อมูล",
                onClick = { go("backup") },
            )
        }
    }
}

@Composable
fun BackupScreen(d: Desk, b: Obj, go: Go) {
    val t = telemetry
    val sem = BetaThemeTokens.semantic
    val reduceMotion = BetaThemeTokens.reduceMotion
    val haptic = LocalHapticFeedback.current
    var password by remember { mutableStateOf("") }
    var photos by rememberSaveable { mutableStateOf(false) }
    var chat by rememberSaveable { mutableStateOf(false) }
    val plan by d.plan.collectAsStateWithLifecycle()
    val busy by d.busy.collectAsStateWithLifecycle()
    val open =
        rememberLauncherForActivityResult(OpenDocument()) {
            it?.let { uri -> d.preview(uri, password, photos, chat) }
        }
    val save =
        rememberLauncherForActivityResult(CreateDocument("application/octet-stream")) { uri ->
            val request = d.exportRequest
            d.exportRequest = null
            if (uri != null) {
                if (request == null)
                    d.status.value = "กรุณาเลือกรูปแบบและรหัสผ่านใหม่ ยังไม่ได้ส่งออก"
                else d.export(uri, request.first, photos = request.second, chat = request.third)
            }
        }
    var restore by rememberSaveable { mutableStateOf(false) }

    val encryptionLabel =
        when {
            password.isEmpty() -> "JSON ธรรมดา • ไม่มีรหัสผ่าน"
            password.length < 10 -> "รหัสผ่านสั้นเกินไป (${password.length}/10 ตัว)"
            else -> "เข้ารหัส AES • พร้อมใช้"
        }
    val encryptionColor =
        when {
            password.isEmpty() -> t.muted
            password.length < 10 -> sem.warning
            else -> sem.success
        }

    Stack {
        // 1. Encryption & Privacy Scope Card
        BetaCard(
            modifier = Modifier.betaStaggeredItem(0, "backup-config").betaSmoothContentSize(),
            accentBorder = if (password.length >= 10) sem.success.copy(alpha = 0.45f) else null,
        ) {
            LiveBadge(
                label = encryptionLabel,
                active = password.isNotEmpty(),
                color = encryptionColor,
            )
            Title("รหัสผ่านและหมวดส่วนตัว")
            Text(
                "เก็บแอปและไฟล์เดิมไว้จนตรวจยอดครบ • ไฟล์เดิมไม่รวมรูป ตู้เสื้อผ้า แชต รีวิว และค่าตั้งบางอย่าง",
                color = t.muted,
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                "ไฟล์ JSON อ่านได้โดยทุกคนที่มีไฟล์ ใส่รหัสผ่านอย่างน้อย 10 ตัวเพื่อเข้ารหัส หรือเว้นว่างเพื่อใช้ JSON",
                color = t.muted,
                style = MaterialTheme.typography.bodySmall,
            )
            BetaTextField(
                label = "รหัสผ่านไฟล์",
                value = password,
                onValueChange = { password = it },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
            )
            Tag("เลือกหมวดส่วนตัวสำหรับนำเข้าและส่งออก")
            Row(
                modifier =
                    Modifier.fillMaxWidth()
                        .heightIn(min = BetaTouchTarget.min)
                        .clip(RoundedCornerShape(BetaRadius.md))
                        .background(t.surfaceRaised)
                        .border(1.dp, t.borderSubtle, RoundedCornerShape(BetaRadius.md))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            photos = !photos
                            d.plan.value = null
                        }
                        .padding(horizontal = BetaSpacing.md, vertical = BetaSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(BetaSpacing.sm),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        if (photos) "✓ รวมรูปย่อ" else "ไม่รวมรูปย่อ",
                        color = t.ink,
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        "แนบภาพถ่ายสัดส่วนและใบเสร็จในไฟล์สำรอง",
                        color = t.muted,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Switch(
                    checked = photos,
                    onCheckedChange = { enabled ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        photos = enabled
                        d.plan.value = null
                    },
                    modifier = Modifier.semantics { contentDescription = "รวมรูปย่อในไฟล์สำรอง" },
                )
            }
            Row(
                modifier =
                    Modifier.fillMaxWidth()
                        .heightIn(min = BetaTouchTarget.min)
                        .clip(RoundedCornerShape(BetaRadius.md))
                        .background(t.surfaceRaised)
                        .border(1.dp, t.borderSubtle, RoundedCornerShape(BetaRadius.md))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            chat = !chat
                            d.plan.value = null
                        }
                        .padding(horizontal = BetaSpacing.md, vertical = BetaSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(BetaSpacing.sm),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        if (chat) "✓ รวมประวัติคำสั่ง" else "ไม่รวมประวัติคำสั่ง",
                        color = t.ink,
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        "แนบประวัติการสนทนากับเบต้าในไฟล์สำรอง",
                        color = t.muted,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Switch(
                    checked = chat,
                    onCheckedChange = { enabled ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        chat = enabled
                        d.plan.value = null
                    },
                    modifier =
                        Modifier.semantics { contentDescription = "รวมประวัติคำสั่งในไฟล์สำรอง" },
                )
            }
        }

        // 2. Import & Preview Card
        BetaCard(
            modifier = Modifier.betaStaggeredItem(1, "backup-import").betaSmoothContentSize(),
            accentBorder = if (plan != null) t.accent.copy(alpha = 0.55f) else null,
        ) {
            LiveBadge(
                label = if (plan != null) "IMPORT PREVIEW • รอตรวจยอด" else "IMPORT • นำเข้าข้อมูล",
                active = plan != null,
                color = if (plan != null) sem.success else t.accent,
            )
            Title("นำเข้าข้อมูล")
            BetaPrimaryButton(
                label = "เลือกไฟล์เพื่อดูตัวอย่าง",
                onClick = { open.launch(arrayOf("*/*")) },
            )
            AnimatedVisibility(
                visible = plan != null,
                enter = BetaTransitions.panelEnter(reduceMotion),
                exit = BetaTransitions.panelExit(reduceMotion),
            ) {
                plan?.let { p ->
                    val source = p.incoming
                    val rows = source.rows("financeEntries").distinctBy { it.text("id") }
                    val dates =
                        (source.obj("days").keys +
                                rows.map { it.text("date") } +
                                source.rows("appointments").map { it.text("date") } +
                                source.rows("bodyLogs").map { it.text("date") })
                            .sorted()
                    var choice by
                        remember(p) {
                            mutableStateOf(if (p.preview.conflicts.isEmpty()) "เก็บของเดิม" else "")
                        }
                    var confirm by remember(p) { mutableStateOf(false) }

                    Column(
                        modifier = Modifier.fillMaxWidth().padding(top = BetaSpacing.xs),
                        verticalArrangement = Arrangement.spacedBy(BetaSpacing.sm),
                    ) {
                        HorizontalDivider(color = t.borderSubtle)
                        Title("ตรวจไฟล์ก่อนนำเข้า")
                        if (dates.isNotEmpty()) {
                            Tag("ช่วงข้อมูล • ${dates.first()} – ${dates.last()}")
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(BetaSpacing.sm),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TelemetryStat(
                                label = "วัน",
                                value = "${source.obj("days").size}",
                                unit = "",
                                modifier = Modifier.weight(1f),
                            )
                            Box(Modifier.width(1.dp).height(28.dp).background(t.borderSubtle))
                            TelemetryStat(
                                label = "นัด",
                                value = "${source.rows("appointments").size}",
                                unit = "",
                                modifier = Modifier.weight(1f),
                            )
                            Box(Modifier.width(1.dp).height(28.dp).background(t.borderSubtle))
                            TelemetryStat(
                                label = "ปลุก",
                                value = "${source.rows("alarms").size}",
                                unit = "",
                                modifier = Modifier.weight(1f),
                            )
                            Box(Modifier.width(1.dp).height(28.dp).background(t.borderSubtle))
                            TelemetryStat(
                                label = "สัดส่วน",
                                value = "${source.rows("bodyLogs").size}",
                                unit = "",
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Text(
                            "รูปย่อ ${source.rows("betaPhotos").size} • คำสั่ง ${source.rows("betaMessages").size} • ประวัติโค้ช ${source.obj("coachLog").obj("entries").size}",
                            color = t.muted,
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Text(
                            "การเงิน ${rows.size} รายการ • รับ " +
                                money(
                                    rows
                                        .filter { it.text("type") == "income" }
                                        .sumOf { it.number("amount") }
                                ) +
                                " • จ่าย " +
                                money(
                                    rows
                                        .filter { it.text("type") == "expense" }
                                        .sumOf { it.number("amount") }
                                ) +
                                " บาท",
                            color = t.ink,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        val hasConflicts = p.preview.conflicts.isNotEmpty()
                        Row(
                            modifier =
                                Modifier.fillMaxWidth()
                                    .clip(RoundedCornerShape(BetaRadius.md))
                                    .background(
                                        if (hasConflicts) sem.warningContainer else sem.successContainer
                                    )
                                    .border(
                                        1.dp,
                                        (if (hasConflicts) sem.warning else sem.success).copy(
                                            alpha = 0.4f
                                        ),
                                        RoundedCornerShape(BetaRadius.md),
                                    )
                                    .padding(horizontal = BetaSpacing.sm, vertical = BetaSpacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "ซ้ำ ${p.preview.duplicates} • ขัดแย้ง ${p.preview.conflicts.size}",
                                color = if (hasConflicts) sem.warning else sem.success,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                        var choices by remember(p) { mutableStateOf(emptyMap<String, Boolean>()) }
                        var page by remember(p) { mutableIntStateOf(0) }
                        AnimatedVisibility(
                            visible = choice != "แทนที่ทั้งหมวด" && p.preview.conflicts.isNotEmpty(),
                            enter = BetaTransitions.panelEnter(reduceMotion),
                            exit = BetaTransitions.panelExit(reduceMotion),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(BetaSpacing.xs)) {
                                Tag(
                                    "เลือกข้อยกเว้นทีละรายการ • กำหนดแล้ว ${choices.size}/${p.preview.conflicts.size}"
                                )
                                AnimatedContent(
                                    targetState = page,
                                    transitionSpec = {
                                        if (reduceMotion) {
                                            fadeIn(tween(BetaMotionDuration.reducedFade)) togetherWith
                                                fadeOut(tween(BetaMotionDuration.reducedFade))
                                        } else {
                                            val forward = targetState >= initialState
                                            BetaTransitions.sharedAxisXEnter(forward, false) togetherWith
                                                BetaTransitions.sharedAxisXExit(forward, false)
                                        }
                                    },
                                    label = "conflictPage",
                                ) { currentPage ->
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(BetaSpacing.xs)
                                    ) {
                                        p.preview.conflicts.drop(currentPage).take(5).forEach { path ->
                                            Column(
                                                modifier =
                                                    Modifier.fillMaxWidth()
                                                        .clip(RoundedCornerShape(BetaRadius.md))
                                                        .background(t.surfaceRaised)
                                                        .border(
                                                            1.dp,
                                                            t.borderSubtle,
                                                            RoundedCornerShape(BetaRadius.md),
                                                        )
                                                        .padding(BetaSpacing.sm),
                                                verticalArrangement =
                                                    Arrangement.spacedBy(BetaSpacing.xs),
                                            ) {
                                                Text(
                                                    path,
                                                    color = t.ink,
                                                    style = MaterialTheme.typography.labelMedium,
                                                )
                                                val labels = listOf("ตามกลุ่ม", "ในเครื่อง", "จากไฟล์")
                                                Choices(
                                                    labels,
                                                    labels[
                                                        when (choices[path]) {
                                                            null -> 0
                                                            false -> 1
                                                            true -> 2
                                                        }],
                                                ) {
                                                    choices =
                                                        if (it == labels.first()) choices - path
                                                        else choices + (path to (it == labels.last()))
                                                    confirm = false
                                                }
                                            }
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(BetaSpacing.xs),
                                ) {
                                    if (page > 0) {
                                        BetaOutlinedButton(
                                            label = "ก่อนหน้า",
                                            onClick = { page -= 5 },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    if (page + 5 < p.preview.conflicts.size) {
                                        BetaOutlinedButton(
                                            label = "ถัดไป",
                                            onClick = { page += 5 },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            "รวมข้อมูลโดยเทียบ ID และวันที่ • หากแทนที่ จะล้างเฉพาะหมวดที่ไฟล์ระบุ",
                            color = t.muted,
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Choices(listOf("เก็บของเดิม", "ใช้ค่าจากไฟล์", "แทนที่ทั้งหมวด"), choice) {
                            choice = it
                            confirm = false
                        }
                        if (choice.isNotBlank() && !busy) {
                            BetaPrimaryButton(
                                label = if (confirm) "ยืนยัน • $choice" else "นำเข้า • $choice",
                                onClick = {
                                    if (!confirm) confirm = true
                                    else
                                        d.import(
                                            p,
                                            choice == "ใช้ค่าจากไฟล์",
                                            choice == "แทนที่ทั้งหมวด",
                                            choices,
                                        )
                                },
                            )
                        }
                        BetaOutlinedButton(
                            label = "ยกเลิก",
                            onClick = { d.plan.value = null },
                        )
                    }
                }
            }
        }

        // 3. Export & Safe Restore Card
        BetaCard(
            modifier = Modifier.betaStaggeredItem(2, "backup-export").betaSmoothContentSize(),
            accentBorder = if (restore) sem.warning.copy(alpha = 0.6f) else null,
        ) {
            LiveBadge(label = "EXPORT & RESTORE", active = false)
            Title("ส่งออกและจุดกู้คืน")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(BetaSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TelemetryStat(
                    label = "ข้อมูลในเครื่อง",
                    value = "${b.obj("days").size}",
                    unit = "วัน",
                    modifier = Modifier.weight(1f),
                )
                Box(Modifier.width(1.dp).height(30.dp).background(t.borderSubtle))
                TelemetryStat(
                    label = "การเงิน",
                    value = "${b.rows("financeEntries").size}",
                    unit = "รายการ",
                    modifier = Modifier.weight(1f),
                )
            }
            if (password.isEmpty() || password.length >= 10) {
                BetaPrimaryButton(
                    label = if (password.isEmpty()) "ส่งออก JSON ธรรมดา" else "ส่งออกแบบเข้ารหัส",
                    onClick = {
                        d.exportRequest = Triple(password, photos, chat)
                        save.launch(
                            "beta-${LocalDate.now()}." +
                                if (password.isEmpty()) "json" else "beta"
                        )
                    },
                )
            } else {
                Box(
                    modifier =
                        Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(BetaRadius.md))
                            .background(sem.warningContainer)
                            .border(
                                1.dp,
                                sem.warning.copy(alpha = 0.45f),
                                RoundedCornerShape(BetaRadius.md),
                            )
                            .padding(horizontal = BetaSpacing.sm, vertical = BetaSpacing.xs)
                ) {
                    Text(
                        "ใส่รหัสผ่านอย่างน้อย 10 ตัวเพื่อส่งออกแบบเข้ารหัส หรือลบให้ว่างเพื่อส่งออก JSON ธรรมดา",
                        color = sem.warning,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            HorizontalDivider(color = t.borderSubtle)
            BetaOutlinedButton(
                label =
                    if (restore) "ยืนยันแทนที่ข้อมูลปัจจุบันด้วยจุดกู้คืน"
                    else "กู้คืนก่อนการนำเข้าล่าสุด",
                onClick = {
                    if (restore) {
                        d.state.value?.let { d.revert(it.revision, true) }
                        restore = false
                    } else restore = true
                },
            )
            BetaOutlinedButton(
                label = "กลับหน้าวันนี้",
                onClick = { go("today") },
            )
        }
    }
}

fun LazyListScope.chatAgenda(model: ReadModel, now: LocalDateTime, d: Desk, go: Go) {
    val list = model.chat(now.toLocalDate())
    if (list.isNotEmpty()) item("agenda") { SectionHeader("วันนี้และพรุ่งนี้") }
    itemsIndexed(list, key = { _, it -> "slot-" + it.text("id") }) { idx, e ->
        Box(
            Modifier.animateItem(
                    placementSpec =
                        tween(BetaMotionDuration.medium, easing = BetaMotionEasing.EmphasizedEnter)
                )
                .betaStaggeredItem(idx, "chat-slot-" + e.text("id"))
        ) {
            Timeline(e) {
                d.setting("viewDate", e.text("date"))
                go("plan")
            }
        }
    }
    val messages = model.messages
    if (messages.isNotEmpty()) item("history") { SectionHeader("ประวัติคำสั่ง") }
    itemsIndexed(
        messages,
        key = { _, it -> "msg-" + it.text("id") },
        contentType = { _, _ -> "chatLine" },
    ) { idx, row ->
        val t = telemetry
        val userShape =
            RoundedCornerShape(
                topStart = BetaRadius.lg,
                topEnd = 4.dp,
                bottomStart = BetaRadius.lg,
                bottomEnd = BetaRadius.lg,
            )
        val betaShape =
            RoundedCornerShape(
                topStart = 4.dp,
                topEnd = BetaRadius.lg,
                bottomStart = BetaRadius.lg,
                bottomEnd = BetaRadius.lg,
            )
        Column(
            modifier =
                Modifier.fillMaxWidth()
                    .animateItem(
                        placementSpec =
                            tween(
                                BetaMotionDuration.medium,
                                easing = BetaMotionEasing.EmphasizedEnter,
                            )
                    )
                    .betaStaggeredItem(idx, "msg-bubble-" + row.text("id")),
            verticalArrangement = Arrangement.spacedBy(BetaSpacing.xs),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Box(
                    modifier =
                        Modifier.widthIn(max = 290.dp)
                            .clip(userShape)
                            .background(t.accent, userShape)
                            .padding(horizontal = BetaSpacing.md, vertical = BetaSpacing.sm)
                ) {
                    Text(
                        text = row.text("message"),
                        color = t.onAccent,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                Box(
                    modifier =
                        Modifier.widthIn(max = 300.dp)
                            .clip(betaShape)
                            .background(t.surfaceRaised, betaShape)
                            .border(1.dp, t.borderSubtle, betaShape)
                            .padding(horizontal = BetaSpacing.md, vertical = BetaSpacing.sm)
                ) {
                    Text(
                        text = row.text("reply"),
                        color = t.ink,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}
