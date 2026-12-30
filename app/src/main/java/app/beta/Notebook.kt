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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.*
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.*
import app.beta.ui.components.BetaBottomSheet
import app.beta.ui.components.BetaCard
import app.beta.ui.components.BetaChip
import app.beta.ui.components.BetaCookieAvatar
import app.beta.ui.components.BetaDieCutSticker
import app.beta.ui.components.BetaEmptyState
import app.beta.ui.components.BetaFloatingPetalsCanvas
import app.beta.ui.components.BetaGradientShineButton
import app.beta.ui.components.BetaGraphemeTypewriterText
import app.beta.ui.components.BetaKonfettiOverlay
import app.beta.ui.components.BetaMascot
import app.beta.ui.components.BetaMood
import app.beta.ui.components.BetaOutlinedButton
import app.beta.ui.components.BetaPrimaryButton
import app.beta.ui.components.BetaTextField
import app.beta.ui.components.BetaWellnessBentoGrid
import app.beta.ui.components.betaTimeOfDayGreeting
import app.beta.ui.components.computeInactiveDays
import app.beta.ui.components.resolveTodayBetaMood
import app.beta.ui.motion.BetaBreathingAura
import app.beta.ui.motion.BetaCountdownRing
import app.beta.ui.motion.BetaMotionDuration
import app.beta.ui.motion.BetaMotionEasing
import app.beta.ui.motion.BetaMotionSpec
import app.beta.ui.motion.BetaStreamingText
import app.beta.ui.motion.BetaTransitions
import app.beta.ui.motion.BetaTypingDots
import app.beta.ui.motion.LocalThemeReveal
import app.beta.ui.motion.betaAnimateItem
import app.beta.ui.motion.betaErrorShake
import app.beta.ui.motion.betaSharedMascot
import app.beta.ui.motion.betaSmoothContentSize
import app.beta.ui.motion.betaStaggeredItem
import app.beta.ui.motion.chatBubbleSpringEntrance
import app.beta.ui.motion.pressScale
import app.beta.ui.theme.BetaRadius
import app.beta.ui.theme.BetaShapeTokens
import app.beta.ui.theme.BetaSpacing
import app.beta.ui.theme.BetaThemeTokens
import app.beta.ui.theme.BetaTouchTarget
import app.beta.ui.theme.coloredButtonShadow
import app.beta.ui.theme.stitchedBorder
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

