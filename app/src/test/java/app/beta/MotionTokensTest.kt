package app.beta

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.ui.text.font.FontFamily
import app.beta.ui.motion.BetaMotionDuration
import app.beta.ui.motion.BetaMotionEasing
import app.beta.ui.motion.BetaMotionSpec
import app.beta.ui.motion.BetaMotionSpring
import app.beta.ui.theme.BetaTouchTarget
import app.beta.ui.theme.betaThaiTypography
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MotionTokensTest {
    @Test
    fun motionDurationsFollowSpecAndFrequentInteractionCap() {
        assertEquals(150, BetaMotionDuration.short)
        assertEquals(250, BetaMotionDuration.medium)
        assertEquals(400, BetaMotionDuration.long)
        assertEquals(500, BetaMotionDuration.extra)
        assertTrue("Frequent interactions must stay <= 300ms", BetaMotionDuration.medium <= 300)
        assertEquals(40, BetaMotionDuration.staggerStep)
        assertEquals(8, BetaMotionDuration.staggerCap)
    }

    @Test
    fun springTokensStayWithinTactileRange() {
        assertTrue(BetaMotionSpring.tactileDamping in 0.75f..0.85f)
        assertTrue(BetaMotionSpring.smoothDamping in 0.75f..0.85f)
        assertTrue(BetaMotionSpring.crispDamping in 0.75f..0.85f)
        assertEquals(Spring.StiffnessMedium, BetaMotionSpring.stiffness)
    }

    @Test
    fun reduceMotionCollapsesSpecsToShortFadeTween() {
        val reducedSpring = BetaMotionSpec.tactileSpring<Float>(reduceMotion = true)
        assertTrue(reducedSpring is TweenSpec)
        assertEquals(BetaMotionDuration.reducedFade, (reducedSpring as TweenSpec).durationMillis)

        val normalSpring = BetaMotionSpec.tactileSpring<Float>(reduceMotion = false)
        assertTrue(normalSpring is SpringSpec)

        val reducedEnter = BetaMotionSpec.enterTween<Float>(reduceMotion = true, durationMillis = BetaMotionDuration.long)
        assertTrue(reducedEnter is TweenSpec)
        assertEquals(BetaMotionDuration.reducedFade, (reducedEnter as TweenSpec).durationMillis)
    }

    @Test
    fun emphasizedEasingCurvesAreMonotonicAndBounded() {
        assertEquals(0f, BetaMotionEasing.EmphasizedEnter.transform(0f), 0.001f)
        assertEquals(1f, BetaMotionEasing.EmphasizedEnter.transform(1f), 0.001f)
        // Decelerate curve moves faster than linear in the first half
        assertTrue(BetaMotionEasing.EmphasizedEnter.transform(0.5f) > 0.5f)

        assertEquals(0f, BetaMotionEasing.EmphasizedExit.transform(0f), 0.001f)
        assertEquals(1f, BetaMotionEasing.EmphasizedExit.transform(1f), 0.001f)
        // Accelerate curve moves slower than linear in the first half
        assertTrue(BetaMotionEasing.EmphasizedExit.transform(0.5f) < 0.5f)
    }

    @Test
    fun thaiTypographyLineHeightIsAtLeastOnePointFiveX() {
        val type = betaThaiTypography(FontFamily.Default)
        val styles =
            listOf(
                type.displayLarge,
                type.displayMedium,
                type.displaySmall,
                type.headlineLarge,
                type.headlineMedium,
                type.headlineSmall,
                type.titleLarge,
                type.titleMedium,
                type.titleSmall,
                type.bodyLarge,
                type.bodyMedium,
                type.bodySmall,
                type.labelLarge,
                type.labelMedium,
                type.labelSmall,
            )
        styles.forEach { s ->
            val ratio = s.lineHeight.value / s.fontSize.value
            assertTrue(
                "Expected lineHeight >= 1.5x fontSize, got ${s.lineHeight}/${s.fontSize} ($ratio)",
                ratio >= 1.5f,
            )
        }
    }

    @Test
    fun touchTargetsMeetMinimum48dp() {
        assertTrue(BetaTouchTarget.min.value >= 48f)
        assertTrue(BetaTouchTarget.buttonHeight.value >= 48f)
        assertTrue(BetaTouchTarget.iconButton.value >= 48f)
        assertTrue(BetaTouchTarget.chipHeight.value >= 48f)
    }
}
