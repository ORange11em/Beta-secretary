package app.beta

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.graphics.BitmapFactory
import android.view.View
import android.view.animation.DecelerateInterpolator
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import androidx.core.animation.doOnEnd
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.*
import androidx.navigation.compose.*
import app.beta.ui.components.BetaCard
import app.beta.ui.components.BetaChipGroup
import app.beta.ui.components.BetaCollapsingHeader
import app.beta.ui.components.BetaDialog
import app.beta.ui.components.BetaPrimaryButton
import app.beta.ui.components.BetaSkeletonScreen
import app.beta.ui.components.BetaTextButton
import app.beta.ui.components.BetaTextField
import app.beta.ui.components.BetaTopToastOverlay
import app.beta.ui.components.preloadBetaMascotBitmaps
import app.beta.ui.components.rememberBetaCollapsingHeaderState
import app.beta.ui.motion.BetaMotionDuration
import app.beta.ui.motion.BetaMotionEasing
import app.beta.ui.motion.BetaMotionSpec
import app.beta.ui.motion.BetaThemeRevealHost
import app.beta.ui.motion.BetaTransitions
import app.beta.ui.motion.LocalNavAnimatedVisibilityScope
import app.beta.ui.motion.LocalSharedTransitionScope
import app.beta.ui.motion.betaAnimateItem
import app.beta.ui.motion.betaStaggeredItem
import app.beta.ui.motion.pressScale
import app.beta.ui.motion.rememberBetaThemeRevealState
import app.beta.ui.theme.BetaRadius
import app.beta.ui.theme.BetaSpacing
import app.beta.ui.theme.BetaTheme
import app.beta.ui.theme.BetaThemeTokens
import app.beta.ui.theme.BetaTouchTarget
import app.beta.ui.theme.paperGrainBackground
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import java.time.*
import kotlinx.coroutines.*
import kotlinx.serialization.json.*

val titles =
    linkedMapOf(
        "today" to "วันนี้",
        "plan" to "วางแผน",
        "care" to "ดูแลตัวเอง",
        "finance" to "การเงิน",
        "chat" to "คุยกับเบต้า",
        "profile" to "โปรไฟล์",
        "backup" to "สำรองข้อมูล",
        "workout" to "ฝึก",
        "food" to "อาหาร",
        "water" to "น้ำดื่ม",
        "checkin" to "เช็กอิน",
        "sleep" to "การนอน",
        "health" to "สุขภาพ",
        "progress" to "ความก้าวหน้า",
        "closet" to "ตู้เสื้อผ้า",
    )
val roots = titles.keys.take(4)
val modules = titles.keys.drop(7).dropLast(1)
val colors
    @Composable get() = MaterialTheme.colorScheme
val wideButton = Modifier.fillMaxWidth().heightIn(min = BetaTouchTarget.buttonHeight)

typealias Go = (String) -> Unit

class MainActivity : ComponentActivity() {
    private val desk: Desk by viewModels()

    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        val reduceMotion =
            runCatching {
                android.provider.Settings.Global.getFloat(
                    contentResolver,
                    android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
                    1f,
                ) == 0f
            }.getOrDefault(false)
        splash.setOnExitAnimationListener { splashProvider ->
            if (reduceMotion) {
                splashProvider.remove()
            } else {
                val iconView = runCatching { splashProvider.iconView }.getOrNull()
                val rootView = splashProvider.view
                AnimatorSet().apply {
                    duration = 320L
                    interpolator = DecelerateInterpolator(1.6f)
                    if (iconView != null) {
                        playTogether(
                            ObjectAnimator.ofFloat(iconView, View.SCALE_X, 1f, 1.72f),
                            ObjectAnimator.ofFloat(iconView, View.SCALE_Y, 1f, 1.72f),
                            ObjectAnimator.ofFloat(iconView, View.ALPHA, 1f, 0f),
                            ObjectAnimator.ofFloat(rootView, View.ALPHA, 1f, 0f),
                        )
                    } else {
                        play(ObjectAnimator.ofFloat(rootView, View.ALPHA, 1f, 0f))
                    }
                    doOnEnd { splashProvider.remove() }
                    start()
                }
            }
        }
        enableEdgeToEdge()
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        if (BuildConfig.BUILD_TYPE == "benchmark") FrameRun.start(window)
        if (savedInstanceState == null && intent.action == "app.beta.INBOX")
            desk.openInbox.value = true
        setContent { Beta(desk) }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        if (intent.action == "app.beta.INBOX") desk.openInbox.value = true
    }
}