@OptIn(ExperimentalMaterial3Api::class)
fun LazyListScope.today(
    d: Desk,
    b: Obj,
    prefs: Prefs,
    now: LocalDateTime,
    slot: Int,
    go: Go,
    model: ReadModel,
    listState: LazyListState? = null,
    savedRecently: Boolean = false,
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
                    val pageOffsetProvider = {
                        ((pagerState.currentPage - pageIdx) + pagerState.currentPageOffsetFraction)
                            .coerceIn(-1f, 1f)
                    }

                    Box(
                        Modifier.fillMaxWidth()
                            .heightIn(min = if (largeFont) 320.dp else 372.dp)
                            .clip(shape)
                            .background(
                                if (t.dark)
                                    Brush.verticalGradient(
                                        listOf(t.surfaceRaised, t.surface, t.bg)
                                    )
                                else
                                    Brush.verticalGradient(
                                        listOf(BetaThemeTokens.semantic.softPinkContainer.copy(alpha = 0.72f), t.surface)
                                    )
                            )
                            .stitchedBorder(inset = 6.dp)
                            .border(1.dp, t.border, shape)
                    ) {
                        // Layer 1: Parallax radial glow + drifting flower petals
                        Canvas(Modifier.matchParentSize()) {
                            val glowOffsetX =
                                if (reduceMotion) 0f else -pageOffsetProvider() * size.width * 0.22f
                            drawRect(
                                brush =
                                    Brush.radialGradient(
                                        listOf(
                                            t.accent.copy(alpha = if (t.dark) 0.28f else 0.16f),
                                            Color.Transparent,
                                        ),
                                        center =
                                            Offset(
                                                size.width * 0.5f + glowOffsetX,
                                                size.height * 0.42f,
                                            ),
                                        radius = size.width * 0.65f,
                                    )
                            )
                        }
                        BetaFloatingPetalsCanvas(modifier = Modifier.matchParentSize())
                        Box(Modifier.align(Alignment.TopCenter).padding(top = 18.dp)) {
                            LiveBadge(slide.badge)
                        }
                        // Layer 2: Spring bounce-in + greeting sway Beta mascot
                        Box(
                            Modifier.align(Alignment.BottomCenter)
                                .padding(bottom = 72.dp)
                                .graphicsLayer {
                                    translationX =
                                        if (reduceMotion) 0f else pageOffsetProvider() * 28.dp.toPx()
                                },
                            contentAlignment = Alignment.BottomCenter,
                        ) {
                            if (pageIdx == 0) {
                                BetaMascot(
                                    mood = BetaMood.Happy,
                                    size = if (largeFont) 172.dp else 216.dp,
                                    showMorphBackdrop = true,
                                    enableTapReaction = true,
                                    welcomeEntrance = true,
                                    speechBubbleAlignTopStart = false,
                                )
                            } else {
                                Avatar(slide.page, slot, if (largeFont) 172 else 212) { go("chat") }
                            }
                        }
                        Box(
                            Modifier.fillMaxWidth()
                                .height(152.dp)
                                .align(Alignment.BottomCenter)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Transparent,
                                            t.bg.copy(alpha = 0.94f),
                                        )
                                    )
                                )
                        )
                        // Layer 3: Staggered foreground copy with gentle parallax
                        Column(
                            Modifier.align(Alignment.BottomCenter)
                                .graphicsLayer {
                                    translationX =
                                        if (reduceMotion) 0f else pageOffsetProvider() * 14.dp.toPx()
                                }
                                .padding(horizontal = 20.dp, vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(BetaSpacing.xxs),
                        ) {
                            Text(
                                slide.title,
                                color = t.ink,
                                style = MaterialTheme.typography.displaySmall,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.betaStaggeredItem(1, "welcome-title-$pageIdx"),
                            )
                            Text(
                                slide.subtitle,
                                color = t.muted,
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.betaStaggeredItem(2, "welcome-sub-$pageIdx"),
                            )
                        }
                    }
                }

                // Elastic expanding page indicator (width & color deferred to layout/draw)
                Row(
                    modifier = Modifier.fillMaxWidth().betaStaggeredItem(2, "welcome-dots"),
                    horizontalArrangement = Arrangement.spacedBy(BetaSpacing.xs, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(slides.size) { idx ->
                        val active = pagerState.currentPage == idx
                        val dotWidthState =
                            animateDpAsState(
                                targetValue = if (active) 26.dp else 8.dp,
                                animationSpec = BetaMotionSpec.tactileSpring(reduceMotion),
                                label = "welcomeDotW",
                            )
                        val dotColorState =
                            animateColorAsState(
                                targetValue = if (active) t.accent else t.border,
                                animationSpec =
                                    BetaMotionSpec.enterTween(reduceMotion, BetaMotionDuration.short),
                                label = "welcomeDotC",
                            )
                        Box(
                            Modifier.layout { measurable, _ ->
                                    val w = dotWidthState.value.roundToPx().coerceAtLeast(1)
                                    val h = 8.dp.roundToPx()
                                    val placeable = measurable.measure(Constraints.fixed(w, h))
                                    layout(w, h) { placeable.placeRelative(0, 0) }
                                }
                                .drawBehind {
                                    val r = size.height / 2f
                                    drawRoundRect(
                                        color = dotColorState.value,
                                        cornerRadius = CornerRadius(r, r),
                                    )
                                }
                        )
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth().betaStaggeredItem(3, "welcome-cta"),
                    verticalArrangement = Arrangement.spacedBy(BetaSpacing.sm),
                ) {
                    BetaGradientShineButton(
                        label = "เริ่มด้วยสมุดเปล่า",
                        shineKey = "welcome-start-cta",
                        onClick = { d.setting("started", "1") },
                    )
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

    val waterMl = day.number("waterMl")
    val waterGoalMl = 2000L
    val w = day.obj("workout")
    val level = prefs["level"] ?: "ปานกลาง"
    val noEq = prefs["noEquipment"] == "true"
    val checks = w.obj("checks")
    val nutritionTotals = totals(day.obj("nutrition"))
    val foodKcal = nutritionTotals?.kcal ?: 0
    val foodProtein = nutritionTotals?.protein ?: 0

    item("hello") {
        val t = telemetry
        val reduceMotion = BetaThemeTokens.reduceMotion
        val sem = BetaThemeTokens.semantic
        val greeting = betaTimeOfDayGreeting(now, prefs["name"].orEmpty())
        val inactiveDays = remember(b, date) { computeInactiveDays(b, now.toLocalDate()) }
        var showDailyTip by rememberSaveable { mutableStateOf(false) }
        var waterCelebrate by remember { mutableIntStateOf(0) }
        var prevWater by remember { mutableLongStateOf(waterMl) }
        var happyFromGoal by remember { mutableStateOf(false) }

        LaunchedEffect(waterMl) {
            if (prevWater < waterGoalMl && waterMl >= waterGoalMl) {
                waterCelebrate += 1
                happyFromGoal = true
            }
            prevWater = waterMl
        }

        val todayMood =
            resolveTodayBetaMood(
                now = now,
                waterMl = waterMl,
                waterGoalMl = waterGoalMl,
                savedRecently = savedRecently || happyFromGoal,
                inactiveDays = inactiveDays,
                givingTips = showDailyTip,
            )

        // 3 drifting radial gradients (Strawberry Milk -> Lavender -> Baby Blue mesh feel)
        val meshInf = if (reduceMotion) null else rememberInfiniteTransition(label = "heroMesh")
        val driftA =
            meshInf?.animateFloat(
                initialValue = 0f,
                targetValue = (2.0 * Math.PI).toFloat(),
                animationSpec =
                    infiniteRepeatable(
                        animation = tween(durationMillis = 11000, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart,
                    ),
                label = "meshDriftA",
            ) ?: remember { mutableFloatStateOf(0f) }
        val driftB =
            meshInf?.animateFloat(
                initialValue = 0f,
                targetValue = (2.0 * Math.PI).toFloat(),
                animationSpec =
                    infiniteRepeatable(
                        animation = tween(durationMillis = 15000, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart,
                    ),
                label = "meshDriftB",
            ) ?: remember { mutableFloatStateOf(1.2f) }

        val cardShape = RoundedCornerShape(BetaRadius.xl)
        val meshBaseA = if (t.dark) Color(0xFFFF9EC4).copy(alpha = 0.24f) else Color(0xFFFFB2D1).copy(alpha = 0.56f)
        val meshBaseB = if (t.dark) Color(0xFF9C80E8).copy(alpha = 0.24f) else Color(0xFFE9DEFF).copy(alpha = 0.72f)
        val meshBaseC = if (t.dark) Color(0xFF63B4F5).copy(alpha = 0.16f) else Color(0xFFD6EEFF).copy(alpha = 0.55f)
        var showQuickAddSheet by rememberSaveable { mutableStateOf(false) }
        val heroCardSrc = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }

        Box(Modifier.fillMaxWidth().betaStaggeredItem(0, "today-hero")) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(BetaSpacing.md),
            ) {
                // Hero Card: Soft Pink container + stitched dashed border + mesh gradient + parallax
                Box(
                    modifier =
                        Modifier.fillMaxWidth()
                            .pressScale(heroCardSrc, pressedScale = 0.98f)
                            .clip(cardShape)
                            .background(sem.softPinkContainer, cardShape)
                            .clickable(
                                interactionSource = heroCardSrc,
                                indication = null,
                                onClickLabel = "เปิดหน้าคุยกับเบต้า",
                            ) {
                                go("chat")
                            }
                            .drawBehind {
                                val scrollPx =
                                    if (listState != null && !reduceMotion) {
                                        if (listState.firstVisibleItemIndex == 0) {
                                            listState.firstVisibleItemScrollOffset.toFloat()
                                        } else 300f
                                    } else 0f
                                val parallaxY = scrollPx * 0.18f
                                val a = driftA.value
                                val bVal = driftB.value
                                val wPx = size.width
                                val hPx = size.height
                                drawCircle(
                                    brush =
                                        Brush.radialGradient(
                                            listOf(meshBaseA, Color.Transparent),
                                            center =
                                                Offset(
                                                    wPx * (0.76f + 0.10f * kotlin.math.cos(a)),
                                                    hPx * (0.34f + 0.10f * kotlin.math.sin(a)) - parallaxY,
                                                ),
                                            radius = wPx * 0.68f,
                                        ),
                                    radius = wPx * 0.68f,
                                    center =
                                        Offset(
                                            wPx * (0.76f + 0.10f * kotlin.math.cos(a)),
                                            hPx * (0.34f + 0.10f * kotlin.math.sin(a)) - parallaxY,
                                        ),
                                )
                                drawCircle(
                                    brush =
                                        Brush.radialGradient(
                                            listOf(meshBaseB, Color.Transparent),
                                            center =
                                                Offset(
                                                    wPx * (0.20f + 0.12f * kotlin.math.sin(bVal)),
                                                    hPx * (0.78f + 0.08f * kotlin.math.cos(bVal)) - parallaxY * 0.6f,
                                                ),
                                            radius = wPx * 0.64f,
                                        ),
                                    radius = wPx * 0.64f,
                                    center =
                                        Offset(
                                            wPx * (0.20f + 0.12f * kotlin.math.sin(bVal)),
                                            hPx * (0.78f + 0.08f * kotlin.math.cos(bVal)) - parallaxY * 0.6f,
                                        ),
                                )
                                drawCircle(
                                    brush =
                                        Brush.radialGradient(
                                            listOf(meshBaseC, Color.Transparent),
                                            center =
                                                Offset(
                                                    wPx * (0.48f + 0.14f * kotlin.math.cos(bVal + 1.5f)),
                                                    hPx * (0.14f + 0.08f * kotlin.math.sin(a + 0.7f)) - parallaxY * 0.35f,
                                                ),
                                            radius = wPx * 0.56f,
                                        ),
                                    radius = wPx * 0.56f,
                                    center =
                                        Offset(
                                            wPx * (0.48f + 0.14f * kotlin.math.cos(bVal + 1.5f)),
                                            hPx * (0.14f + 0.08f * kotlin.math.sin(a + 0.7f)) - parallaxY * 0.35f,
                                        ),
                                )
                            }
                            .stitchedBorder(inset = 6.dp)
                            .border(0.75.dp, t.border, cardShape)
                            .padding(start = BetaSpacing.md, top = BetaSpacing.md, bottom = BetaSpacing.sm, end = BetaSpacing.xs),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 196.dp),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Column(
                            modifier =
                                Modifier.weight(1f)
                                    .padding(end = BetaSpacing.xs, bottom = BetaSpacing.xs)
                                    .graphicsLayer {
                                        if (listState != null && !reduceMotion) {
                                            val off =
                                                if (listState.firstVisibleItemIndex == 0)
                                                    listState.firstVisibleItemScrollOffset.toFloat()
                                                else 260f
                                            translationY = -off * 0.08f
                                        }
                                    },
                            verticalArrangement = Arrangement.spacedBy(BetaSpacing.xs),
                        ) {
                            LiveBadge(
                                label =
                                    when (todayMood) {
                                        BetaMood.Happy -> "เบต้าดีใจด้วยนะคะ"
                                        BetaMood.Worried -> "อย่าลืมดื่มน้ำนะ"
                                        BetaMood.Sleepy -> "ใกล้เวลานอนแล้ว"
                                        BetaMood.Surprised -> "ว้าว! สวัสดีค่ะ"
                                        BetaMood.Blush -> "เขินแล้วนะ >///<"
                                        BetaMood.Pout -> "งอนนะ หายไป $inactiveDays วัน"
                                        BetaMood.Wink -> "ทิปส์จากเบต้า ✦"
                                        BetaMood.Normal -> "เบต้าพร้อมดูแล"
                                    },
                                active = true,
                            )
                            BetaGraphemeTypewriterText(
                                text = greeting,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = t.ink,
                                maxLines = 2,
                            )
                            Text(
                                text =
                                    when {
                                        showDailyTip ->
                                            if (waterMl < 1000L) "ลองจิบน้ำทีละนิดทุกชั่วโมง จะสดชื่นขึ้นเยอะเลยค่ะ~"
                                            else "จดนัดเล็กๆ ก่อนนอนช่วยให้พรุ่งนี้ไม่เร่งรีบนะคะ ✦"
                                        inactiveDays > 3L -> "คิดถึงนะคะ กลับมาจดวันดีๆ กันเถอะ"
                                        primary == null -> "วันนี้อยากเริ่มจากอะไรดีคะ"
                                        else -> "เตรียมตัวสำหรับนัดถัดไปกันค่ะ"
                                    },
                                style = MaterialTheme.typography.bodySmall,
                                color = t.muted,
                                maxLines = 2,
                            )
                            Spacer(Modifier.height(BetaSpacing.xxs))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(BetaSpacing.xs),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                val chatSrc = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                                Box(
                                    modifier =
                                        Modifier.heightIn(min = 40.dp)
                                            .pressScale(chatSrc, 0.96f)
                                            .clip(BetaShapeTokens.chip)
                                            .background(t.accent, BetaShapeTokens.chip)
                                            .clickable(
                                                interactionSource = chatSrc,
                                                indication = null,
                                                onClickLabel = "คุยกับเบต้า",
                                            ) {
                                                go("chat")
                                            }
                                            .padding(horizontal = BetaSpacing.sm + 2.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "คุยกับเบต้า",
                                        color = t.onAccent,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                    )
                                }
                                val tipSrc = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                                Box(
                                    modifier =
                                        Modifier.heightIn(min = 40.dp)
                                            .pressScale(tipSrc, 0.96f)
                                            .clip(BetaShapeTokens.chip)
                                            .background(
                                                if (showDailyTip) sem.lavenderContainer else t.surface.copy(alpha = 0.85f),
                                                BetaShapeTokens.chip,
                                            )
                                            .border(0.75.dp, t.border, BetaShapeTokens.chip)
                                            .clickable(
                                                interactionSource = tipSrc,
                                                indication = null,
                                                onClickLabel = "ดูทิปส์จากเบต้า",
                                            ) {
                                                showDailyTip = !showDailyTip
                                            }
                                            .padding(horizontal = BetaSpacing.sm, vertical = 8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = if (showDailyTip) "ซ่อนทิปส์" else "ทิปส์",
                                        color = t.ink,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                        maxLines = 1,
                                    )
                                }
                            }
                        }

                        // BetaMascot with Flower->Heart morph, random blink, tap squash&stretch + shared transition
                        Box(
                            modifier =
                                Modifier.graphicsLayer {
                                    if (listState != null && !reduceMotion) {
                                        val off =
                                            if (listState.firstVisibleItemIndex == 0)
                                                listState.firstVisibleItemScrollOffset.toFloat()
                                            else 260f
                                        translationY = off * 0.14f
                                    }
                                },
                            contentAlignment = Alignment.BottomEnd,
                        ) {
                            BetaMascot(
                                mood = todayMood,
                                size = 166.dp,
                                showMorphBackdrop = true,
                                enableTapReaction = true,
                                speechBubbleAlignTopStart = true,
                                modifier = Modifier.betaSharedMascot("beta-mascot-shared"),
                            )
                        }
                    }
                }

                // Wellness Bento Grid ("การดูแลตัวเอง")
                val tp = TrainingProgramStore.get(LocalContext.current)
                val todaySched = tp.scheduleFor(now.toLocalDate(), w.text("overrideProgramId"))
                val workoutIds = tp.sessionCheckIds(todaySched, TrainingLevel.fromLabel(level), noEq)
                val doneChecks = workoutIds.count { checks.text(it) == "true" }
                val sessionSec = w.number("lastSessionDurationSec")
                val workoutCardTitle =
                    when {
                        sessionSec > 0L -> "ฝึกแล้ววันนี้ • ${(sessionSec / 60L).coerceAtLeast(1L)} นาที"
                        workoutIds.isNotEmpty() && doneChecks == workoutIds.size -> "ฝึกครบแล้ววันนี้"
                        else -> todaySched.label
                    }
                BetaWellnessBentoGrid(
                    waterMl = waterMl,
                    waterGoalMl = waterGoalMl,
                    workoutName = workoutCardTitle,
                    workoutDone = doneChecks,
                    workoutTotal = workoutIds.size,
                    foodKcal = foodKcal,
                    foodProtein = foodProtein,
                    onWaterClick = { go("water") },
                    onQuickAddWater = {
                        d.send("ดื่มน้ำ 250 มล.", LocalDateTime.now(), false, opId())
                    },
                    onWorkoutClick = { go("workout") },
                    onFoodClick = { go("food") },
                    modifier = Modifier.betaStaggeredItem(1, "today-bento"),
                )

                // Primary "+ เพิ่มกิจกรรม" button with gradient + colored shadow + single shine sweep
                BetaGradientShineButton(
                    label = "＋  เพิ่มกิจกรรม",
                    shineKey = "today-add-activity",
                    onClick = { showQuickAddSheet = true },
                    modifier = Modifier.betaStaggeredItem(2, "today-add-cta"),
                )
            }

            // Konfetti celebration when hitting daily water goal
            BetaKonfettiOverlay(
                burstKey = waterCelebrate,
                modifier = Modifier.matchParentSize(),
            )
        }

        if (showQuickAddSheet) {
            BetaBottomSheet(
                onDismissRequest = { showQuickAddSheet = false },
                title = "เพิ่มกิจกรรมด่วน",
            ) {
                Text(
                    "เลือกสิ่งที่อยากบันทึกตอนนี้ได้เลยค่ะ",
                    color = telemetry.muted,
                    style = MaterialTheme.typography.bodySmall,
                )
                BetaPrimaryButton(
                    label = "＋  เพิ่มงานหรือนัดหมาย",
                    onClick = {
                        showQuickAddSheet = false
                        d.setting("viewDate", date)
                        d.addMeeting.value = true
                        go("plan")
                    },
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(BetaSpacing.xs),
                ) {
                    BetaOutlinedButton(
                        label = "ดื่มน้ำ +250 มล.",
                        onClick = {
                            showQuickAddSheet = false
                            d.send("ดื่มน้ำ 250 มล.", LocalDateTime.now(), false, opId())
                        },
                        modifier = Modifier.weight(1f),
                    )
                    BetaOutlinedButton(
                        label = "ดื่มน้ำ +500 มล.",
                        onClick = {
                            showQuickAddSheet = false
                            d.send("ดื่มน้ำ 500 มล.", LocalDateTime.now(), false, opId())
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(BetaSpacing.xs),
                ) {
                    BetaOutlinedButton(
                        label = "บันทึกมื้ออาหาร",
                        onClick = {
                            showQuickAddSheet = false
                            go("food")
                        },
                        modifier = Modifier.weight(1f),
                    )
                    BetaOutlinedButton(
                        label = "เริ่มฝึกวันนี้",
                        onClick = {
                            showQuickAddSheet = false
                            go("workout")
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
                BetaOutlinedButton(
                    label = "บันทึกรายรับ-รายจ่าย",
                    onClick = {
                        showQuickAddSheet = false
                        go("finance")
                    },
                )
            }
        }
    }

    item("soleus-pushup") {
        SoleusPushupCard(
            d = d,
            b = b,
            dateKey = date,
            vibrateEnabled = prefs["workoutVibrate"] != "false",
        )
    }

    item("focus") {
        val t = telemetry
        val sem = BetaThemeTokens.semantic
        Box(Modifier.betaStaggeredItem(3, "today-focus")) {
            if (primary == null) {
                BetaEmptyState(
                    title = "ยังไม่มีนัดถัดไปในตอนนี้",
                    subtitle = "วางแผนงานหรือนัดหมายของวันนี้ไว้ให้เบต้าช่วยเตือนได้เลยค่ะ",
                    actionLabel = "เปิดหน้าวางแผน",
                    onAction = {
                        d.setting("viewDate", date)
                        d.addMeeting.value = true
                        go("plan")
                    },
                    illustration = {
                        BetaDieCutSticker(
                            resId = chibiIds.getValue("beta_today_0"),
                            contentDescription = "เบต้าสติกเกอร์หน้าวันนี้",
                            size = 100.dp,
                        )
                    },
                )
            } else {
                val minsLeft = Duration.between(now, primary.start()).toMinutes()
                val showCountdown = minsLeft in 1L..120L
                val isNow = primary.start() <= now
                TelemetryCard(
                    accentBorder = if (isNow || showCountdown) t.accent else null,
                    containerColor = sem.lavenderContainer,
                ) {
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
        Box(betaAnimateItem().betaStaggeredItem(4 + idx, "today-up-" + it.text("id"))) {
            Timeline(it) {
                d.setting("viewDate", it.text("date"))
                go("plan")
            }
        }
    }

    item("pins") {
        val t = telemetry
        val pins =
            prefs["pins"]?.split(",")?.filter { it in modules }
                ?: listOf("water", "workout", "food")
        Box(Modifier.betaStaggeredItem(4 + upcoming.size, "today-pins")) {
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
                        val shape = app.beta.ui.theme.BetaShapeTokens.chip
                        Box(
                            modifier =
                                Modifier.heightIn(min = BetaTouchTarget.min)
                                    .pressScale(pinSrc, pressedScale = 0.96f)
                                    .clip(shape)
                                    .background(t.surfaceRaised, shape)
                                    .border(0.75.dp, t.border, shape)
                                    .clickable(
                                        interactionSource = pinSrc,
                                        indication = null,
                                    ) {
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
            }
        }
    }
}

@Composable
fun Timeline(e: Obj, click: () -> Unit) {
    val t = telemetry
    val sem = BetaThemeTokens.semantic
    val source = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val shape = RoundedCornerShape(BetaRadius.lg)
    Row(
        Modifier.fillMaxWidth()
            .heightIn(min = BetaTouchTarget.min)
            .pressScale(source, pressedScale = 0.96f)
            .clip(shape)
            .background(sem.lavenderContainer, shape)
            .border(0.75.dp, t.borderSubtle, shape)
            .clickable(
                interactionSource = source,
                indication = null,
                onClick = click,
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
    val busy by d.busy.collectAsStateWithLifecycle()
    val pending by d.pending.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var message by draft(d, "chat")
    var operation by rememberSaveable { mutableStateOf(opId()) }
    var typingWaveActive by remember { mutableStateOf(false) }
    val isTyping = busy || (typingWaveActive && pending == null)

    fun sendWithTypingWave(text: String, op: String = opId()) {
        if (!reduceMotion) {
            typingWaveActive = true
            scope.launch {
                delay(620L)
                typingWaveActive = false
            }
        }
        d.send(text, LocalDateTime.now(), operation = op)
    }

    val nearest = remember(model, now) { model.near(now) }
    val gap = nearest?.let { Duration.between(now, it.start()).toMinutes() }
    val latestReply = prefs["reply"] ?: "ยังไม่มีข้อความ"
    val hasReply = !prefs["reply"].isNullOrBlank()

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(BetaSpacing.sm),
    ) {
        // 1. Assistant Header Card with rotating MaterialShapes.Cookie9Sided Avatar + Shared Element Transition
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
            accentBorder = if (isTyping) t.accent.copy(alpha = 0.65f) else null,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(BetaSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BetaCookieAvatar(
                    isTyping = isTyping,
                    size = 90.dp,
                    modifier = Modifier.betaSharedMascot("beta-mascot-shared"),
                ) {
                    Box(
                        modifier =
                            Modifier.size(72.dp)
                                .clip(CircleShape)
                                .background(t.surfaceRaised.copy(alpha = 0.55f)),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        BetaMascot(
                            mood = if (isTyping) BetaMood.Normal else BetaMood.Wink,
                            size = 72.dp,
                            showMorphBackdrop = false,
                            showSparkles = false,
                            enableTapReaction = false,
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(BetaSpacing.xxs),
                ) {
                    LiveBadge(
                        label =
                            if (isTyping) "เบต้ากำลังพิมพ์..."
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

        // 2. Latest Reply Bubble (spring scale 0.9 -> 1 + fade; 3-dot wave ~600ms before reply)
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
                val replyScaleSpec = BetaMotionSpec.fastSpatial<Float>(reduceMotion)
                AnimatedContent(
                    targetState = isTyping to latestReply,
                    transitionSpec = {
                        if (reduceMotion) {
                            fadeIn(tween(BetaMotionDuration.reducedFade)) togetherWith
                                fadeOut(tween(BetaMotionDuration.reducedFade))
                        } else {
                            (scaleIn(
                                initialScale = 0.9f,
                                animationSpec = replyScaleSpec,
                            ) + fadeIn(tween(BetaMotionDuration.short))) togetherWith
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
                                "เบต้ากำลังคิดคำตอบ...",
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
                    if (hasText) sendWithTypingWave(message, operation)
                },
                modifier =
                    Modifier.fillMaxWidth()
                        .heightIn(min = BetaTouchTarget.buttonHeight)
                        .pressScale(sendSrc, pressedScale = 0.96f)
                        .coloredButtonShadow(
                            color = t.accent,
                            shape = app.beta.ui.theme.BetaShapeTokens.button,
                            enabled = hasText,
                        ),
                interactionSource = sendSrc,
                shape = app.beta.ui.theme.BetaShapeTokens.button,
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

        // 4. Quick-Prompt Suggestion Chips in LazyRow with staggered entrance
        val suggestions = remember {
            listOf("ตารางวันนี้", "สรุปสัปดาห์", "อาหารวันนี้", "ท่านั่งยังไง", "แต่งตัวยังไง")
        }
        Column(
            modifier = Modifier.fillMaxWidth().betaStaggeredItem(3, "chat-prompts"),
            verticalArrangement = Arrangement.spacedBy(BetaSpacing.xs),
        ) {
            Tag("คำสั่งด่วน")
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(BetaSpacing.xs),
                contentPadding = PaddingValues(horizontal = 2.dp),
            ) {
                itemsIndexed(suggestions, key = { _, it -> it }) { idx, label ->
                    BetaChip(
                        label = label,
                        selected = false,
                        onClick = { sendWithTypingWave(label) },
                        modifier = Modifier.betaStaggeredItem(idx, "chat-suggest-$label"),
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
    val themeReveal = LocalThemeReveal.current
    var name by draft(d, "name")
    var goal by draft(d, "goal")

    val themes = listOf("มืด", "สว่าง", "ระบบ")
    val currentTheme = prefs["theme"] ?: "มืด"
    var themeBarRect by remember { mutableStateOf<Rect?>(null) }

    var pinsExpanded by rememberSaveable { mutableStateOf(true) }
    var privacyExpanded by rememberSaveable { mutableStateOf(true) }
    val pinsChevronState =
        animateFloatAsState(
            targetValue = if (pinsExpanded) 180f else 0f,
            animationSpec = BetaMotionSpec.tactileSpring(reduceMotion),
            label = "pinsChevron",
        )
    val privacyChevronState =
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
                    modifier = Modifier.size(24.dp).graphicsLayer { rotationZ = pinsChevronState.value },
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
                    modifier = Modifier.size(24.dp).graphicsLayer { rotationZ = privacyChevronState.value },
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

        // 7. In-App 1-Tap Updater (install-over with persistent signing key)
        AppUpdateCard(modifier = Modifier.betaStaggeredItem(6, "profile-updater"))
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
            betaAnimateItem()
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
                betaAnimateItem()
                    .fillMaxWidth()
                    .chatBubbleSpringEntrance("msg-bubble-" + row.text("id")),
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
