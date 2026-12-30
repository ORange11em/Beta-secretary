package app.beta

import java.io.File
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class TrainingProgramTest {
    private fun loadRawJson(): String {
        val candidates =
            listOf(
                File("src/main/assets/$TRAINING_PROGRAM_ASSET"),
                File("app/src/main/assets/$TRAINING_PROGRAM_ASSET"),
            )
        val file = candidates.firstOrNull { it.exists() }
            ?: error("Could not locate $TRAINING_PROGRAM_ASSET from ${File(".").absolutePath}")
        return file.readText(Charsets.UTF_8)
    }

    @Test
    fun parsesAllTwelveExercisesWithUniqueIdsAndValidSchedule() {
        val raw = loadRawJson()
        val program = parseTrainingProgram(raw)

        assertEquals(1, program.version)
        assertTrue(program.spotReductionNote.title.isNotBlank())
        assertTrue(program.spotReductionNote.summary.isNotBlank())
        assertTrue(program.deload.rules.isNotEmpty())
        assertEquals(setOf("เวท", "คาร์ดิโอ", "ระหว่างวัน", "ยืดเหยียด"), program.categoryDescriptions.keys)

        assertEquals(12, program.exercises.size)
        val ids = program.exercises.map { it.id }
        assertEquals("Exercise IDs must be unique", ids.size, ids.toSet().size)
        assertEquals((1..12).toList(), program.exercises.map { it.order })

        val idSet = ids.toSet()
        assertEquals(7, program.weeklySchedule.size)
        assertEquals((0..6).toSet(), program.weeklySchedule.map { it.weekday }.toSet())

        program.weeklySchedule.forEach { day ->
            assertTrue("warmup minutesMin > 0 for ${day.dayNameTh}", day.warmup.minutesMin > 0)
            assertTrue("warmup min <= max for ${day.dayNameTh}", day.warmup.minutesMin <= day.warmup.minutesMax)
            day.mainIds.forEach { assertTrue("mainId $it missing", it in idSet) }
            day.cooldownIds.forEach { assertTrue("cooldownId $it missing", it in idSet) }
            day.dailyIds.forEach { assertTrue("dailyId $it missing", it in idSet) }
            day.cardioCircuit?.let { c ->
                assertTrue(c.workSeconds > 0 && c.restSeconds > 0)
                assertTrue(c.roundsMin > 0 && c.roundsMin <= c.roundsMax)
                c.moveIds.forEach { assertTrue("circuit moveId $it missing", it in idSet) }
            }
        }
    }

    @Test
    fun allNumbersPositiveAndMinLessOrEqualMax() {
        val program = parseTrainingProgram(loadRawJson())
        assertTrue(program.deload.everyWeeksMin > 0)
        assertTrue(program.deload.everyWeeksMin <= program.deload.everyWeeksMax)
        assertTrue(program.deload.durationDays > 0)
        assertTrue(program.deload.setReductionPercentMin > 0)
        assertTrue(program.deload.setReductionPercentMin <= program.deload.setReductionPercentMax)

        val allowedCountTypes =
            setOf("ครั้ง", "ครั้งต่อข้าง", "คู่ซ้ายขวา", "ทำเป็นวินาที", "ค้างเป็นวินาที", "ทำต่อเนื่องเป็นนาที")

        program.exercises.forEach { ex ->
            val v = ex.volume
            assertTrue("${ex.id} countType invalid: ${v.countType}", v.countType in allowedCountTypes)
            assertTrue("${ex.id} setsMin > 0", v.setsMin > 0)
            assertTrue("${ex.id} setsMin <= setsMax", v.setsMin <= v.setsMax)
            assertTrue("${ex.id} amountMin > 0", v.amountMin > 0)
            assertTrue("${ex.id} amountMin <= amountMax", v.amountMin <= v.amountMax)
            if (v.restSecMin != null || v.restSecMax != null) {
                requireNotNull(v.restSecMin)
                requireNotNull(v.restSecMax)
                assertTrue("${ex.id} rest > 0", v.restSecMin!! > 0)
                assertTrue("${ex.id} rest min <= max", v.restSecMin!! <= v.restSecMax!!)
            }
            v.tempo.forEach { phase ->
                assertTrue("${ex.id} tempo phase blank", phase.phase.isNotBlank())
                assertTrue("${ex.id} tempo min > 0", phase.secondsMin > 0)
                assertTrue("${ex.id} tempo min <= max", phase.secondsMin <= phase.secondsMax)
            }
            v.asymmetricSides?.sides?.forEach { side ->
                assertTrue("${ex.id} side setsMin > 0", side.setsMin > 0)
                assertTrue("${ex.id} side setsMin <= setsMax", side.setsMin <= side.setsMax)
            }
            listOfNotNull(ex.variations.regression, ex.variations.progression, ex.variations.noEquipment)
                .forEach { variant ->
                    if (variant.setsMin != null && variant.setsMax != null) {
                        assertTrue(variant.setsMin!! > 0 && variant.setsMin!! <= variant.setsMax!!)
                    }
                    if (variant.amountMin != null && variant.amountMax != null) {
                        assertTrue(variant.amountMin!! > 0 && variant.amountMin!! <= variant.amountMax!!)
                    }
                    if (variant.restSecMin != null && variant.restSecMax != null) {
                        assertTrue(variant.restSecMin!! > 0 && variant.restSecMin!! <= variant.restSecMax!!)
                    }
                    variant.tempo?.forEach { p ->
                        assertTrue(p.secondsMin > 0 && p.secondsMin <= p.secondsMax)
                    }
                }
            assertTrue("${ex.id} must have search keywords", ex.searchKeywords.isNotEmpty())
        }
    }

    @Test
    fun noChatParticlesInJsonAndCleanGroups() {
        val raw = loadRawJson()
        for (particle in listOf("นะคะ", "ค่ะ", "🟢")) {
            assertFalse("Unexpected token '$particle' found in training_program.json", raw.contains(particle))
        }
        assertFalse(
            "Unexpected chat particle 'น้า' found in training_program.json",
            Regex("(?<!ห)น้า").containsMatchIn(raw),
        )

        val program = parseTrainingProgram(raw)
        assertEquals(5, program.groupStrength().size)
        assertEquals(3, program.groupCardio().size)
        assertEquals(4, program.groupDailyAndStretch().size)

        // Asymmetric stretch example preserved
        val trap = program.exercise("upper_trap_neck_stretch")!!
        val asym = trap.volume.asymmetricSides!!
        assertEquals(2, asym.sides.size)
        assertEquals("ขวา", asym.sides[0].side)
        assertEquals(2, asym.sides[0].setsMin)
        assertEquals(3, asym.sides[0].setsMax)
        assertEquals("ซ้าย", asym.sides[1].side)
        assertEquals(1, asym.sides[1].setsMin)
        assertEquals(1, asym.sides[1].setsMax)
    }

    @Test
    fun durationEstimatorAndHistoryResolutionWork() {
        val program = parseTrainingProgram(loadRawJson())
        val monday = LocalDate.parse("2026-03-02") // Monday -> strength
        val strengthDay = program.scheduleFor(monday)
        val cardioDay = program.scheduleFor(monday.plusDays(1))
        val restDay = program.scheduleFor(monday.plusDays(6))

        assertEquals("strength", strengthDay.type)
        assertEquals("cardio", cardioDay.type)
        assertEquals("rest", restDay.type)

        val estNormal = program.estimateDuration(strengthDay, TrainingLevel.NORMAL, noEquipment = false)
        assertTrue(estNormal.minMinutes > 0 && estNormal.minMinutes <= estNormal.maxMinutes)
        val estCardio = program.estimateDuration(cardioDay, TrainingLevel.NORMAL, noEquipment = false)
        assertTrue(estCardio.minMinutes >= 15 && estCardio.minMinutes <= estCardio.maxMinutes)

        // Regression uses new numbers on banded_glute_bridge (3 x 12-15)
        val bridge = program.exercise("banded_glute_bridge")!!
        val easy = program.resolveVolume(bridge, TrainingLevel.REGRESSION, noEquipment = false)
        assertEquals("แบบง่าย", easy.variantLabel)
        assertEquals(3, easy.setsMin)
        assertEquals(12, easy.amountMin)
        assertEquals(15, easy.amountMax)

        // Missing equipment triggers noEquipment fallback
        val noEq = program.resolveVolume(bridge, TrainingLevel.PROGRESSION, noEquipment = true)
        assertEquals("ไม่มีอุปกรณ์", noEq.variantLabel)

        // Legacy and new history IDs resolve to Thai titles
        assertTrue(program.resolveCheckTitle("ex-bridge-s2").contains("ยกสะโพกกับยางยืด"))
        assertTrue(program.resolveCheckTitle("ex-bridge-s2").contains("เซต 2"))
        assertEquals("Supine Floor Angels", program.resolveCheckTitle("ex-angels"))
        assertTrue(program.resolveCheckTitle("banded_glute_bridge-s1").contains("ยกสะโพกกับยางยืด"))
    }
}
