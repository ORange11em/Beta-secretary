package app.beta

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.beta.ui.components.BetaCard
import app.beta.ui.components.BetaCategoryDonutChart
import app.beta.ui.components.BetaChip
import app.beta.ui.components.BetaCookieAvatar
import app.beta.ui.components.BetaFloatingPetalsCanvas
import app.beta.ui.components.BetaGradientShineButton
import app.beta.ui.components.BetaMascot
import app.beta.ui.components.BetaMood
import app.beta.ui.components.BetaMorphingSubmitButton
import app.beta.ui.components.BetaOdometerMoneyText
import app.beta.ui.components.BetaOutlinedButton
import app.beta.ui.components.BetaSegmentedControl
import app.beta.ui.components.BetaWellnessBentoGrid
import app.beta.ui.components.MorphButtonPhase
import app.beta.ui.components.preloadBetaMascotBitmaps
import app.beta.ui.motion.BetaTypingDots
import app.beta.ui.theme.BetaRadius
import app.beta.ui.theme.BetaSpacing
import app.beta.ui.theme.BetaTheme
import app.beta.ui.theme.BetaThemeTokens
import app.beta.ui.theme.paperGrainBackground
import app.beta.ui.theme.stitchedBorder
import java.io.File
import kotlinx.serialization.json.*
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h720dp-xhdpi")
class RenderScreensTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Composable
    private fun TelemetryPreviewTheme(dark: Boolean = false, content: @Composable () -> Unit) {
        val ctx = LocalContext.current
        remember {
            preloadBetaMascotBitmaps(ctx.resources)
            preloadArt(ctx.resources, looks.getValue("beta_today_0").first)
            preloadArt(ctx.resources, looks.getValue("beta_plan_1").first)
            preloadArt(ctx.resources, looks.getValue("beta_workout_2").first)
            preloadArt(ctx.resources, looks.getValue("beta_food_1").first)
            preloadArt(ctx.resources, looks.getValue("beta_chat_0").first)
            preloadArt(ctx.resources, chibiIds.getValue("beta_workout_2"))
            true
        }
        BetaTheme(darkTheme = dark, dynamicColor = false, reduceMotion = false) {
            Box(
                Modifier.fillMaxSize()
                    .paperGrainBackground(telemetry.bg)
            ) {
                CompositionLocalProvider(LocalContentColor provides telemetry.ink) {
                    content()
                }
            }
        }
    }

    private fun saveCapture(name: String) {
        rule.mainClock.advanceTimeBy(1200)
        rule.waitForIdle()
        val out = File("build/rendered-screens").apply { mkdirs() }
        val file = File(out, "$name.png")
        val view = rule.activity.window.decorView
        val bmp =
            Bitmap.createBitmap(
                view.width.coerceAtLeast(1),
                view.height.coerceAtLeast(1),
                Bitmap.Config.ARGB_8888,
            )
        view.draw(Canvas(bmp))
        file.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        assertTrue("Screenshot $name should be non-empty", file.length() > 1000)
    }

    @Composable
    private fun TodayScreenPreview() {
        val t = telemetry
        val sem = BetaThemeTokens.semantic
        val heroShape = RoundedCornerShape(BetaRadius.card)
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "วันนี้",
                        color = t.ink,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "วันพุธที่ 30 ธ.ค. 2569",
                        color = t.muted,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
                GlassIconButton({}, "โปรไฟล์") {
                    Icon(Icons.Outlined.Settings, null, modifier = Modifier.size(20.dp))
                }
            }
            LazyColumn(
                Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item("hero") {
                    Box(
                        Modifier.fillMaxWidth()
                            .clip(heroShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        sem.softPinkContainer,
                                        if (t.dark) Color(0xFF3E1F36) else Color(0xFFFFEBF3),
                                    )
                                ),
                                heroShape,
                            )
                            .stitchedBorder(inset = 6.dp, cornerRadius = BetaRadius.card - 6.dp)
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Column(
                                Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                LiveBadge("อรุณสวัสดิ์ค่ะ", active = true)
                                Text(
                                    "วันนี้อยากเริ่มจากอะไรดีคะ?",
                                    color = t.ink,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    "จิ้มเบต้าเล่นได้นะ ✦",
                                    color = t.muted,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                Box(
                                    Modifier.clip(CircleShape)
                                        .background(t.surface.copy(alpha = if (t.dark) 0.55f else 0.85f))
                                        .border(0.75.dp, t.accent.copy(alpha = 0.45f), CircleShape)
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        "คุยกับเบต้า →",
                                        color = sem.accentText,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                            BetaMascot(
                                mood = BetaMood.Normal,
                                size = 124.dp,
                                showMorphBackdrop = true,
                                showSparkles = true,
                                enableTapReaction = false,
                                speechBubbleAlignTopStart = true,
                            )
                        }
                    }
                }
                item("add-cta") {
                    BetaGradientShineButton(
                        label = "+ เพิ่มกิจกรรม",
                        onClick = {},
                    )
                }
                item("bento") {
                    BetaWellnessBentoGrid(
                        waterMl = 1500L,
                        waterGoalMl = 2000L,
                        workoutName = "แรงต้าน • Femboy",
                        workoutDone = 12,
                        workoutTotal = 21,
                        foodKcal = 1240,
                        foodProtein = 84,
                        onWaterClick = {},
                        onQuickAddWater = {},
                        onWorkoutClick = {},
                        onFoodClick = {},
                    )
                }
            }
            TelemetryBottomBar(
                roots = roots,
                active = "today",
                labels = listOf("วันนี้", "วางแผน", "ดูแลตัวเอง", "การเงิน"),
                onSelect = {},
            )
        }
    }

    @Test
    fun renderWelcome() {
        rule.setContent {
            TelemetryPreviewTheme(dark = false) {
                val t = telemetry
                val sem = BetaThemeTokens.semantic
                val shape = RoundedCornerShape(BetaRadius.card)
                Box(Modifier.fillMaxSize()) {
                    BetaFloatingPetalsCanvas(Modifier.fillMaxSize())
                    Column(
                        Modifier.fillMaxSize().padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Spacer(Modifier.height(4.dp))
                        Box(
                            Modifier.fillMaxWidth()
                                .weight(1f)
                                .clip(shape)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            sem.softPinkContainer,
                                            Color(0xFFFFEDF5),
                                            sem.lavenderContainer.copy(alpha = 0.65f),
                                        )
                                    ),
                                    shape,
                                )
                                .stitchedBorder(inset = 6.dp, cornerRadius = BetaRadius.card - 6.dp)
                        ) {
                            Box(Modifier.align(Alignment.TopCenter).padding(top = 20.dp)) {
                                LiveBadge("BETA • STRAWBERRY MILK", active = true)
                            }
                            Column(
                                Modifier.align(Alignment.Center).padding(horizontal = 20.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                BetaMascot(
                                    mood = BetaMood.Happy,
                                    size = 186.dp,
                                    showMorphBackdrop = true,
                                    showSparkles = true,
                                    enableTapReaction = false,
                                )
                                Text(
                                    "สวัสดีค่ะ เบต้าเอง",
                                    color = t.ink,
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    "มาจัดวันของเราให้ง่ายและน่ารักขึ้นกันนะคะ ✦",
                                    color = t.muted,
                                    style = MaterialTheme.typography.bodyMedium,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                        BetaGradientShineButton("เริ่มด้วยสมุดเปล่า", onClick = {})
                        BetaOutlinedButton("นำเข้าจาก Orange Fit", onClick = {})
                        Text(
                            "เก็บข้อมูลในเครื่อง • ไม่มีบัญชีออนไลน์",
                            Modifier.fillMaxWidth(),
                            color = t.muted,
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }
        }
        saveCapture("welcome")
    }

    @Test
    fun renderLight360() {
        rule.setContent {
            TelemetryPreviewTheme(dark = false) {
                TodayScreenPreview()
            }
        }
        saveCapture("light360")
    }

    @Test
    fun renderDark360() {
        rule.setContent {
            TelemetryPreviewTheme(dark = true) {
                TodayScreenPreview()
            }
        }
        saveCapture("dark360")
    }

    @Test
    fun renderPlan() {
        rule.setContent {
            TelemetryPreviewTheme(dark = false) {
                val t = telemetry
                val sem = BetaThemeTokens.semantic
                val days = listOf("จ" to "28", "อ" to "29", "พ" to "30", "พฤ" to "31", "ศ" to "1", "ส" to "2", "อา" to "3")
                val hasEvent = setOf(0, 2, 3, 5)
                Column(Modifier.fillMaxSize()) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "วางแผน",
                                color = t.ink,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                "ธันวาคม 2569",
                                color = t.muted,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                        GlassIconButton({}, "โปรไฟล์") {
                            Icon(Icons.Outlined.Settings, null, modifier = Modifier.size(20.dp))
                        }
                    }
                    LazyColumn(
                        Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item("week-strip") {
                            BetaCard(
                                containerColor = sem.lavenderContainer,
                                padding = PaddingValues(14.dp),
                            ) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("‹  7 วัน", color = t.muted, style = MaterialTheme.typography.labelMedium)
                                    Text(
                                        "สัปดาห์นี้",
                                        color = t.ink,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text("7 วัน  ›", color = t.muted, style = MaterialTheme.typography.labelMedium)
                                }
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    days.forEachIndexed { i, (dow, num) ->
                                        val selected = i == 2
                                        Column(
                                            Modifier.clip(RoundedCornerShape(18.dp))
                                                .background(if (selected) t.accent else Color.Transparent)
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(3.dp),
                                        ) {
                                            Text(
                                                dow,
                                                color = if (selected) t.onAccent else t.muted,
                                                style = MaterialTheme.typography.labelSmall,
                                            )
                                            Text(
                                                num,
                                                color = if (selected) t.onAccent else t.ink,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            Box(
                                                Modifier.size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        when {
                                                            i !in hasEvent -> Color.Transparent
                                                            selected -> t.onAccent
                                                            else -> t.accent
                                                        }
                                                    )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        item("agenda-1") {
                            BetaCard(accentBorder = t.accent.copy(alpha = 0.35f)) {
                                LiveBadge("09:00 • กำลังจะมาถึง", active = true)
                                Title("ประชุมทีมออกแบบ")
                                Text(
                                    "อัปเดตธีม Strawberry Milk และเช็กสระภาษาไทย",
                                    color = t.muted,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                        item("agenda-2") {
                            BetaCard(containerColor = sem.babyBlueContainer.copy(alpha = 0.55f)) {
                                LiveBadge("18:00 • ออกกำลังกาย", active = false)
                                Title("ฝึกแรงต้าน 5 ท่า • Femboy")
                                Text(
                                    "3 เซตต่อท่า • พัก 45 วินาที พร้อมเสียงนำภาษาไทย",
                                    color = t.muted,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                        item("agenda-3") {
                            BetaCard {
                                LiveBadge("22:30 • นาฬิกาปลุก", active = false)
                                Title("เตรียมเข้านอน • โหมดพักผ่อน")
                                Text(
                                    "ปิดไฟหน้าจอและดื่มน้ำจิบเล็กน้อยก่อนนอน",
                                    color = t.muted,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }
                    TelemetryBottomBar(
                        roots = roots,
                        active = "plan",
                        labels = listOf("วันนี้", "วางแผน", "ดูแลตัวเอง", "การเงิน"),
                        onSelect = {},
                    )
                }
            }
        }
        saveCapture("plan")
    }

    @Test
    fun renderWorkout() {
        rule.setContent {
            TelemetryPreviewTheme(dark = false) {
                val t = telemetry
                Column(Modifier.fillMaxSize()) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        GlassIconButton({}, "กลับ") {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, null, modifier = Modifier.size(20.dp))
                        }
                        Text(
                            "ฝึก",
                            Modifier.weight(1f),
                            color = t.ink,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        GlassIconButton({}, "โปรไฟล์") {
                            Icon(Icons.Outlined.Settings, null, modifier = Modifier.size(20.dp))
                        }
                    }
                    LazyColumn(
                        Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item {
                            BetaHeroCard(
                                page = "workout",
                                slot = 2,
                                badge = "วันนี้ • แรงต้าน",
                                title = "ฝึกแรงต้าน 3 เซต",
                                subtitle = "พรุ่งนี้ • คาร์ดิโอ",
                                actionLabel = "เริ่มโหมดฝึกสด",
                                onAction = {},
                                onPortraitClick = {},
                            ) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    TelemetryStat("PROGRESS", "57", "%", Modifier.weight(1f))
                                    Box(Modifier.width(1.dp).height(32.dp).align(Alignment.CenterVertically).background(t.border))
                                    TelemetryStat("COMPLETED", "12/21", "", Modifier.weight(1f))
                                    Box(Modifier.width(1.dp).height(32.dp).align(Alignment.CenterVertically).background(t.border))
                                    TelemetryStat("LEVEL", "ปานกลาง", "", Modifier.weight(1f))
                                }
                            }
                        }
                        item {
                            BetaCard(padding = PaddingValues(14.dp)) {
                                BetaSegmentedControl(listOf("ทั่วไป", "Femboy", "พัก"), "Femboy") {}
                                BetaSegmentedControl(listOf("เบา", "ปานกลาง", "หนัก"), "ปานกลาง") {}
                            }
                        }
                        item {
                            WorkoutCircuitTrack(
                                stations = strength.map { it.title.substringBefore(" •") },
                                completed = listOf(true, true, true, false, false),
                                activeIndex = 3,
                            )
                        }
                    }
                    TelemetryBottomBar(
                        roots = roots,
                        active = "care",
                        labels = listOf("วันนี้", "วางแผน", "ดูแลตัวเอง", "การเงิน"),
                        onSelect = {},
                    )
                }
            }
        }
        saveCapture("workout")
    }

    @Test
    fun renderFood() {
        val sampleScan =
            ScannedFood(
                name = "อกไก่นุ่ม 7-11 พริกไทยดำ",
                kcal = 110,
                protein = 22,
                sodium = 360,
                servings = 1.0,
                note = "ฉลากระบุต่อ 1 ซอง (90 กรัม)",
                source = "gemini-label",
            )
        rule.setContent {
            TelemetryPreviewTheme(dark = false) {
                val t = telemetry
                Column(Modifier.fillMaxSize()) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        GlassIconButton({}, "กลับ") {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, null, modifier = Modifier.size(20.dp))
                        }
                        Text(
                            "อาหาร",
                            Modifier.weight(1f),
                            color = t.ink,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        GlassIconButton({}, "โปรไฟล์") {
                            Icon(Icons.Outlined.Settings, null, modifier = Modifier.size(20.dp))
                        }
                    }
                    LazyColumn(
                        Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item {
                            BetaHeroCard(
                                page = "food",
                                slot = 1,
                                badge = "NUTRITION • TODAY",
                                title = "บันทึกมื้ออาหารวันนี้",
                                subtitle = "ประมาณจากรายการที่บันทึก",
                                actionLabel = "คุยกับเบต้า",
                                onAction = {},
                                onPortraitClick = {},
                            ) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    TelemetryStat("ENERGY", "1,240", "kcal", Modifier.weight(1f))
                                    Box(Modifier.width(1.dp).height(32.dp).align(Alignment.CenterVertically).background(t.border))
                                    TelemetryStat("PROTEIN", "84", "ก.", Modifier.weight(1f), valueColor = t.lime)
                                    Box(Modifier.width(1.dp).height(32.dp).align(Alignment.CenterVertically).background(t.border))
                                    TelemetryStat("SODIUM", "1,380", "มก.", Modifier.weight(1f))
                                }
                            }
                        }
                        item {
                            FoodScannerCard(
                                mode = ScanMode.LABEL,
                                hasGeminiKey = true,
                                scanning = false,
                                scannedResult = sampleScan,
                                scannedJpeg = null,
                                scanNotice = "อ่านฉลาก 7-11 ด้วย Gemini Vision แล้ว • ตรวจตัวเลขก่อนบันทึก",
                                scanError = "",
                                needsKeyPrompt = false,
                                onModeChange = {},
                                onTakePhoto = {},
                                onPickPhoto = {},
                                onOpenGeminiSettings = {},
                                onClearScan = {},
                            )
                        }
                    }
                    TelemetryBottomBar(
                        roots = roots,
                        active = "care",
                        labels = listOf("วันนี้", "วางแผน", "ดูแลตัวเอง", "การเงิน"),
                        onSelect = {},
                    )
                }
            }
        }
        saveCapture("food")
    }

    @Test
    fun renderFinance() {
        val sampleRows = rememberFinanceSampleRows()
        rule.setContent {
            TelemetryPreviewTheme(dark = false) {
                val t = telemetry
                val sem = BetaThemeTokens.semantic
                Column(Modifier.fillMaxSize()) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "การเงิน",
                                color = t.ink,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                "สรุปรับ–จ่ายในเครื่อง",
                                color = t.muted,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                        GlassIconButton({}, "โปรไฟล์") {
                            Icon(Icons.Outlined.Settings, null, modifier = Modifier.size(20.dp))
                        }
                    }
                    LazyColumn(
                        Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item("summary") {
                            BetaCard(
                                containerColor = sem.lavenderContainer,
                                padding = PaddingValues(16.dp),
                            ) {
                                Text(
                                    "ยอดคงเหลือเดือนนี้",
                                    color = t.muted,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                                BetaOdometerMoneyText(
                                    amountSatang = 1285000L,
                                    color = t.ink,
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                )
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    TelemetryStat("รายรับ", "+18,500", "฿", Modifier.weight(1f), valueColor = sem.success)
                                    TelemetryStat("รายจ่าย", "−5,650", "฿", Modifier.weight(1f), valueColor = t.accent)
                                }
                            }
                        }
                        item("period") {
                            BetaSegmentedControl(
                                labels = listOf("วันนี้", "เดือนนี้", "ทั้งหมด", "เลือกช่วง"),
                                selected = "เดือนนี้",
                                onSelect = {},
                            )
                        }
                        item("donut") {
                            BetaCategoryDonutChart(rows = sampleRows)
                        }
                        item("submit") {
                            BetaMorphingSubmitButton(
                                label = "+ บันทึกรายการ",
                                phase = MorphButtonPhase.Idle,
                                onClick = {},
                            )
                        }
                    }
                    TelemetryBottomBar(
                        roots = roots,
                        active = "finance",
                        labels = listOf("วันนี้", "วางแผน", "ดูแลตัวเอง", "การเงิน"),
                        onSelect = {},
                    )
                }
            }
        }
        saveCapture("finance")
    }

    @Test
    fun renderChat() {
        val suggestions = listOf("สรุปวันนี้", "จ่ายค่ากาแฟ 65 บาท", "เตือนดื่มน้ำ")
        rule.setContent {
            TelemetryPreviewTheme(dark = false) {
                val t = telemetry
                val sem = BetaThemeTokens.semantic
                Column(Modifier.fillMaxSize()) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        GlassIconButton({}, "กลับ") {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, null, modifier = Modifier.size(20.dp))
                        }
                        Text(
                            "คุยกับเบต้า",
                            Modifier.weight(1f),
                            color = t.ink,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        GlassIconButton({}, "โปรไฟล์") {
                            Icon(Icons.Outlined.Settings, null, modifier = Modifier.size(20.dp))
                        }
                    }
                    Column(
                        Modifier.weight(1f).padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        BetaCard(
                            containerColor = sem.softPinkContainer,
                            padding = PaddingValues(14.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                BetaCookieAvatar(isTyping = true, size = 72.dp) {
                                    BetaMascot(
                                        mood = BetaMood.Wink,
                                        size = 60.dp,
                                        showMorphBackdrop = false,
                                        showSparkles = false,
                                        enableTapReaction = false,
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    LiveBadge("ออนไลน์ในเครื่อง", active = true)
                                    Text(
                                        "พิมพ์บอกเบต้าเป็นภาษาไทยได้เลยค่ะ",
                                        color = t.ink,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        "ถามยืนยันก่อนบันทึกทุกครั้ง",
                                        color = t.muted,
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            Box(
                                Modifier.widthIn(max = 260.dp)
                                    .clip(RoundedCornerShape(22.dp, 22.dp, 6.dp, 22.dp))
                                    .background(t.accent)
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    "ดื่มน้ำไป 2 ขวด ขวดละ 600 มล.",
                                    color = t.onAccent,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                            BetaCard(
                                modifier = Modifier.widthIn(max = 282.dp),
                                containerColor = t.surface,
                                padding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            ) {
                                Text(
                                    "บันทึกน้ำดื่ม +1,200 มล. เรียบร้อยค่ะ 🐾 วันนี้ได้ 6/8 อุ้งเท้าแล้วนะ!",
                                    color = t.ink,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                Modifier.clip(CircleShape)
                                    .background(sem.softPinkContainer)
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                BetaTypingDots(color = t.accent, dotSize = 7.dp)
                            }
                            Text(
                                "เบต้ากำลังคิดคำตอบ...",
                                color = t.muted,
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(bottom = 12.dp),
                        ) {
                            items(suggestions, key = { it }) { label ->
                                BetaChip(label = label, selected = label == "สรุปวันนี้", onClick = {})
                            }
                        }
                    }
                }
            }
        }
        saveCapture("chat")
    }

    @Test
    fun renderWorkoutMoves() {
        val checks =
            buildJsonObject {
                put("ex-retraction-s1", true)
                put("ex-retraction-s2", true)
                put("ex-bridge-march-s1", true)
            }
        rule.setContent {
            TelemetryPreviewTheme(dark = false) {
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    item { SectionHeader("ฝึกแรงต้าน • 3 เซตต่อท่า") }
                    item {
                        MoveCard(
                            sectorCode = "04",
                            move = strength[3],
                            setIds = listOf("ex-retraction-s1", "ex-retraction-s2", "ex-retraction-s3"),
                            checks = checks,
                            highlightedBadge = "NEW",
                            onToggle = {},
                        )
                    }
                    item {
                        MoveCard(
                            sectorCode = "05",
                            move = strength[4],
                            setIds = listOf("ex-bridge-march-s1", "ex-bridge-march-s2", "ex-bridge-march-s3"),
                            checks = checks,
                            highlightedBadge = "NEW",
                            onToggle = {},
                        )
                    }
                }
            }
        }
        rule.onNodeWithText(strength[3].title).performClick()
        saveCapture("workout_moves")
    }

    private fun rememberFinanceSampleRows(): List<Obj> =
        listOf(
            buildJsonObject {
                put("type", "expense")
                put("category", "อาหาร")
                put("amount", 245000L)
            },
            buildJsonObject {
                put("type", "expense")
                put("category", "เดินทาง")
                put("amount", 110000L)
            },
            buildJsonObject {
                put("type", "expense")
                put("category", "ดูแลตัวเอง")
                put("amount", 130000L)
            },
            buildJsonObject {
                put("type", "expense")
                put("category", "ของใช้")
                put("amount", 80000L)
            },
        )
}
