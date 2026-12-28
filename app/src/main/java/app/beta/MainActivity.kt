package app.beta

import android.graphics.BitmapFactory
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
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.*
import androidx.navigation.compose.*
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
val wideButton = Modifier.fillMaxWidth().heightIn(min = 50.dp)

typealias Go = (String) -> Unit

class MainActivity : ComponentActivity() {
    private val desk: Desk by viewModels()

    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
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
        text,
        color = telemetry.ink,
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp,
        lineHeight = 28.sp,
    )

@Composable
fun Tag(text: String) =
    Text(
        text,
        color = telemetry.accent,
        fontSize = 12.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.6.sp,
    )

@Composable
fun Action(label: String, click: () -> Unit) {
    val t = telemetry
    val source = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by
        animateFloatAsState(
            if (pressed) .97f else 1f,
            spring(dampingRatio = 0.7f, stiffness = 500f),
            label = "press",
        )
    Button(
        click,
        modifier = wideButton.scale(scale),
        interactionSource = source,
        shape = RoundedCornerShape(14.dp),
        colors =
            ButtonDefaults.buttonColors(
                containerColor = t.accent,
                contentColor = t.onAccent,
            ),
    ) {
        Text(label, fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun Link(label: String, click: () -> Unit) {
    val t = telemetry
    TextButton(
        click,
        modifier = Modifier.heightIn(min = 44.dp),
        colors = ButtonDefaults.textButtonColors(contentColor = if (t.dark) Color(0xFFFF8A75) else t.accent),
    ) {
        Text(label, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun Entry(label: String, v: String, set: (String) -> Unit) {
    val t = telemetry
    OutlinedTextField(
        v,
        set,
        label = { Text(label, color = t.muted) },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(13.dp),
        colors =
            OutlinedTextFieldDefaults.colors(
                focusedBorderColor = t.accent,
                unfocusedBorderColor = t.border,
                focusedContainerColor = t.surface,
                unfocusedContainerColor = t.surface,
                focusedTextColor = t.ink,
                unfocusedTextColor = t.ink,
                cursorColor = t.accent,
            ),
    )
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Choices(labels: List<String>, selected: String = "", click: (String) -> Unit) {
    val t = telemetry
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        labels.forEach { s ->
            val isSelected = selected == s
            FilterChip(
                selected = isSelected,
                onClick = { click(s) },
                label = {
                    Text(
                        s,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    )
                },
                shape = RoundedCornerShape(10.dp),
                colors =
                    FilterChipDefaults.filterChipColors(
                        containerColor = t.surfaceRaised,
                        labelColor = t.muted,
                        selectedContainerColor = t.accentSoft,
                        selectedLabelColor = if (t.dark) Color(0xFFFF9885) else t.accent,
                    ),
                border =
                    FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = t.border,
                        selectedBorderColor = t.accent.copy(alpha = 0.7f),
                    ),
            )
        }
    }
}

private val artCache = android.util.LruCache<Int, ImageBitmap>(18)

internal fun preloadArt(resources: android.content.res.Resources, id: Int) {
    if (artCache.get(id) == null) {
        BitmapFactory.decodeResource(resources, id)?.asImageBitmap()?.let { artCache.put(id, it) }
    }
}

@Composable
private fun Art(id: Int, alt: String?, modifier: Modifier) {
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
    val nod = remember { Animatable(0f) }
    LaunchedEffect(revision) {
        nod.snapTo(0f)
        nod.animateTo(1f, tween(105))
        nod.animateTo(0f, tween(145))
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
    val shape = RoundedCornerShape(11.dp)
    Box(
        modifier =
            Modifier.size(42.dp)
                .clip(shape)
                .background(
                    Brush.verticalGradient(listOf(t.surfaceRaised, t.surface)),
                    shape,
                )
                .border(1.dp, t.border, shape)
                .clickable(onClick = open),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Avatar(page, slot, 40, open)
    }
}

@Composable
fun Portrait(page: String, slot: Int, size: Int) {
    var show by remember { mutableStateOf(false) }
    Avatar(page, slot, size) { show = true }
    if (show)
        AlertDialog(
            onDismissRequest = { show = false },
            text = {
                val (id, alt) = looks.getValue("beta_${page}_$slot")
                Art(id, alt, Modifier.fillMaxWidth().aspectRatio(.9f))
            },
            confirmButton = { Link("ปิด") { show = false } },
        )
}

@Composable
fun Beta(d: Desk) {
    val display by d.display.collectAsStateWithLifecycle()
    val settings by d.screenOptions.collectAsStateWithLifecycle()
    val prefs = settings ?: return
    val model = display ?: return
    val snap = model.snapshot
    val dark =
        when (prefs["theme"]) {
            "สว่าง" -> false
            "ระบบ" -> isSystemInDarkTheme()
            else -> true
        }
    val palette = if (dark) DarkTelemetry else LightTelemetry
    val scheme =
        (if (dark) darkColorScheme() else lightColorScheme()).copy(
            surface = palette.bg,
            background = palette.bg,
            onSurface = palette.ink,
            onBackground = palette.ink,
            primary = palette.accent,
            onPrimary = palette.onAccent,
            onSurfaceVariant = palette.muted,
            surfaceContainer = palette.surface,
            surfaceContainerHigh = palette.surfaceRaised,
            secondaryContainer = palette.accentSoft,
            onSecondaryContainer = palette.ink,
            outline = palette.border,
            outlineVariant = palette.borderSubtle,
        )
    val thai = remember { FontFamily(Font(R.font.thai), Font(R.font.thai_bold, FontWeight.Bold)) }
    val type = remember { Typography() }
    CompositionLocalProvider(LocalTelemetry provides palette) {
        MaterialTheme(
            colorScheme = scheme,
            typography =
                type.copy(
                    bodyLarge = type.bodyLarge.copy(fontFamily = thai, lineHeight = 25.sp),
                    bodyMedium = type.bodyMedium.copy(fontFamily = thai, lineHeight = 22.sp),
                    labelLarge = type.labelLarge.copy(fontFamily = thai, lineHeight = 22.sp),
                    labelMedium = type.labelMedium.copy(fontFamily = thai, lineHeight = 19.sp),
                ),
        ) {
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
        val context = LocalContext.current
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
        Surface(modifier = Modifier.fillMaxSize(), color = t.bg, contentColor = t.ink) {
            val navLabels =
                if (LocalDensity.current.fontScale >= 1.5f) listOf("วันนี้", "แผน", "ดูแล", "เงิน")
                else roots.map { titles.getValue(it) }
            Row(Modifier.safeDrawingPadding().imePadding()) {
                if (wide && showNav)
                    NavigationRail(
                        windowInsets = WindowInsets(0),
                        containerColor = t.surface,
                        contentColor = t.ink,
                    ) {
                        roots.forEachIndexed { i, key ->
                            val isSelected = active == key
                            NavigationRailItem(
                                isSelected,
                                { go(key) },
                                {
                                    NavVectorIcon(
                                        key,
                                        if (isSelected) t.accent else t.muted,
                                        Modifier.size(22.dp),
                                    )
                                },
                                label = { Text(titles.getValue(key)) },
                            )
                        }
                    }
                Column(Modifier.weight(1f)) {
                    if (route != "today" || prefs["started"] == "1")
                        Row(
                            Modifier.fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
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
                            Column(Modifier.weight(1f)) {
                                Text(
                                    titles.getValue(route),
                                    color = t.ink,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp,
                                    lineHeight = 26.sp,
                                )
                                if (route == "today")
                                    Text(
                                        thaiDate(now.toLocalDate()),
                                        color = t.muted,
                                        fontSize = 12.sp,
                                        lineHeight = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                            }
                            if (route != "profile")
                                GlassIconButton({ go("profile") }, "โปรไฟล์") {
                                    Icon(
                                        Icons.Outlined.Settings,
                                        null,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                        }
                    if (busy)
                        LinearProgressIndicator(
                            Modifier.fillMaxWidth().height(2.dp),
                            color = t.accent,
                            trackColor = t.surfaceRaised,
                        )
                    TelemetryStatusBanner(
                        status = status,
                        canUndo = undo == snap.revision,
                        page = route,
                        slot = slot,
                        revision = snap.revision,
                        onUndo = { d.revert(snap.revision) },
                        onDismiss = { d.status.value = "" },
                        closeIcon = Icons.Outlined.Close,
                    )
                    val currentModel = rememberUpdatedState(model)
                    val currentPrefs = rememberUpdatedState(prefs)
                    val currentTime = rememberUpdatedState(now)
                    val currentSlot = rememberUpdatedState(slot)
                    val navigate = rememberUpdatedState(go)
                    NavHost(
                        nav,
                        "today",
                        Modifier.weight(1f),
                        enterTransition = { fadeIn(tween(200)) },
                        exitTransition = { fadeOut(tween(180)) },
                    ) {
                        titles.keys.forEach { page ->
                            composable(page) {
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
                                LazyColumn(
                                    Modifier.fillMaxSize(),
                                    list,
                                    contentPadding =
                                        if (page == "plan")
                                            PaddingValues(12.dp, 8.dp, 12.dp, 28.dp)
                                        else PaddingValues(16.dp, 8.dp, 16.dp, 28.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    when (page) {
                                        "today" -> today(d, b, prefs, now, pageSlot, go, model)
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
                                        "closet" ->
                                            items(titles.keys.toList(), key = { it }) { key ->
                                                Tag(titles.getValue(key))
                                                Row(
                                                    Modifier.horizontalScroll(rememberScrollState())
                                                ) {
                                                    repeat(5) { Portrait(key, it, 92) }
                                                }
                                            }
                                        else -> module(page, d, b, prefs, now, go, pageSlot)
                                    }
                                }
                            }
                        }
                    }
                    if (showNav && !wide)
                        TelemetryBottomBar(roots, active, navLabels, go)
                }
            }
        }
        val p by d.pending.collectAsStateWithLifecycle()
        p?.let { change ->
            AlertDialog(
                onDismissRequest = { if (!busy) d.pending.value = null },
                containerColor = t.surface,
                titleContentColor = t.ink,
                textContentColor = t.ink,
                title = { Title("ตรวจอีกครั้งนะคะ") },
                text = {
                    Column(
                        Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Portrait(route, slot, 76)
                        Text(change.proposal.summary, color = t.ink)
                    }
                },
                confirmButton = {
                    Button(
                        { d.confirm(change) },
                        enabled = !busy,
                        colors = ButtonDefaults.buttonColors(containerColor = t.accent),
                    ) {
                        Text("ยืนยัน")
                    }
                },
                dismissButton = { Link("กลับไปแก้") { if (!busy) d.pending.value = null } },
            )
        }
        }
    }
}
