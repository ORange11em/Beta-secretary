package app.beta

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontFamily
import app.beta.ui.motion.BetaMotionDuration
import app.beta.ui.motion.BetaMotionEasing
import app.beta.ui.motion.BetaMotionSpec
import app.beta.ui.motion.BetaMotionSpring
import app.beta.ui.theme.BetaDarkFallbackPalette
import app.beta.ui.theme.BetaLightFallbackPalette
import app.beta.ui.theme.BetaRadius
import app.beta.ui.theme.BetaSpacing
import app.beta.ui.theme.BetaTouchTarget
import app.beta.ui.theme.betaThaiTypography
import androidx.compose.ui.unit.dp
import app.beta.ui.components.BetaMood
import app.beta.ui.components.betaTimeOfDayGreeting
import app.beta.ui.components.resolveTodayBetaMood
import app.beta.ui.components.splitThaiGraphemes
import app.beta.ui.theme.BetaElevationTokens
import app.beta.ui.theme.BetaSpacingTokens
import app.beta.ui.theme.BetaTypography
import app.beta.ui.theme.BetaUiThemePrefs
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MotionTokensTest {
    private fun contrastRatio(fg: Color, bg: Color): Float {
        val l1 = fg.luminance()
        val l2 = bg.luminance()
        val lighter = maxOf(l1, l2)
        val darker = minOf(l1, l2)
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    @Test
    fun motionDurationsFollowSpecAndFrequentInteractionCap() {
        assertEquals(150, BetaMotionDuration.short)
        assertEquals(250, BetaMotionDuration.medium)
        assertEquals(400, BetaMotionDuration.long)
        assertEquals(500, BetaMotionDuration.extra)
        assertTrue("Frequent interactions must stay <= 300ms", BetaMotionDuration.medium <= 300)
        assertEquals(50, BetaMotionDuration.staggerStep)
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

        val reducedOffset = BetaMotionSpec.offsetSpring(reduceMotion = true)
        assertTrue(reducedOffset is TweenSpec)
        assertEquals(BetaMotionDuration.reducedFade, (reducedOffset as TweenSpec).durationMillis)

        val reducedEnter = BetaMotionSpec.enterTween<Float>(reduceMotion = true, durationMillis = BetaMotionDuration.long)
        assertTrue(reducedEnter is TweenSpec)
        assertEquals(BetaMotionDuration.reducedFade, (reducedEnter as TweenSpec).durationMillis)
    }

    @Test
    fun emphasizedEasingCurvesAreMonotonicAndBounded() {
        assertEquals(0f, BetaMotionEasing.EmphasizedEnter.transform(0f), 0.001f)
        assertEquals(1f, BetaMotionEasing.EmphasizedEnter.transform(1f), 0.001f)
        assertTrue(BetaMotionEasing.EmphasizedEnter.transform(0.5f) > 0.5f)

        assertEquals(0f, BetaMotionEasing.EmphasizedExit.transform(0f), 0.001f)
        assertEquals(1f, BetaMotionEasing.EmphasizedExit.transform(1f), 0.001f)
        assertTrue(BetaMotionEasing.EmphasizedExit.transform(0.5f) < 0.5f)
    }

    @Test
    fun thaiTypographyLineHeightIsAtLeastOnePointFiveX() {
        for (type in listOf(betaThaiTypography(FontFamily.Default), BetaTypography)) {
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
    }

    @Test
    fun touchTargetsMeetMinimum48dp() {
        assertTrue(BetaTouchTarget.min.value >= 48f)
        assertTrue(BetaTouchTarget.buttonHeight.value >= 48f)
        assertTrue(BetaTouchTarget.iconButton.value >= 48f)
        assertTrue(BetaTouchTarget.chipHeight.value >= 48f)
    }

    @Test
    fun spacingAndRadiusTokensFollowDesignGrid() {
        val spacing = BetaSpacingTokens()
        listOf(
            BetaSpacing.xxs,
            BetaSpacing.xs,
            BetaSpacing.sm,
            BetaSpacing.md,
            BetaSpacing.lg,
            BetaSpacing.xl,
            spacing.xxs,
            spacing.xs,
            spacing.sm,
            spacing.md,
            spacing.lg,
            spacing.xl,
        ).forEach { dp ->
            assertEquals("Spacing $dp should be a 4dp grid multiple", 0f, dp.value % 4f, 0.001f)
        }
        assertEquals(28.dp, BetaRadius.card)
        assertEquals(999.dp, BetaRadius.button)
        assertTrue(BetaRadius.sm.value in 12f..28f)
        assertTrue(BetaRadius.md.value in 12f..28f)
        assertTrue(BetaRadius.lg.value in 12f..28f)
        assertTrue(BetaRadius.xl.value in 12f..28f)

        val elevation = BetaElevationTokens()
        assertTrue(elevation.level1.dp < elevation.level2.dp)
        assertTrue(elevation.level2.dp < elevation.level3.dp)
        assertFalse("Dynamic color must stay disabled", BetaUiThemePrefs.isDynamicColorSupported())
    }

    @Test
    fun darkAndLightFallbackPalettesPassWcagAA() {
        for ((p, sem) in listOf(
            BetaDarkFallbackPalette to app.beta.ui.theme.BetaDarkSemantic,
            BetaLightFallbackPalette to app.beta.ui.theme.BetaLightSemantic,
        )) {
            assertTrue("ink on bg >= 4.5", contrastRatio(p.ink, p.bg) >= 4.5f)
            assertTrue("ink on surface >= 4.5", contrastRatio(p.ink, p.surface) >= 4.5f)
            assertTrue("ink on softPink >= 4.5", contrastRatio(p.ink, sem.softPinkContainer) >= 4.5f)
            assertTrue("ink on babyBlue >= 4.5", contrastRatio(p.ink, sem.babyBlueContainer) >= 4.5f)
            assertTrue("ink on lavender >= 4.5", contrastRatio(p.ink, sem.lavenderContainer) >= 4.5f)
            assertTrue("muted on surface >= 4.5", contrastRatio(p.muted, p.surface) >= 4.5f)
            assertTrue("muted on surfaceRaised >= 4.5", contrastRatio(p.muted, p.surfaceRaised) >= 4.5f)
            assertTrue("muted on babyBlue >= 4.5", contrastRatio(p.muted, sem.babyBlueContainer) >= 4.5f)
            assertTrue("muted on lavender >= 4.5", contrastRatio(p.muted, sem.lavenderContainer) >= 4.5f)
            assertTrue("onAccent on accent >= 4.5", contrastRatio(p.onAccent, p.accent) >= 4.5f)
            assertTrue("accentText on softPink >= 4.5", contrastRatio(sem.accentText, sem.softPinkContainer) >= 4.5f)
            assertTrue("onLime on lime >= 4.5", contrastRatio(p.onLime, p.lime) >= 4.5f)
            assertTrue("lime on surface >= 4.5", contrastRatio(p.lime, p.surface) >= 4.5f)
            assertTrue("amber on surface >= 4.5", contrastRatio(p.amber, p.surface) >= 4.5f)
        }
    }

    @Test
    fun splitThaiGraphemesKeepsVowelsToneMarksAndEmojisIntact() {
        val sample = "น้ำดื่มวันนี้ 🌤️"
        val clusters = splitThaiGraphemes(sample)
        assertEquals("Joined clusters must match original text", sample, clusters.joinToString(""))
        assertTrue("Combining marks on น้ำ must stay grouped", clusters.first() == "น้ำ")
        assertTrue("Emoji must stay intact as one cluster", clusters.last().contains("🌤"))
        assertTrue(splitThaiGraphemes("").isEmpty())
    }

    @Test
    fun timeOfDayGreetingMatchesMorningAfternoonEveningAndNight() {
        val morning = betaTimeOfDayGreeting(LocalDateTime.of(2026, 12, 29, 8, 0))
        val afternoon = betaTimeOfDayGreeting(LocalDateTime.of(2026, 12, 29, 14, 30))
        val evening = betaTimeOfDayGreeting(LocalDateTime.of(2026, 12, 29, 18, 30))
        val night = betaTimeOfDayGreeting(LocalDateTime.of(2026, 12, 29, 23, 15))
        assertTrue(morning.contains("เช้า"))
        assertTrue(afternoon.contains("บ่าย"))
        assertTrue(evening.contains("เย็น"))
        assertTrue(night.contains("ดึก"))
    }

    @Test
    fun resolveTodayBetaMoodFollowsPriorityRules() {
        assertEquals(
            BetaMood.Happy,
            resolveTodayBetaMood(LocalDateTime.of(2026, 12, 29, 23, 0), waterMl = 0L, savedRecently = true),
        )
        assertEquals(
            BetaMood.Wink,
            resolveTodayBetaMood(LocalDateTime.of(2026, 12, 29, 10, 0), waterMl = 500L, givingTips = true),
        )
        assertEquals(
            BetaMood.Pout,
            resolveTodayBetaMood(LocalDateTime.of(2026, 12, 29, 10, 0), waterMl = 0L, inactiveDays = 4L),
        )
        assertEquals(
            BetaMood.Sleepy,
            resolveTodayBetaMood(LocalDateTime.of(2026, 12, 29, 22, 30), waterMl = 500L),
        )
        assertEquals(
            BetaMood.Worried,
            resolveTodayBetaMood(LocalDateTime.of(2026, 12, 29, 14, 10), waterMl = 0L),
        )
        assertEquals(
            BetaMood.Normal,
            resolveTodayBetaMood(LocalDateTime.of(2026, 12, 29, 15, 0), waterMl = 500L),
        )
        assertEquals(
            BetaMood.Happy,
            resolveTodayBetaMood(LocalDateTime.of(2026, 12, 29, 16, 0), waterMl = 2000L),
        )
    }

    @Test
    fun computeInactiveDaysDetectsMoreThanThreeDayGap() {
        val oldBook = kotlinx.serialization.json.buildJsonObject {
            put(
                "days",
                kotlinx.serialization.json.buildJsonObject {
                    put(
                        "2026-12-24",
                        kotlinx.serialization.json.buildJsonObject {
                            put("waterMl", kotlinx.serialization.json.JsonPrimitive(500))
                        },
                    )
                },
            )
        }
        assertEquals(
            5L,
            app.beta.ui.components.computeInactiveDays(oldBook, java.time.LocalDate.of(2026, 12, 29)),
        )
        assertEquals(
            0L,
            app.beta.ui.components.computeInactiveDays(oldBook, java.time.LocalDate.of(2026, 12, 24)),
        )
    }
}

