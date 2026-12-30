package app.beta

import java.io.File
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class WorkoutPlayerEngineTest {
    private fun loadProgram(): TrainingProgram {
        val candidates =
            listOf(
                File("src/main/assets/$TRAINING_PROGRAM_ASSET"),
                File("app/src/main/assets/$TRAINING_PROGRAM_ASSET"),
            )
        val file = candidates.firstOrNull { it.exists() }
            ?: error("Could not find $TRAINING_PROGRAM_ASSET")
        return parseTrainingProgram(file.readText(Charsets.UTF_8))
    }

    @Test
    fun strengthSessionOrderAndMinDefaultsAndBridgeFinisher() {
        val program = loadProgram()
        val monday = LocalDate.parse("2026-03-02") // strength
        val sched = program.scheduleFor(monday)
        val steps = buildSessionSteps(program, sched, TrainingLevel.NORMAL, noEquipment = false)

        assertEquals(SessionSection.WARMUP, steps.first().section)
        assertEquals(300, steps.first().warmupDurationSec) // warmup minutesMin = 5
        assertTrue(steps.any { it.section == SessionSection.MAIN && it.id == "banded_glute_bridge" })
        assertEquals(SessionSection.COOLDOWN, steps.last().section)

        val bridge = steps.first { it.id == "banded_glute_bridge" }
        assertEquals(3, bridge.sets) // setsMin
        assertEquals(15, bridge.minReps) // amountMin
        assertEquals(20, bridge.maxReps) // amountMax
        assertEquals(60, bridge.restSec) // restSecMin
        assertEquals(listOf(1, 2, 2), bridge.tempoPhases.map { it.secondsMin })

        val engine = WorkoutPlayerEngine(steps, initialElapsedRealtimeMs = 0L)
        assertTrue(engine.snapshot() is PlayerState.Warmup)

        engine.skipWarmup()
        val cd = engine.snapshot() as PlayerState.Countdown
        assertEquals(3, cd.remainingSec)

        // Advance through 3-2-1 countdown
        val cdSignals = engine.advanceVirtual(3000L)
        assertTrue(PlayerSignal.PHASE_CHANGE in cdSignals)
        val firstWork = engine.snapshot() as PlayerState.WorkingRep
        assertEquals(1, firstWork.currentRepNumber)
        assertFalse(firstWork.canFinishSet)
        assertNull(firstWork.finisherBanner)

        // Each rep cycle = 1 + 2 + 2 = 5s. Advance 10 full reps (50s) -> rep 11 (last 5 toward minReps 15!)
        val repSignals = engine.advanceVirtual(50_000L)
        assertTrue(PlayerSignal.PHASE_CHANGE in repSignals)
        val rep11 = engine.snapshot() as PlayerState.WorkingRep
        assertEquals(11, rep11.currentRepNumber)
        assertNotNull(rep11.finisherBanner)
        assertTrue(rep11.finisherBanner!!.contains("1.5 Reps"))
        assertFalse(rep11.canFinishSet)

        // Advance 5 more reps (25s) -> completedReps = 15, canFinishSet = true
        engine.advanceVirtual(25_000L)
        val rep15 = engine.snapshot() as PlayerState.WorkingRep
        assertTrue(rep15.canFinishSet)
        assertEquals(15, rep15.completedReps)

        // Finish set -> enters 60s rest
        engine.finishCurrentSet()
        val rest = engine.snapshot() as PlayerState.Resting
        assertEquals(60, rest.totalSec)
        assertEquals(60, rest.remainingSec)

        // +15s works
        engine.addRestSeconds(15)
        assertEquals(75, (engine.snapshot() as PlayerState.Resting).remainingSec)

        // Finishing rest emits stronger REST_END signal
        val restSignals = engine.advanceVirtual(75_000L)
        assertTrue(PlayerSignal.REST_END in restSignals)
        assertTrue(engine.snapshot() is PlayerState.Countdown)
    }

    @Test
    fun pairedAndPerSideAndPulsesFinisherWork() {
        val program = loadProgram()
        val clamshellEx = program.exercise("banded_wall_clamshell")!!
        val deadbugEx = program.exercise("stomach_vacuum_dead_bug")!!

        // Per-side: clamshell (15 reps/side, tempo 1+1+2 = 4s/rep)
        val clamshellStep =
            SessionStep(
                section = SessionSection.MAIN,
                id = clamshellEx.id,
                title = clamshellEx.nameTh,
                feelTarget = clamshellEx.feelTarget,
                exercise = clamshellEx,
                sets = 1,
                minReps = 15,
                maxReps = 20,
                restSec = 45,
                tempoPhases = clamshellEx.volume.tempo,
                countType = clamshellEx.volume.countType,
                checkIds = listOf(clamshellEx.id),
            )
        val cEngine = WorkoutPlayerEngine(listOf(clamshellStep), countdownDurationSec = 0)
        assertEquals("ข้างซ้าย", (cEngine.snapshot() as PlayerState.WorkingRep).sideLabel)
        cEngine.advanceVirtual(15 * 4_000L) // finish min reps side 1
        cEngine.finishCurrentSet()
        val prompt1 = cEngine.snapshot() as PlayerState.SideSwitchPrompt
        assertTrue(prompt1.finisherText.contains("Pulses 5"))
        assertEquals("ข้างขวา", prompt1.nextSide)
        cEngine.continueFromSideSwitch()
        assertTrue(cEngine.snapshot() is PlayerState.Countdown)

        // Paired: deadbug (1 pair = 2 cycles * (2+1+2 = 5s) = 10s)
        val deadbugStep =
            SessionStep(
                section = SessionSection.MAIN,
                id = deadbugEx.id,
                title = deadbugEx.nameTh,
                feelTarget = deadbugEx.feelTarget,
                exercise = deadbugEx,
                sets = 1,
                minReps = 8,
                maxReps = 10,
                restSec = 45,
                tempoPhases = deadbugEx.volume.tempo,
                countType = deadbugEx.volume.countType,
                checkIds = listOf(deadbugEx.id),
            )
        val dEngine = WorkoutPlayerEngine(listOf(deadbugStep), countdownDurationSec = 0)
        assertEquals("ข้างซ้าย", (dEngine.snapshot() as PlayerState.WorkingRep).sideLabel)
        dEngine.advanceVirtual(5_000L) // first half complete
        val mid = dEngine.snapshot() as PlayerState.WorkingRep
        assertEquals("ข้างขวา", mid.sideLabel)
        assertEquals(0, mid.completedReps) // pair not complete yet!
        dEngine.advanceVirtual(5_000L) // second half complete
        val donePair = dEngine.snapshot() as PlayerState.WorkingRep
        assertEquals("ข้างซ้าย", donePair.sideLabel)
        assertEquals(1, donePair.completedReps)
    }

    @Test
    fun pauseFreezeAndDebug10xSpeedAndCardioCircuitAndAsymmetricCooldown() {
        val program = loadProgram()
        val tuesday = LocalDate.parse("2026-03-03") // cardio
        val cardioSched = program.scheduleFor(tuesday)
        val cardioSteps = buildSessionSteps(program, cardioSched, TrainingLevel.NORMAL, noEquipment = false)

        // Cardio circuit expands 5 rounds x 3 moves = 15 circuit steps
        val circuitSteps = cardioSteps.filter { it.isCardioCircuit }
        assertEquals(15, circuitSteps.size)
        assertEquals(1, circuitSteps.first().roundNumber)
        assertEquals(5, circuitSteps.first().totalRounds)
        assertEquals(45, circuitSteps.first().minReps)
        assertEquals(15, circuitSteps.first().restSec)

        // Asymmetric cooldown stretch (ท่า 10: right 2 rounds / left 1 round at min defaults)
        val trapRight = cardioSteps.first { it.id == "upper_trap_neck_stretch-ขวา" }
        val trapLeft = cardioSteps.first { it.id == "upper_trap_neck_stretch-ซ้าย" }
        assertEquals(2, trapRight.sets)
        assertEquals(1, trapLeft.sets)

        // Pause freezes virtual time; 10x speed advances 10x faster
        val engine = WorkoutPlayerEngine(cardioSteps, initialElapsedRealtimeMs = 1000L)
        engine.skipWarmup()
        engine.skipCountdown()
        assertEquals(45, (engine.snapshot() as PlayerState.WorkingTimed).remainingSec)

        engine.pause(1000L)
        engine.advanceTo(11_000L) // 10 real seconds while paused -> no progress!
        assertEquals(45, (engine.snapshot() as PlayerState.WorkingTimed).remainingSec)

        engine.resume(11_000L)
        engine.setSpeedMultiplier(10)
        engine.advanceTo(13_000L) // 2 real seconds * 10 = 20 virtual seconds!
        assertEquals(25, (engine.snapshot() as PlayerState.WorkingTimed).remainingSec)

        // Finish all remaining cardio work + cooldown quickly via skip/advance to reach Completed
        var safety = 0
        while (engine.snapshot() !is PlayerState.Completed && safety++ < 200) {
            when (engine.snapshot()) {
                is PlayerState.Warmup -> engine.skipWarmup()
                is PlayerState.Countdown -> engine.skipCountdown()
                is PlayerState.WorkingTimed -> engine.finishCurrentSet()
                is PlayerState.Resting -> engine.skipRest()
                is PlayerState.SideSwitchPrompt -> engine.continueFromSideSwitch()
                is PlayerState.WorkingRep -> engine.advanceVirtual(120_000L)
                is PlayerState.Completed -> break
            }
        }
        val completed = engine.snapshot() as PlayerState.Completed
        assertEquals(5, completed.cardioRoundsCompleted)
        assertTrue(completed.completedExercises.isNotEmpty())
        assertTrue(engine.completedCheckIds.isNotEmpty())
    }
}
