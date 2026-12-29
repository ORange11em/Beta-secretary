package app.beta

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import app.beta.ui.components.BetaCard
import app.beta.ui.components.BetaChip
import app.beta.ui.components.BetaEmptyState
import app.beta.ui.components.BetaOutlinedButton
import app.beta.ui.components.BetaPrimaryButton
import app.beta.ui.components.BetaSkeletonCard
import app.beta.ui.motion.BetaAnimatedCheckmark
import app.beta.ui.motion.BetaBreathingAura
import app.beta.ui.motion.BetaCountdownRing
import app.beta.ui.motion.BetaStrikethroughText
import app.beta.ui.motion.BetaThemeRevealHost
import app.beta.ui.motion.BetaTypingDots
import app.beta.ui.motion.rememberBetaThemeRevealState
import app.beta.ui.theme.BetaTheme
import app.beta.ui.theme.LocalReduceMotion
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class Phase4QaRenderTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    @Config(sdk = [34], qualifiers = "w360dp-h640dp-xhdpi")
    fun lightModeSmallScreen200PercentFontAndReduceMotion() {
        rule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 2.0f),
                LocalReduceMotion provides true,
            ) {
                BetaTheme(darkTheme = false, dynamicColor = false) {
                    val revealState = rememberBetaThemeRevealState()
                    BetaThemeRevealHost(state = revealState) {
                        Surface(Modifier.fillMaxSize(), color = telemetry.bg, contentColor = telemetry.ink) {
                            Column(
                                Modifier.fillMaxSize().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    GlassIconButton({}, "กลับ") {
                                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, null, Modifier.size(20.dp))
                                    }
                                    TopBarAvatar("today", 0) {}
                                    GlassIconButton({}, "โปรไฟล์") {
                                        Icon(Icons.Outlined.Settings, null, Modifier.size(20.dp))
                                    }
                                }
                                BetaCard {
                                    LiveBadge("LIVE • 200%", active = true)
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TelemetryStat("น้ำดื่ม", "1,500", "มล.", Modifier.weight(1f))
                                        TelemetryStat("โปรตีน", "84", "ก.", Modifier.weight(1f))
                                    }
                                    CircularTelemetryTimer(
                                        fraction = 0.6f,
                                        timeText = "00:32",
                                        subtitle = "พักระหว่างเซต",
                                    )
                                }
                                TelemetryBottomBar(
                                    roots = roots,
                                    active = "today",
                                    labels = listOf("วันนี้", "แผน", "ดูแล", "เงิน"),
                                    onSelect = {},
                                )
                            }
                        }
                    }
                }
            }
        }
        rule.waitForIdle()
        rule.onNodeWithContentDescription("กลับ").assertIsDisplayed()
        rule.onNodeWithContentDescription("โปรไฟล์").assertIsDisplayed()
        rule.onNodeWithText("00:32").assertIsDisplayed()
        rule.onNode(
            SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab) and
                SemanticsMatcher.expectValue(SemanticsProperties.Selected, true)
        ).assertIsDisplayed()
    }

    @Test
    @Config(sdk = [34], qualifiers = "w840dp-h1024dp-xhdpi")
    fun darkModeTabletMotionPrimitivesAndTalkBack() {
        rule.setContent {
            CompositionLocalProvider(LocalReduceMotion provides true) {
                BetaTheme(darkTheme = true, dynamicColor = false) {
                    Surface(Modifier.fillMaxSize(), color = telemetry.bg, contentColor = telemetry.ink) {
                        Column(
                            Modifier.fillMaxSize().padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            TelemetryStatusBanner(
                                status = "บันทึกแล้ว",
                                canUndo = true,
                                page = "today",
                                slot = 0,
                                revision = 1L,
                                onUndo = {},
                                onDismiss = {},
                                closeIcon = Icons.Outlined.Close,
                            )
                            BetaCard {
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    BetaBreathingAura(thinking = true, modifier = Modifier.size(48.dp)) {
                                        BetaCountdownRing(fraction = 0.7f, size = 36.dp) {
                                            BetaAnimatedCheckmark(checked = true)
                                        }
                                    }
                                    BetaStrikethroughText("เช็กอินครบทุกข้อ", struck = true)
                                    BetaTypingDots()
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    BetaChip("ทางลัด", selected = true, onClick = {})
                                    BetaPrimaryButton("บันทึก", onClick = {})
                                    BetaOutlinedButton("ยกเลิก", onClick = {})
                                }
                            }
                            BetaSkeletonCard(lines = 2)
                            BetaEmptyState(
                                title = "ยังไม่มีรายการ",
                                subtitle = "เริ่มเพิ่มรายการแรกได้เลย",
                                actionLabel = "เพิ่มรายการ",
                                onAction = {},
                            )
                        }
                    }
                }
            }
        }
        rule.waitForIdle()
        rule.onNodeWithContentDescription("ปิด").assertIsDisplayed()
        rule.onNodeWithText("ย้อนกลับ").assertIsDisplayed()
        rule.onNodeWithText("เช็กอินครบทุกข้อ").assertIsDisplayed()
        rule.onNodeWithText("ยังไม่มีรายการ").assertIsDisplayed()
    }
}
