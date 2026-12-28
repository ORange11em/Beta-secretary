package app.beta

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
@Config(sdk = [34], qualifiers = "w390dp-h844dp-xhdpi")
class RenderScreensTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Composable
    private fun TelemetryPreviewTheme(dark: Boolean = true, content: @Composable () -> Unit) {
        val ctx = LocalContext.current
        remember {
            preloadArt(ctx.resources, looks.getValue("beta_today_0").first)
            preloadArt(ctx.resources, looks.getValue("beta_workout_2").first)
            preloadArt(ctx.resources, looks.getValue("beta_food_1").first)
            preloadArt(ctx.resources, chibiIds.getValue("beta_workout_2"))
            true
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
                outline = palette.border,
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
                Surface(Modifier.fillMaxSize(), color = palette.bg, contentColor = palette.ink) {
                    content()
                }
            }
        }
    }

    private fun saveCapture(name: String) {
        rule.mainClock.advanceTimeBy(300)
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

    @Test
    fun renderWelcome() {
        rule.setContent {
            TelemetryPreviewTheme {
                val t = telemetry
                val shape = RoundedCornerShape(24.dp)
                Column(
                    Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Spacer(Modifier.height(12.dp))
                    Box(
                        Modifier.fillMaxWidth()
                            .height(350.dp)
                            .clip(shape)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xFF1D2230), Color(0xFF12151C), Color(0xFF0E1015))
                                )
                            )
                            .border(1.dp, t.border, shape)
                    ) {
                        androidx.compose.foundation.Canvas(Modifier.matchParentSize()) {
                            drawRect(
                                brush =
                                    Brush.radialGradient(
                                        listOf(t.accent.copy(alpha = 0.28f), Color.Transparent),
                                        center = androidx.compose.ui.geometry.Offset(size.width * 0.5f, size.height * 0.42f),
                                        radius = size.width * 0.65f,
                                    )
                            )
                        }
                        Box(Modifier.align(Alignment.TopCenter).padding(top = 18.dp)) {
                            LiveBadge("BETA • สมุดนัดส่วนตัว")
                        }
                        Box(
                            Modifier.align(Alignment.BottomCenter).padding(bottom = 52.dp),
                            contentAlignment = Alignment.BottomCenter,
                        ) {
                            Avatar("today", 0, 224) {}
                        }
                        Box(
                            Modifier.fillMaxWidth()
                                .height(140.dp)
                                .align(Alignment.BottomCenter)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, Color(0xFF0E1015).copy(alpha = 0.96f))
                                    )
                                )
                        )
                        Column(
                            Modifier.align(Alignment.BottomCenter).padding(horizontal = 20.dp, vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text("สวัสดีค่ะ เบต้าเอง", color = t.ink, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                            Text("มาจัดวันของเราให้ง่ายขึ้นกันนะคะ", color = t.muted, fontSize = 14.sp)
                        }
                    }
                    Action("เริ่มด้วยสมุดเปล่า") {}
                    OutlinedButton(
                        {},
                        wideButton,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, t.border),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = t.ink),
                    ) {
                        Text("นำเข้าจาก Orange Fit", fontWeight = FontWeight.SemiBold)
                    }
                    Text(
                        "เก็บข้อมูลในเครื่อง • ไม่มีบัญชีออนไลน์",
                        Modifier.fillMaxWidth(),
                        color = t.muted,
                        textAlign = TextAlign.Center,
                        fontSize = 12.sp,
                    )
                }
            }
        }
        saveCapture("welcome")
    }

    @Test
    fun renderToday() {
        rule.setContent {
            TelemetryPreviewTheme {
                val t = telemetry
                Column(Modifier.fillMaxSize()) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("วันนี้", color = t.ink, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                            Text("28/12/2569", color = t.muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                        GlassIconButton({}, "โปรไฟล์") {
                            Icon(Icons.Outlined.Settings, null, modifier = Modifier.size(20.dp))
                        }
                    }
                    LazyColumn(
                        Modifier.weight(1f),
                        contentPadding = PaddingValues(16.dp, 6.dp, 16.dp, 16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        item {
                            BetaHeroCard(
                                page = "today",
                                slot = 0,
                                badge = "อรุณสวัสดิ์ค่ะ",
                                title = "เตรียมตัวสำหรับนัดถัดไปกันค่ะ",
                                subtitle = "โปรแกรมวันนี้ • แรงต้าน",
                                actionLabel = "คุยกับเบต้า",
                                onAction = {},
                                onPortraitClick = {},
                            ) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    TelemetryStat("น้ำดื่ม", "1,500", "มล.", Modifier.weight(1f))
                                    Box(Modifier.width(1.dp).height(36.dp).align(Alignment.CenterVertically).background(t.border))
                                    TelemetryStat("แรงต้าน", "12/21", "", Modifier.weight(1f))
                                    Box(Modifier.width(1.dp).height(36.dp).align(Alignment.CenterVertically).background(t.border))
                                    TelemetryStat("ก้าวเดิน", "4,820", "", Modifier.weight(1f))
                                }
                            }
                        }
                        item {
                            TelemetryCard(accentBorder = t.accent) {
                                LiveBadge("นัดถัดไป • 28/12/2569", active = true)
                                TelemetryStat("TIME", "18:00", "", large = true)
                                Title("ฝึกแรงต้าน 5 ท่า • Femboy")
                                Action("เปิดในตาราง") {}
                            }
                        }
                        item {
                            TelemetryCard {
                                Text("ทางลัดของฉัน", color = t.muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("น้ำดื่ม", "ฝึก", "อาหาร").forEach { label ->
                                        Box(
                                            Modifier.clip(RoundedCornerShape(11.dp))
                                                .background(t.surfaceRaised)
                                                .border(1.dp, t.border, RoundedCornerShape(11.dp))
                                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                        ) {
                                            Text(label, color = t.ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }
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
        }
        saveCapture("today")
    }

    @Test
    fun renderWorkoutTop() {
        rule.setContent {
            TelemetryPreviewTheme {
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
                        Text("ฝึก", Modifier.weight(1f), color = t.ink, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        GlassIconButton({}, "โปรไฟล์") {
                            Icon(Icons.Outlined.Settings, null, modifier = Modifier.size(20.dp))
                        }
                    }
                    TelemetryStatusBanner(
                        status = "✓ พัก 45 วินาที",
                        canUndo = true,
                        page = "workout",
                        slot = 2,
                        revision = 1L,
                        onUndo = {},
                        onDismiss = {},
                        closeIcon = Icons.Outlined.Close,
                    )
                    LazyColumn(
                        Modifier.weight(1f),
                        contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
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
                                    Box(Modifier.width(1.dp).height(34.dp).align(Alignment.CenterVertically).background(t.border))
                                    TelemetryStat("COMPLETED", "12/21", "", Modifier.weight(1f))
                                    Box(Modifier.width(1.dp).height(34.dp).align(Alignment.CenterVertically).background(t.border))
                                    TelemetryStat("LEVEL", "ปานกลาง", "", Modifier.weight(1f))
                                }
                            }
                        }
                        item {
                            TelemetryCard(padding = PaddingValues(14.dp)) {
                                TelemetrySegmented(listOf("ทั่วไป", "Femboy", "พัก"), "Femboy") {}
                                TelemetrySegmented(listOf("เบา", "ปานกลาง", "หนัก"), "ปานกลาง") {}
                                Row(
                                    Modifier.fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(t.surfaceRaised)
                                        .border(1.dp, t.borderSubtle, RoundedCornerShape(10.dp))
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column {
                                        Text("เช็กก่อนฝึก • น้ำ • เสียงนำ", color = t.ink, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        Text("อาการปกติ • ดื่มน้ำแล้ว • เสียงนำเปิด", color = t.muted, fontSize = 12.sp)
                                    }
                                    Text("▼", color = t.muted, fontSize = 12.sp)
                                }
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
        saveCapture("workout_top")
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
            TelemetryPreviewTheme {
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
        // Expand exercise 4 to verify rich telemetry details card
        rule.onNodeWithText(strength[3].title).performClick()
        saveCapture("workout_moves")
    }

    @Test
    fun renderWorkoutCardioAndLive() {
        val cardioObj =
            buildJsonObject {
                put("cardioRounds", 2)
                put("circuitStartedAt", 0L)
                put("circuitElapsed", 95000L)
                put("circuitTarget", 5)
            }
        rule.setContent {
            TelemetryPreviewTheme {
                Column(
                    Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Circuit(cardioObj, 5, { _, _ -> }, {})
                    SectionHeader("ท่าปรับบุคลิกและแกนกลาง")
                    MoveCard(
                        sectorCode = "P1",
                        move = postureMoves[0],
                        setIds = listOf(postureMoves[0].id),
                        checks = buildJsonObject { put(postureMoves[0].id, true) },
                        highlightedBadge = "NEW",
                        onToggle = {},
                    )
                }
            }
        }
        saveCapture("workout_cardio")
    }

    @Test
    fun renderLiveSession() {
        val checks =
            buildJsonObject {
                put("wu-shoulders", true)
                put("wu-catcow", true)
                put("wu-bridge", true)
                put("ex-bridge-s1", true)
                put("ex-bridge-s2", true)
                put("ex-bridge-s3", true)
                put("ex-clamshell-s1", true)
                put("ex-clamshell-s2", true)
                put("ex-clamshell-s3", true)
                put("ex-deadbug-s1", true)
                put("ex-deadbug-s2", true)
                put("ex-deadbug-s3", true)
                put("ex-retraction-s1", true)
            }
        val ids = setIds("strength", 3)
        val moves = warmups + strength + stretches
        rule.setContent {
            TelemetryPreviewTheme {
                val t = telemetry
                Column(
                    Modifier.fillMaxSize().padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LiveBadge("LIVE • แรงต้าน", active = true)
                        GlassIconButton({}, "ปิดโหมดฝึกสด") {
                            Icon(Icons.Outlined.Close, null, modifier = Modifier.size(20.dp))
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("SESSION PROGRESS", color = t.muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("13 / ${ids.size}", color = t.lime, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        LinearProgressIndicator(
                            progress = { 13f / ids.size },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
                            color = t.lime,
                            trackColor = t.surfaceRaised,
                        )
                    }
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularTelemetryTimer(
                            fraction = 32f / 45f,
                            timeText = "00:32",
                            subtitle = "พักระหว่างเซต",
                            accent = t.accent,
                        )
                    }
                    TelemetryCard {
                        Text("CURRENT EXERCISE", color = t.accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Title(moves[6].title)
                        Text(moves[6].cue, color = t.muted, fontSize = 13.sp, lineHeight = 20.sp)
                        Text("จังหวะ • ${moves[6].tempo}", color = t.lime, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            {},
                            modifier = Modifier.weight(1f).height(50.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, t.border),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = t.ink),
                        ) { Text("+15 วินาที", fontWeight = FontWeight.Bold) }
                        Button(
                            {},
                            modifier = Modifier.weight(1f).height(50.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = t.accent),
                        ) { Text("ข้ามพัก", fontWeight = FontWeight.Bold) }
                    }
                    Row(
                        Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(t.surface)
                            .border(1.dp, t.borderSubtle, RoundedCornerShape(12.dp))
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("ถัดไป", color = t.muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(moves[7].title, color = t.ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        saveCapture("workout_live")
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
            TelemetryPreviewTheme {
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
                        Text("อาหาร", Modifier.weight(1f), color = t.ink, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        GlassIconButton({}, "โปรไฟล์") {
                            Icon(Icons.Outlined.Settings, null, modifier = Modifier.size(20.dp))
                        }
                    }
                    LazyColumn(
                        Modifier.weight(1f),
                        contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        item {
                            BetaHeroCard(
                                page = "food",
                                slot = 1,
                                badge = "NUTRITION • TELEMETRY",
                                title = "บันทึกมื้ออาหารวันนี้",
                                subtitle = "ประมาณจากรายการที่บันทึกวันนี้",
                                actionLabel = "คุยกับเบต้า",
                                onAction = {},
                                onPortraitClick = {},
                            ) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    TelemetryStat("ENERGY", "1,240", "kcal", Modifier.weight(1f))
                                    Box(Modifier.width(1.dp).height(34.dp).align(Alignment.CenterVertically).background(t.border))
                                    TelemetryStat("PROTEIN", "84", "ก.", Modifier.weight(1f), valueColor = t.lime)
                                    Box(Modifier.width(1.dp).height(34.dp).align(Alignment.CenterVertically).background(t.border))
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
                        item {
                            TelemetryCard(accentBorder = t.lime.copy(alpha = 0.65f)) {
                                SectionHeader("ฟอร์มมื้อที่สแกน • ตรวจแก้ก่อนบันทึก")
                                Entry("ชื่อมื้อหรือรายการอาหาร", sampleScan.name) {}
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Box(Modifier.weight(1f)) { Entry("พลังงาน (kcal)", "110") {} }
                                    Box(Modifier.weight(1f)) { Entry("โปรตีน (กรัม)", "22") {} }
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Box(Modifier.weight(1f)) { Entry("โซเดียม (มก.)", "360") {} }
                                    Box(Modifier.weight(1f)) { Entry("จำนวนหน่วย", "1") {} }
                                }
                                Action("บันทึกมื้อที่สแกน") {}
                            }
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
}