@Composable
fun Title(text: String) =
    Text(
        text = text,
        color = telemetry.ink,
        style = MaterialTheme.typography.titleLarge,
    )

@Composable
fun Tag(text: String) =
    Text(
        text = text,
        color = BetaThemeTokens.semantic.accentText,
        style = MaterialTheme.typography.labelSmall,
    )

@Composable
fun Action(label: String, click: () -> Unit) {
    BetaPrimaryButton(label = label, onClick = click)
}

@Composable
fun Link(label: String, click: () -> Unit) {
    BetaTextButton(label = label, onClick = click)
}

@Composable
fun Entry(label: String, v: String, set: (String) -> Unit) {
    BetaTextField(label = label, value = v, onValueChange = set)
}

@Composable
fun draft(d: Desk, key: String, initial: String = ""): MutableState<String> {
    val cache = remember(key, d) { d.field(key, initial) }
    return remember(cache, key) {
        object : MutableState<String> by cache {
            override var value: String
                get() = cache.component1()
                set(new) {
                    d.setting(key, new)
                }
        }
    }
}

@Composable
fun Choices(labels: List<String>, selected: String = "", click: (String) -> Unit) {
    BetaChipGroup(labels = labels, selected = selected, onSelect = click)
}

private val artCache = android.util.LruCache<Int, ImageBitmap>(18)

internal fun preloadArt(resources: android.content.res.Resources, id: Int) {
    if (artCache.get(id) == null) {
        BitmapFactory.decodeResource(resources, id)?.asImageBitmap()?.let { artCache.put(id, it) }
    }
}

@Composable
internal fun Art(id: Int, alt: String?, modifier: Modifier) {
    val resources = LocalContext.current.resources
    var image by remember(id) { mutableStateOf(artCache.get(id)) }
    LaunchedEffect(id) {
        if (image == null)
            image =
                withContext(Dispatchers.IO) {
                    artCache.get(id)
                        ?: BitmapFactory.decodeResource(resources, id).asImageBitmap().also {
                            artCache.put(id, it)
                        }
                }
    }
    val data = image
    if (data == null) Spacer(modifier) else Image(data, alt, modifier)
}

@Composable
fun Celebrate(page: String, slot: Int, revision: Long) {
    val reduceMotion = BetaThemeTokens.reduceMotion
    val nod = remember { Animatable(0f) }
    LaunchedEffect(revision, reduceMotion) {
        if (reduceMotion) {
            nod.snapTo(0f)
        } else {
            nod.snapTo(0f)
            nod.animateTo(1f, tween(105))
            nod.animateTo(0f, tween(145))
        }
    }
    Art(
        chibiIds.getValue("beta_${page}_$slot"),
        null,
        Modifier.size(38.dp).graphicsLayer {
            rotationZ = -6f * nod.value
            translationY = 3.dp.toPx() * nod.value
        },
    )
}

@Composable
fun Avatar(page: String, slot: Int, dp: Int, open: () -> Unit) {
    val (id, alt) = looks.getValue("beta_${page}_$slot")
    Art(id, "$alt • คุยกับเบต้า", Modifier.width(dp.dp).aspectRatio(.9f).clickable(onClick = open))
}

