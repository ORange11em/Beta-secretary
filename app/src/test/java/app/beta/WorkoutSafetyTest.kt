package app.beta

import java.io.File
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class WorkoutSafetyTest {
    private fun loadProgram(): TrainingProgram {
        val candidates =
            listOf(
                File("src/main/assets/$TRAINING_PROGRAM_ASSET"),
                File("app/src/main/assets/$TRAINING_PROGRAM_ASSET"),
            )
        val file = candidates.firstOrNull { it.exists() }
            ?: error("Could not locate $TRAINING_PROGRAM_ASSET")
        return parseTrainingProgram(file.readText(Charsets.UTF_8))
    }

    @Test
    fun symptomTriageRulesAndHistoryLogging() {
        val doms = evaluateSymptoms(setOf("doms"))
        assertEquals(SymptomSeverity.DOMS, doms.severity)
        assertFalse(doms.shouldStopToday)
        assertFalse(doms.showWorriedMascot)
        assertTrue(doms.message.contains("เป็นเรื่องปกติ"))
        assertFalse(doms.message.contains("กล้ามกำลังโต"))

        for (id in listOf("sharp_joint", "swelling", "numbness", "radiating_leg", "rib_pain", "migraine")) {
            val stop = evaluateSymptoms(setOf(id))
            assertEquals(SymptomSeverity.STOP_TODAY, stop.severity)
            assertTrue(stop.shouldStopToday)
            assertTrue(stop.showWorriedMascot)
        }

        for (id in listOf("chest_tightness", "dizziness", "short_breath")) {
            val urgent = evaluateSymptoms(setOf(id))
            assertEquals(SymptomSeverity.URGENT, urgent.severity)
            assertTrue(urgent.shouldStopToday)
            assertTrue(urgent.showWorriedMascot)
            assertTrue(urgent.message.contains("รีบไปพบแพทย์"))
        }

        // Urgent overrides DOMS if both selected
        assertEquals(SymptomSeverity.URGENT, evaluateSymptoms(setOf("doms", "dizziness")).severity)

        // Logging passes Backup.kt validate() and persists tags
        val updatedDay = appendSymptomHistory(empty, "2026-12-30", setOf("rib_pain", "knee_wound"), evaluateSymptoms(setOf("rib_pain", "knee_wound")))
        val book = blankBook.editDay("2026-12-30", updatedDay)
        validate(book)
        val tags = activeSymptomTags(book.day("2026-12-30").obj("symptoms"))
        assertTrue("rib" in tags)
        assertTrue("knee" in tags)
    }

    @Test
    fun exerciseCautionsBindCorrectlyToInjuryTagsAndVariant() {
        val program = loadProgram()

        // knee -> #7 & #12
        val buttKicks = program.exercise("low_impact_butt_kicks")!!
        val kneeToChest = program.exercise("supine_knee_to_chest")!!
        assertTrue(matchingCautions(buttKicks, TrainingLevel.NORMAL, setOf("knee")).any { it.label.contains("งอเข่าลึก") })
        assertTrue(matchingCautions(kneeToChest, TrainingLevel.NORMAL, setOf("knee")).any { it.label.contains("งอเข่าลึก") })
        assertTrue(matchingCautions(buttKicks, TrainingLevel.NORMAL, setOf("rib")).isEmpty())

        // rib -> #2 always, #8 ONLY on progression
        val clamshell = program.exercise("banded_wall_clamshell")!!
        val matMarch = program.exercise("fast_mat_march")!!
        assertTrue(matchingCautions(clamshell, TrainingLevel.NORMAL, setOf("rib")).any { it.label.contains("นอนตะแคง") })
        assertTrue(matchingCautions(matMarch, TrainingLevel.NORMAL, setOf("rib")).isEmpty())
        assertTrue(matchingCautions(matMarch, TrainingLevel.REGRESSION, setOf("rib")).isEmpty())
        assertTrue(matchingCautions(matMarch, TrainingLevel.PROGRESSION, setOf("rib")).any { it.label.contains("บิดลำตัว") })

        // migraine -> #1, #3, #7
        for (id in listOf("banded_glute_bridge", "stomach_vacuum_dead_bug", "low_impact_butt_kicks")) {
            val ex = program.exercise(id)!!
            assertTrue(
                "$id should warn migraine breath holding",
                matchingCautions(ex, TrainingLevel.NORMAL, setOf("migraine")).any { it.label.contains("กลั้นหายใจ") },
            )
        }
    }

    @Test
    fun deloadCycleAndVolumeOverridesWork() {
        val program = loadProgram()
        val start = LocalDate.parse("2026-01-01")

        val wk3 = computeDeloadStatus(start.plusWeeks(3), start.toString(), null)
        assertFalse(wk3.isActive || wk3.suggestDeload || wk3.urgentDeload)

        val wk4 = computeDeloadStatus(start.plusWeeks(4), start.toString(), null)
        assertTrue(wk4.suggestDeload)
        assertFalse(wk4.urgentDeload)

        val wk6 = computeDeloadStatus(start.plusWeeks(6), start.toString(), null)
        assertTrue(wk6.urgentDeload)
        assertFalse(wk6.suggestDeload)

        // Active deload lasts 7 days (days 0..6)
        val deloadStart = start.plusWeeks(4)
        val day1 = computeDeloadStatus(deloadStart, start.toString(), deloadStart.toString())
        assertTrue(day1.isActive)
        assertEquals(1, day1.dayOfDeload)
        val day7 = computeDeloadStatus(deloadStart.plusDays(6), start.toString(), deloadStart.toString())
        assertTrue(day7.isActive)
        assertEquals(7, day7.dayOfDeload)

        // Day 8 returns to normal and resets counter
        val after = computeDeloadStatus(deloadStart.plusDays(7), start.toString(), deloadStart.toString())
        assertFalse(after.isActive)
        assertEquals(0, after.weeksSinceReset)

        // Volume overrides during deload: strength = 2 sets, cardio = 3 rounds, stretches unchanged
        val bridge = program.exercise("banded_glute_bridge")!!
        val vStrength = program.resolveVolume(bridge, TrainingLevel.PROGRESSION, noEquipment = false, deloadActive = true)
        assertEquals(2, vStrength.setsMin)
        assertEquals(2, vStrength.setsMax)

        val cardioSteps =
            buildSessionSteps(
                program,
                program.scheduleFor(LocalDate.parse("2026-03-03")), // cardio
                TrainingLevel.PROGRESSION,
                noEquipment = false,
                deloadActive = true,
            )
        assertEquals(3, cardioSteps.filter { it.isCardioCircuit }.maxOf { it.totalRounds })

        val stretch = program.exercise("doorway_chest_stretch")!!
        val vStretch = program.resolveVolume(stretch, TrainingLevel.NORMAL, noEquipment = false, deloadActive = true)
        assertEquals(stretch.volume.setsMin, vStretch.setsMin)
    }

    @Test
    fun soleusMealRemindersPassBackupValidation() {
        var book = upsertSoleusAlarm(blankBook, SOLEUS_LUNCH_ALARM_ID, "12:30", true)
        book = upsertSoleusAlarm(book, SOLEUS_DINNER_ALARM_ID, "18:30", true)
        validate(book)
        assertEquals("12:30" to true, findSoleusAlarm(book, SOLEUS_LUNCH_ALARM_ID, "12:30"))
        assertEquals("18:30" to true, findSoleusAlarm(book, SOLEUS_DINNER_ALARM_ID, "18:30"))

        book = upsertSoleusAlarm(book, SOLEUS_LUNCH_ALARM_ID, "13:00", false)
        assertEquals("13:00" to false, findSoleusAlarm(book, SOLEUS_LUNCH_ALARM_ID, "12:30"))
    }
}