@Composable
fun TopBarAvatar(page: String, slot: Int, open: () -> Unit) {
    val t = telemetry
    val (id, alt) = looks.getValue("beta_${page}_$slot")
    val shape = RoundedCornerShape(BetaRadius.button)
    val src = remember(page, slot) { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Box(
        modifier =
            Modifier.size(BetaTouchTarget.iconButton)
                .pressScale(src, pressedScale = 0.96f)
                .clip(shape)
                .background(
                    Brush.verticalGradient(listOf(t.surfaceRaised, t.surface)),
                    shape,
                )
                .border(0.75.dp, t.border, shape)
                .semantics {
                    role = Role.Button
                    contentDescription = "$alt • คุยกับเบต้า"
                }
                .clickable(
                    interactionSource = src,
                    indication = null,
                    onClickLabel = "คุยกับเบต้า",
                    onClick = open,
                ),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Art(id, null, Modifier.width(44.dp).aspectRatio(.9f))
    }
}

@Composable
fun Portrait(page: String, slot: Int, size: Int) {
    var show by remember { mutableStateOf(false) }
    Avatar(page, slot, size) { show = true }
    if (show) {
        val (id, alt) = looks.getValue("beta_${page}_$slot")
        BetaDialog(
            onDismissRequest = { show = false },
            title = alt,
            confirmLabel = "ปิด",
            onConfirm = { show = false },
        ) {
            Art(id, alt, Modifier.fillMaxWidth().aspectRatio(.9f))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun Beta(d: Desk) {
    val context = LocalContext.current
    val display by d.display.collectAsStateWithLifecycle()
    val settings by d.screenOptions.collectAsStateWithLifecycle()
    val prefs = settings
    val model = display
    if (prefs == null || model == null) {
        BetaTheme(darkTheme = isSystemInDarkTheme()) {
            Box(
                modifier = Modifier.fillMaxSize().paperGrainBackground(telemetry.bg)
            ) {
                BetaSkeletonScreen(Modifier.safeDrawingPadding())
            }
        }
        return
    }
    val snap = model.snapshot
    val dark =
        when (prefs["theme"]) {
            "สว่าง" -> false
            "ระบบ" -> isSystemInDarkTheme()
            else -> true
        }
    BetaTheme(darkTheme = dark) {
        val nav = rememberNavController()
        val entry by nav.currentBackStackEntryAsState()
        val route = entry?.destination?.route ?: "today"
        val wide = LocalConfiguration.current.screenWidthDp >= 600
        var clock by remember { mutableStateOf(Clock.fixed(Instant.now(), ZoneId.systemDefault())) }
        LifecycleResumeEffect(Unit) {
            clock = Clock.fixed(Instant.now(), ZoneId.systemDefault())
            d.refresh()
            onPauseOrDispose {}
        }
        LaunchedEffect(Unit) {
            while (isActive) {
                delay(1000)
                if (
                    Instant.now().epochSecond / 60 != clock.instant().epochSecond / 60 ||
                        ZoneId.systemDefault() != clock.zone
                )
                    clock = Clock.fixed(Instant.now(), ZoneId.systemDefault())
            }
        }
        val slot = if (BuildConfig.BUILD_TYPE == "benchmark") FrameRun.look else slot(clock)
        val now = LocalDateTime.now(clock).withNano(0).withSecond(0)
        val go: Go = { target ->
            if (target != route) {
                if (target in roots)
                    nav.navigate(target) {
                        popUpTo("today") { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                else nav.navigate(target) { launchSingleTop = true }
                if (target in modules) d.setting("latest", target)
            }
        }
        val inbox by d.openInbox.collectAsStateWithLifecycle()
        LaunchedEffect(inbox, prefs["started"]) {
            if (inbox && prefs["started"] == "1") {
                go("chat")
                d.openInbox.value = false
            }
        }
        val active =
            when (route) {
                in modules -> "care"
                else -> route
            }
        val showNav = prefs["started"] == "1" && (route in roots || route in modules)
        val status by d.status.collectAsStateWithLifecycle()
        val undo by d.undo.collectAsStateWithLifecycle()
        val busy by d.busy.collectAsStateWithLifecycle()
        LaunchedEffect(route) {
            delay(380)
            if (route in roots) {
                val ids = listOf("chat" to slot, route to ((slot + 1) % 5))
                withContext(Dispatchers.IO) {
                    for ((screen, index) in ids) {
                        ensureActive()
                        val id = looks.getValue("beta_${screen}_$index").first
                        if (artCache.get(id) == null)
                            artCache.put(
                                id,
                                BitmapFactory.decodeResource(context.resources, id).asImageBitmap(),
                            )
                    }
                }
            }
        }
        val t = telemetry
        val reduceMotion = BetaThemeTokens.reduceMotion
        val revealState = rememberBetaThemeRevealState()
        val headerState = rememberBetaCollapsingHeaderState(resetKey = route)
        val hazeState = remember { HazeState() }
        val haptic = LocalHapticFeedback.current
        val navSpatialSpec = BetaMotionSpec.defaultSpatial<IntOffset>(reduceMotion)
        val navEffectsEnter = BetaMotionSpec.defaultEffects<Float>(reduceMotion)
        val navEffectsExit = BetaMotionSpec.fastEffects<Float>(reduceMotion)
        val toastTone =
            when {
                undo == snap.revision -> app.beta.ui.components.BetaBannerTone.Success
                status.contains("ไม่ได้") ||
                    status.contains("ไม่สำเร็จ") ||
                    status.contains("ไม่ถูกต้อง") ||
                    status.contains("ไม่พบ") ||
                    status.contains("ตรวจ") ||
                    status.contains("เกินโควตา") ||
                    status.contains("หมดอายุ") ||
                    status.contains("ไม่มี") -> app.beta.ui.components.BetaBannerTone.Error
                else -> app.beta.ui.components.BetaBannerTone.Info
            }

        BetaThemeRevealHost(state = revealState) {
            // Edge-to-edge grain paper background extends seamlessly beneath system bars
            Box(
                modifier =
                    Modifier.fillMaxSize()
                        .paperGrainBackground(t.bg)
            ) {
                val navLabels =
                    if (LocalDensity.current.fontScale >= 1.5f) listOf("วันนี้", "แผน", "ดูแล", "เงิน")
                    else roots.map { titles.getValue(it) }
                Row(
                    modifier =
                        Modifier.fillMaxSize()
                            .windowInsetsPadding(WindowInsets.displayCutout)
                            .imePadding()
                ) {
                    if (wide && showNav)
                        NavigationRail(
                            modifier = Modifier.statusBarsPadding().navigationBarsPadding(),
                            windowInsets = WindowInsets(0),
                            containerColor = t.surface.copy(alpha = 0.86f),
                            contentColor = t.ink,
                        ) {
                            roots.forEachIndexed { _, key ->
                                val isSelected = active == key
                                val iconScaleState =
                                    animateFloatAsState(
                                        targetValue = if (isSelected && !reduceMotion) 1.12f else 1f,
                                        animationSpec = BetaMotionSpec.fastSpatial(reduceMotion),
                                        label = "railScale",
                                    )
                                NavigationRailItem(
                                    selected = isSelected,
                                    onClick = {
                                        haptic.performHapticFeedback(
                                            androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove
                                        )
                                        go(key)
                                    },
                                    icon = {
                                        Box(
                                            Modifier.graphicsLayer {
                                                val s = iconScaleState.value
                                                scaleX = s
                                                scaleY = s
                                            }
                                        ) {
                                            NavVectorIcon(
                                                key,
                                                if (isSelected) t.accent else t.muted,
                                                Modifier.size(22.dp),
                                            )
                                        }
                                    },
                                    label = { Text(titles.getValue(key)) },
                                )
                            }
                        }
                    Box(
                        modifier =
                            Modifier.weight(1f)
                                .fillMaxHeight()
                                .nestedScroll(headerState.nestedScrollConnection)
                    ) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            if (route != "today" || prefs["started"] == "1") {
                                BetaCollapsingHeader(
                                    state = headerState,
                                    leading = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(BetaSpacing.xs),
                                        ) {
                                            if (route !in roots)
                                                GlassIconButton({ nav.popBackStack() }, "กลับ") {
                                                    Icon(
                                                        Icons.AutoMirrored.Outlined.ArrowBack,
                                                        null,
                                                        modifier = Modifier.size(20.dp),
                                                    )
                                                }
                                            if (route !in setOf("today", "workout", "food", "chat"))
                                                TopBarAvatar(route, slot) { go("chat") }
                                        }
                                    },
                                    title = { collapseFractionProvider ->
                                        AnimatedContent(
                                            targetState = route,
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
                                                        ) { it / 5 }) togetherWith
                                                        fadeOut(
                                                            tween(
                                                                BetaMotionDuration.short,
                                                                easing = BetaMotionEasing.EmphasizedExit,
                                                            )
                                                        )
                                                }
                                            },
                                            label = "topBarTitle",
                                        ) { targetRoute ->
                                            Column {
                                                Text(
                                                    titles.getValue(targetRoute),
                                                    color = t.ink,
                                                    style = MaterialTheme.typography.headlineSmall,
                                                )
                                                if (targetRoute == "today")
                                                    Text(
                                                        thaiDate(now.toLocalDate()),
                                                        color = t.muted,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        modifier =
                                                            Modifier.graphicsLayer {
                                                                alpha = (1f - collapseFractionProvider() * 1.4f)
                                                                    .coerceIn(0f, 1f)
                                                            },
                                                    )
                                            }
                                        }
                                    },
                                    trailing = {
                                        if (route != "profile")
                                            GlassIconButton({ go("profile") }, "โปรไฟล์") {
                                                Icon(
                                                    Icons.Outlined.Settings,
                                                    null,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                    },
                                )
                            } else {
                                Spacer(Modifier.statusBarsPadding())
                            }
                            if (busy)
                                LinearProgressIndicator(
                                    Modifier.fillMaxWidth().height(2.dp),
                                    color = t.accent,
                                    trackColor = t.surfaceRaised,
                                )
                            val currentModel = rememberUpdatedState(model)
                            val currentPrefs = rememberUpdatedState(prefs)
                            val currentTime = rememberUpdatedState(now)
                            val currentSlot = rememberUpdatedState(slot)
                            val navigate = rememberUpdatedState(go)
                            val savedJustNow = rememberUpdatedState(undo == snap.revision && status.isNotBlank())
                            LaunchedEffect(context.resources) {
                                withContext(Dispatchers.IO) { preloadBetaMascotBitmaps(context.resources) }
                            }
                            val navBarInsetDp =
                                with(LocalDensity.current) {
                                    WindowInsets.navigationBars.getBottom(this).toDp()
                                }
                            val bottomContentClearance =
                                if (showNav && !wide) 108.dp + navBarInsetDp
                                else 28.dp + navBarInsetDp
                            @OptIn(ExperimentalSharedTransitionApi::class)
                            SharedTransitionLayout(modifier = Modifier.weight(1f)) {
                                NavHost(
                                    nav,
                                    "today",
                                    Modifier.fillMaxSize().haze(hazeState),
                                    enterTransition = {
                                        val from = initialState.destination.route
                                        val to = targetState.destination.route
                                        if (from in roots && to in roots) {
                                            BetaTransitions.sharedAxisXEnter(
                                                forward = roots.indexOf(to) >= roots.indexOf(from),
                                                reduceMotion = reduceMotion,
                                                spatialSpec = navSpatialSpec,
                                                effectsSpec = navEffectsEnter,
                                            )
                                        } else {
                                            BetaTransitions.containerEnter(
                                                reduceMotion = reduceMotion,
                                                spatialSpec = navSpatialSpec,
                                                effectsSpec = navEffectsEnter,
                                            )
                                        }
                                    },
                                    exitTransition = {
                                        val from = initialState.destination.route
                                        val to = targetState.destination.route
                                        if (from in roots && to in roots) {
                                            BetaTransitions.sharedAxisXExit(
                                                forward = roots.indexOf(to) >= roots.indexOf(from),
                                                reduceMotion = reduceMotion,
                                                spatialSpec = navSpatialSpec,
                                                effectsSpec = navEffectsExit,
                                            )
                                        } else {
                                            BetaTransitions.containerExit(
                                                reduceMotion = reduceMotion,
                                                spatialSpec = navSpatialSpec,
                                                effectsSpec = navEffectsExit,
                                            )
                                        }
                                    },
                                    popEnterTransition = {
                                        val from = initialState.destination.route
                                        val to = targetState.destination.route
                                        if (from in roots && to in roots) {
                                            BetaTransitions.sharedAxisXEnter(
                                                forward = roots.indexOf(to) >= roots.indexOf(from),
                                                reduceMotion = reduceMotion,
                                                spatialSpec = navSpatialSpec,
                                                effectsSpec = navEffectsEnter,
                                            )
                                        } else {
                                            BetaTransitions.popContainerEnter(
                                                reduceMotion = reduceMotion,
                                                spatialSpec = navSpatialSpec,
                                                effectsSpec = navEffectsEnter,
                                            )
                                        }
                                    },
                                    popExitTransition = {
                                        val from = initialState.destination.route
                                        val to = targetState.destination.route
                                        if (from in roots && to in roots) {
                                            BetaTransitions.sharedAxisXExit(
                                                forward = roots.indexOf(to) >= roots.indexOf(from),
                                                reduceMotion = reduceMotion,
                                                spatialSpec = navSpatialSpec,
                                                effectsSpec = navEffectsExit,
                                            )
                                        } else {
                                            BetaTransitions.popContainerExit(
                                                reduceMotion = reduceMotion,
                                                spatialSpec = navSpatialSpec,
                                                effectsSpec = navEffectsExit,
                                            )
                                        }
                                    },
                                ) {
                                    titles.keys.forEach { page ->
                                        composable(page) {
                                            CompositionLocalProvider(
                                                LocalSharedTransitionScope provides this@SharedTransitionLayout,
                                                LocalNavAnimatedVisibilityScope provides this@composable,
                                            ) {
                                            val model = currentModel.value
                                            val prefs = currentPrefs.value
                                            val now = currentTime.value
                                            val pageSlot =
                                                if (page in setOf("today", "chat", "workout", "food"))
                                                    currentSlot.value
                                                else 0
                                            val go: Go = remember { { target -> navigate.value(target) } }
                                            val list = rememberLazyListState()
                                            if (BuildConfig.BUILD_TYPE == "benchmark")
                                                FrameRun.Scenario(page, list, d, go)
                                            val b = model.snapshot.book
                                            val planDate =
                                                if (page == "plan")
                                                    d.planDate.collectAsStateWithLifecycle().value
                                                else null
                                            val moneyPrefs =
                                                if (page == "finance")
                                                    d.moneyOptions.collectAsStateWithLifecycle().value
                                                else emptyMap()
                                            val filter =
                                                remember(moneyPrefs, now.toLocalDate()) {
                                                    MoneyFilter(
                                                        now.toLocalDate(),
                                                        moneyPrefs["period"] ?: "เดือนนี้",
                                                        moneyPrefs["filter"] ?: "ทุกหมวด",
                                                        moneyPrefs["from"].orEmpty(),
                                                        moneyPrefs["until"].orEmpty(),
                                                        moneyPrefs["search"].orEmpty(),
                                                    )
                                                }
                                            var balance by
                                                remember(model, filter) { mutableStateOf<Balance?>(null) }
                                            if (page == "finance")
                                                LaunchedEffect(model, filter) {
                                                    balance =
                                                        withContext(Dispatchers.Default) {
                                                            filter.select(model.money)
                                                        }
                                                }
                                            var refreshing by remember { mutableStateOf(false) }
                                            val refreshScope = rememberCoroutineScope()
                                            val pullState =
                                                androidx.compose.material3.pulltorefresh.rememberPullToRefreshState()
                                            @OptIn(ExperimentalMaterial3Api::class)
                                            androidx.compose.material3.pulltorefresh.PullToRefreshBox(
                                                isRefreshing = refreshing,
                                                onRefresh = {
                                                    if (!refreshing) {
                                                        haptic.performHapticFeedback(
                                                            androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove
                                                        )
                                                        refreshing = true
                                                        d.refresh()
                                                        refreshScope.launch {
                                                            delay(BetaMotionDuration.long.toLong())
                                                            refreshing = false
                                                        }
                                                    }
                                                },
                                                state = pullState,
                                                modifier = Modifier.fillMaxSize(),
                                                indicator = {
                                                    androidx.compose.material3.pulltorefresh.PullToRefreshDefaults.Indicator(
                                                        state = pullState,
                                                        isRefreshing = refreshing,
                                                        modifier = Modifier.align(Alignment.TopCenter),
                                                        containerColor = t.surfaceRaised,
                                                        color = t.accent,
                                                    )
                                                },
                                            ) {
                                                var previewLook by
                                                    remember { mutableStateOf<Pair<String, Int>?>(null) }
                                                val slotLabels =
                                                    remember { listOf("เช้า", "ทำงาน", "เย็น", "พัก", "กลางคืน") }
                                                LazyColumn(
                                                    Modifier.align(Alignment.TopCenter)
                                                        .then(
                                                            if (wide) Modifier.widthIn(max = 760.dp)
                                                            else Modifier
                                                        )
                                                        .fillMaxSize(),
                                                    list,
                                                    contentPadding =
                                                        if (page == "plan")
                                                            PaddingValues(12.dp, 8.dp, 12.dp, bottomContentClearance)
                                                        else PaddingValues(16.dp, 8.dp, 16.dp, bottomContentClearance),
                                                    verticalArrangement = Arrangement.spacedBy(14.dp),
                                                ) {
                                                    when (page) {
                                                        "today" ->
                                                            today(
                                                                d = d,
                                                                b = b,
                                                                prefs = prefs,
                                                                now = now,
                                                                slot = pageSlot,
                                                                go = go,
                                                                model = model,
                                                                listState = list,
                                                                savedRecently = savedJustNow.value,
                                                            )
                                                        "plan" -> planner(d, b, now, planDate, model)
                                                        "finance" ->
                                                            finance(d, b, now, moneyPrefs, model, filter, balance)
                                                        "care" -> care(d, b, prefs, now, go)
                                                        "backup" -> item("backup") { BackupScreen(d, b, go) }
                                                        "profile" -> item("settings") { Profile(d, prefs, go) }
                                                        "chat" -> {
                                                            item("chat") {
                                                                Chat(
                                                                    d,
                                                                    b,
                                                                    prefs,
                                                                    now,
                                                                    nav.previousBackStackEntry?.destination?.route
                                                                        ?: "today",
                                                                    pageSlot,
                                                                    model,
                                                                )
                                                            }
                                                            chatAgenda(model, now, d, go)
                                                        }
                                                    "closet" -> {
                                                        item("closet-header") {
                                                            BetaCard(
                                                                modifier =
                                                                    Modifier.betaStaggeredItem(
                                                                        0,
                                                                        "closet-header",
                                                                    )
                                                            ) {
                                                                LiveBadge(
                                                                    label = "WARDROBE • ทุกลุคของเบต้า",
                                                                    active = true,
                                                                )
                                                                Title("ตู้เสื้อผ้าของเบต้า")
                                                                Text(
                                                                    "ลุคจะเปลี่ยนตามหน้าจอและช่วงเวลาในวัน • แตะที่รูปเพื่อดูภาพขยาย",
                                                                    color = t.muted,
                                                                    style = MaterialTheme.typography.bodySmall,
                                                                )
                                                            }
                                                        }
                                                        itemsIndexed(
                                                            titles.keys.toList(),
                                                            key = { _, it -> it },
                                                        ) { idx, key ->
                                                            val screenTitle = titles.getValue(key)
                                                            BetaCard(
                                                                modifier =
                                                                    betaAnimateItem()
                                                                        .betaStaggeredItem(
                                                                            idx + 1,
                                                                            "closet-$key",
                                                                        ),
                                                                padding = PaddingValues(BetaSpacing.md),
                                                            ) {
                                                                Row(
                                                                    modifier = Modifier.fillMaxWidth(),
                                                                    horizontalArrangement =
                                                                        Arrangement.SpaceBetween,
                                                                    verticalAlignment =
                                                                        Alignment.CenterVertically,
                                                                ) {
                                                                    Text(
                                                                        text = screenTitle,
                                                                        color = t.ink,
                                                                        style =
                                                                            MaterialTheme.typography.titleMedium,
                                                                    )
                                                                    Tag("5 ช่วงเวลา")
                                                                }
                                                                Row(
                                                                    modifier =
                                                                        Modifier.fillMaxWidth()
                                                                            .horizontalScroll(
                                                                                rememberScrollState()
                                                                            ),
                                                                    horizontalArrangement =
                                                                        Arrangement.spacedBy(
                                                                            BetaSpacing.sm
                                                                        ),
                                                                ) {
                                                                    repeat(5) { slotIdx ->
                                                                        val slotLabel = slotLabels[slotIdx]
                                                                        val tileSrc =
                                                                            remember(key, slotIdx) {
                                                                                androidx.compose.foundation.interaction.MutableInteractionSource()
                                                                            }
                                                                        val tileShape =
                                                                            RoundedCornerShape(
                                                                                BetaRadius.lg
                                                                            )
                                                                        Column(
                                                                            modifier =
                                                                                Modifier.pressScale(
                                                                                        tileSrc,
                                                                                        0.96f,
                                                                                    )
                                                                                    .clip(tileShape)
                                                                                    .background(
                                                                                        t.surfaceRaised,
                                                                                        tileShape,
                                                                                    )
                                                                                    .border(
                                                                                        0.75.dp,
                                                                                        t.borderSubtle,
                                                                                        tileShape,
                                                                                    )
                                                                                    .clickable(
                                                                                        interactionSource =
                                                                                            tileSrc,
                                                                                        indication = null,
                                                                                    ) {
                                                                                        previewLook =
                                                                                            key to slotIdx
                                                                                    }
                                                                                    .semantics {
                                                                                        contentDescription =
                                                                                            "$screenTitle ลุค$slotLabel"
                                                                                    }
                                                                                    .padding(
                                                                                        BetaSpacing.xs
                                                                                    ),
                                                                            horizontalAlignment =
                                                                                Alignment.CenterHorizontally,
                                                                            verticalArrangement =
                                                                                Arrangement.spacedBy(
                                                                                    BetaSpacing.xxs
                                                                                ),
                                                                        ) {
                                                                            Portrait(key, slotIdx, 96)
                                                                            Text(
                                                                                text = slotLabel,
                                                                                color = t.muted,
                                                                                style =
                                                                                    MaterialTheme.typography.labelSmall,
                                                                            )
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                    else -> module(page, d, b, prefs, now, go, pageSlot)
                                                }
                                            }
                                            if (page == "closet") {
                                                previewLook?.let { (lookKey, lookSlot) ->
                                                    val lookTitle = titles[lookKey] ?: lookKey
                                                    val slotLabel = slotLabels.getOrElse(lookSlot) { "" }
                                                    BetaDialog(
                                                        onDismissRequest = { previewLook = null },
                                                        title = "$lookTitle • ลุค$slotLabel",
                                                        confirmLabel = "ปิด",
                                                        onConfirm = { previewLook = null },
                                                    ) {
                                                        Box(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            contentAlignment = Alignment.Center,
                                                        ) {
                                                            Portrait(lookKey, lookSlot, 220)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    }
                                }
                            }
                            }
                        }

                        // Floating frosted-glass bottom navigation overlaid on scrolling Haze source
                        if (showNav && !wide) {
                            TelemetryBottomBar(
                                roots = roots,
                                active = active,
                                labels = navLabels,
                                onSelect = go,
                                hazeState = hazeState,
                                modifier = Modifier.align(Alignment.BottomCenter),
                            )
                        }
                    }
                }

                // Custom top slide-down app toast overlay (no Toast.makeText, zero layout jump)
                BetaTopToastOverlay(
                    message = status,
                    canUndo = undo == snap.revision,
                    page = route,
                    slot = slot,
                    revision = snap.revision,
                    onUndo = { d.revert(snap.revision) },
                    onDismiss = { d.status.value = "" },
                    tone = toastTone,
                    closeIcon = Icons.Outlined.Close,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            }
        }
        val p by d.pending.collectAsStateWithLifecycle()
        p?.let { change ->
            BetaDialog(
                onDismissRequest = { if (!busy) d.pending.value = null },
                title = "ตรวจอีกครั้งนะคะ",
                confirmLabel = "ยืนยัน",
                onConfirm = { d.confirm(change) },
                confirmEnabled = !busy,
                dismissLabel = "กลับไปแก้",
                onDismiss = { if (!busy) d.pending.value = null },
            ) {
                Column(
                    Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(BetaSpacing.xs),
                ) {
                    Portrait(route, slot, 76)
                    Text(
                        change.proposal.summary,
                        color = t.ink,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}
