package app.beta

import kotlin.math.ceil

enum class SessionSection(val label: String) {
    WARMUP("วอร์มอัพ"),
    MAIN("ท่าหลัก"),
    COOLDOWN("คูลดาวน์"),
}

enum class PlayerSignal {
    COUNTDOWN_TICK,
    PHASE_CHANGE,
    SIDE_SWITCH,
    REST_END,
    SESSION_COMPLETE,
}

data class SessionStep(
    val section: SessionSection,
    val id: String,
    val title: String,
    val feelTarget: String,
    val warmupDurationSec: Int = 0,
    val warmupDescription: String = "",
    val exercise: Exercise? = null,
    val resolved: ResolvedVolume? = null,
    val sets: Int = 1,
    val minReps: Int = 1,
    val maxReps: Int = 1,
    val restSec: Int = 0,
    val tempoPhases: List<TempoPhase> = emptyList(),
    val countType: String = "ครั้ง",
    val isCardioCircuit: Boolean = false,
    val roundNumber: Int = 0,
    val totalRounds: Int = 0,
    val sideOverride: String? = null, // for asymmetric stretches (e.g., "ขวา" / "ซ้าย")
    val checkIds: List<String> = emptyList(),
)

sealed class PlayerState {
    data class Warmup(
        val step: SessionStep,
        val remainingSec: Int,
        val totalSec: Int,
        val nextTitle: String,
    ) : PlayerState()

    data class Countdown(
        val section: SessionSection,
        val title: String,
        val sideLabel: String?,
        val remainingSec: Int,
        val totalSec: Int,
    ) : PlayerState()

    data class WorkingRep(
        val step: SessionStep,
        val setNumber: Int,
        val totalSets: Int,
        val completedReps: Int,
        val currentRepNumber: Int,
        val minReps: Int,
        val maxReps: Int,
        val isPair: Boolean,
        val isPerSide: Boolean,
        val sideLabel: String?,
        val phaseName: String,
        val phaseIndex: Int,
        val totalPhases: Int,
        val phaseSecond: Int,
        val phaseDurationSec: Int,
        val phaseProgress: Float,
        val finisherBanner: String?,
        val canFinishSet: Boolean,
    ) : PlayerState()

    data class WorkingTimed(
        val step: SessionStep,
        val setNumber: Int,
        val totalSets: Int,
        val sideLabel: String?,
        val remainingSec: Int,
        val totalSec: Int,
        val nextMoveTitle: String?,
    ) : PlayerState()

    data class SideSwitchPrompt(
        val step: SessionStep,
        val setNumber: Int,
        val totalSets: Int,
        val finishedSide: String,
        val nextSide: String?,
        val finisherText: String,
    ) : PlayerState()

    data class Resting(
        val section: SessionSection,
        val remainingSec: Int,
        val totalSec: Int,
        val nextTitle: String,
        val nextSubtitle: String,
        val isCardioRest: Boolean,
        val roundNumber: Int,
        val totalRounds: Int,
    ) : PlayerState()

    data class Completed(
        val totalElapsedSec: Int,
        val completedExercises: List<String>,
        val completedSetsCount: Int,
        val cardioRoundsCompleted: Int,
    ) : PlayerState()
}

/** Builds the ordered Warmup -> Main -> Cooldown queue using MINIMUM range values as defaults. */
fun buildSessionSteps(
    program: TrainingProgram,
    schedule: DaySchedule,
    level: TrainingLevel,
    noEquipment: Boolean,
    deloadActive: Boolean = false,
): List<SessionStep> {
    val steps = mutableListOf<SessionStep>()

    // 1. Warmup (minimum minutes)
    if (schedule.warmup.minutesMin > 0) {
        steps +=
            SessionStep(
                section = SessionSection.WARMUP,
                id = "warmup-${schedule.type}",
                title = "วอร์มอัพก่อนเริ่มฝึก",
                feelTarget = "ขยับช้าๆ ให้ข้อต่ออุ่นและลมหายใจสม่ำเสมอ",
                warmupDurationSec = schedule.warmup.minutesMin * 60,
                warmupDescription = schedule.warmup.description,
            )
    }

    // 2. Main section
    val circuit = schedule.cardioCircuit
    if (schedule.type == "cardio" && circuit != null && circuit.moveIds.isNotEmpty()) {
        val rounds =
            if (deloadActive) {
                3
            } else {
                when (level) {
                    TrainingLevel.REGRESSION -> 3
                    TrainingLevel.NORMAL -> circuit.roundsMin
                    TrainingLevel.PROGRESSION -> circuit.roundsMax
                }
            }
        for (round in 1..rounds) {
            circuit.moveIds.forEachIndexed { idx, moveId ->
                val ex = program.exercise(moveId) ?: return@forEachIndexed
                val resolved = program.resolveVolume(ex, level, noEquipment, deloadActive)
                steps +=
                    SessionStep(
                        section = SessionSection.MAIN,
                        id = "${ex.id}-r$round",
                        title = ex.nameTh,
                        feelTarget = ex.feelTarget,
                        exercise = ex,
                        resolved = resolved,
                        sets = 1,
                        minReps = circuit.workSeconds,
                        maxReps = circuit.workSeconds,
                        restSec = circuit.restSeconds,
                        countType = "ทำเป็นวินาที",
                        isCardioCircuit = true,
                        roundNumber = round,
                        totalRounds = rounds,
                        checkIds = if (round == rounds && idx == circuit.moveIds.lastIndex) listOf(ex.id) else listOf(ex.id),
                    )
            }
        }
    } else {
        schedule.mainIds.forEach { id ->
            val ex = program.exercise(id) ?: return@forEach
            val resolved = program.resolveVolume(ex, level, noEquipment, deloadActive)
            val sets = resolved.setsMin.coerceAtLeast(1)
            val checkIds = if (sets <= 1) listOf(ex.id) else (1..sets).map { "${ex.id}-s$it" }
            steps +=
                SessionStep(
                    section = SessionSection.MAIN,
                    id = ex.id,
                    title = ex.nameTh,
                    feelTarget = ex.feelTarget,
                    exercise = ex,
                    resolved = resolved,
                    sets = sets,
                    minReps = resolved.amountMin.coerceAtLeast(1),
                    maxReps = resolved.amountMax.coerceAtLeast(resolved.amountMin),
                    restSec = resolved.restSecMin ?: 0,
                    tempoPhases = resolved.tempo.ifEmpty { listOf(TempoPhase("ทำท่า", 2, 2)) },
                    countType = resolved.countType,
                    checkIds = checkIds,
                )
        }
    }

    // 3. Cooldown (respecting asymmetric side rounds, e.g., right 2 / left 1 using min default)
    schedule.cooldownIds.forEach { id ->
        val ex = program.exercise(id) ?: return@forEach
        val resolved = program.resolveVolume(ex, level, noEquipment)
        val asym = ex.volume.asymmetricSides
        if (asym != null && asym.sides.isNotEmpty()) {
            asym.sides.forEach { side ->
                val sets = side.setsMin.coerceAtLeast(1)
                steps +=
                    SessionStep(
                        section = SessionSection.COOLDOWN,
                        id = "${ex.id}-${side.side}",
                        title = "${ex.nameTh} (ข้าง${side.side})",
                        feelTarget = ex.feelTarget,
                        exercise = ex,
                        resolved = resolved,
                        sets = sets,
                        minReps = resolved.amountMin.coerceAtLeast(1),
                        maxReps = resolved.amountMax.coerceAtLeast(resolved.amountMin),
                        restSec = resolved.restSecMin ?: 0,
                        tempoPhases = resolved.tempo,
                        countType = resolved.countType,
                        sideOverride = "ข้าง${side.side}",
                        checkIds = listOf(ex.id),
                    )
            }
        } else {
            val sets = resolved.setsMin.coerceAtLeast(1)
            val checkIds = if (sets <= 1) listOf(ex.id) else (1..sets).map { "${ex.id}-s$it" }
            steps +=
                SessionStep(
                    section = SessionSection.COOLDOWN,
                    id = ex.id,
                    title = ex.nameTh,
                    feelTarget = ex.feelTarget,
                    exercise = ex,
                    resolved = resolved,
                    sets = sets,
                    minReps = resolved.amountMin.coerceAtLeast(1),
                    maxReps = resolved.amountMax.coerceAtLeast(resolved.amountMin),
                    restSec = resolved.restSecMin ?: 0,
                    tempoPhases = resolved.tempo,
                    countType = resolved.countType,
                    checkIds = checkIds,
                )
        }
    }

    return steps
}

/**
 * Pure Kotlin real-time state machine driven by elapsedRealtime deltas.
 * Safe to test directly on JVM with no Android dependencies.
 */
class WorkoutPlayerEngine(
    val steps: List<SessionStep>,
    initialElapsedRealtimeMs: Long = 0L,
    private val countdownDurationSec: Int = 3,
) {
    private var lastRealtimeMs: Long = initialElapsedRealtimeMs
    var isPaused: Boolean = false
        private set
    var speedMultiplier: Int = 1
        private set
    var totalVirtualElapsedMs: Long = 0L
        private set

    var stepIndex: Int = 0
        private set
    private var setNumber: Int = 1
    private var sideIndex: Int = 0 // 0 = left/first, 1 = right/second

    private enum class InternalMode {
        WARMUP,
        COUNTDOWN,
        WORKING_REP,
        WORKING_TIMED,
        SIDE_SWITCH,
        RESTING,
        COMPLETED,
    }

    private var mode: InternalMode = InternalMode.COMPLETED
    private var timerRemainingMs: Long = 0L
    private var timerTotalMs: Long = 0L
    private var lastAnnouncedSec: Int = -1

    // Tempo / rep tracking
    private var completedReps: Int = 0
    private var pairHalf: Int = 0 // 0 = left half, 1 = right half (for คู่ซ้ายขวา)
    private var phaseIndex: Int = 0
    private var phaseElapsedMs: Long = 0L
    private var pendingAfterCountdown: InternalMode = InternalMode.WORKING_REP
    private var pendingNextStepAfterRest: Boolean = false
    private var pendingSideSwitchAfterPrompt: Boolean = false

    val completedCheckIds: MutableSet<String> = linkedSetOf()
    private val completedExerciseNames: MutableSet<String> = linkedSetOf()
    var completedSetsCount: Int = 0
        private set
    var cardioRoundsCompleted: Int = 0
        private set

    init {
        if (steps.isEmpty()) {
            mode = InternalMode.COMPLETED
        } else {
            enterStep(0, skipInitialCountdown = false)
        }
    }

    val totalSteps: Int
        get() = steps.size.coerceAtLeast(1)

    val sessionProgressFraction: Float
        get() =
            when {
                mode == InternalMode.COMPLETED -> 1f
                steps.isEmpty() -> 1f
                else -> (stepIndex.toFloat() / steps.size.toFloat()).coerceIn(0f, 1f)
            }

    val currentSection: SessionSection
        get() = steps.getOrNull(stepIndex)?.section ?: SessionSection.COOLDOWN

    fun setSpeedMultiplier(multiplier: Int) {
        speedMultiplier = if (multiplier >= 10) 10 else 1
    }

    fun pause(nowElapsedRealtimeMs: Long): List<PlayerSignal> {
        val signals = advanceTo(nowElapsedRealtimeMs)
        isPaused = true
        return signals
    }

    fun resume(nowElapsedRealtimeMs: Long) {
        lastRealtimeMs = nowElapsedRealtimeMs
        isPaused = false
    }

    fun advanceTo(nowElapsedRealtimeMs: Long): List<PlayerSignal> {
        val rawDelta = (nowElapsedRealtimeMs - lastRealtimeMs).coerceAtLeast(0L)
        lastRealtimeMs = nowElapsedRealtimeMs
        if (isPaused || mode == InternalMode.COMPLETED || rawDelta == 0L) return emptyList()
        return advanceVirtual(rawDelta * speedMultiplier.toLong())
    }

    fun advanceVirtual(deltaMs: Long): List<PlayerSignal> {
        if (isPaused || mode == InternalMode.COMPLETED || deltaMs <= 0L) return emptyList()
        val signals = mutableListOf<PlayerSignal>()
        var remaining = deltaMs
        var guard = 0
        while (remaining > 0L && mode != InternalMode.COMPLETED && guard++ < 5000) {
            val chunk = minOf(remaining, 250L)
            totalVirtualElapsedMs += chunk
            remaining -= chunk
            tickChunk(chunk, signals)
        }
        return signals
    }

    private fun tickChunk(dt: Long, signals: MutableList<PlayerSignal>) {
        when (mode) {
            InternalMode.WARMUP -> {
                timerRemainingMs = (timerRemainingMs - dt).coerceAtLeast(0L)
                if (timerRemainingMs == 0L) {
                    signals += PlayerSignal.PHASE_CHANGE
                    moveToNextStep(withCountdown = true)
                }
            }
            InternalMode.COUNTDOWN -> {
                timerRemainingMs = (timerRemainingMs - dt).coerceAtLeast(0L)
                val sec = ceil(timerRemainingMs / 1000.0).toInt()
                if (sec in 1..countdownDurationSec && sec != lastAnnouncedSec) {
                    lastAnnouncedSec = sec
                    signals += PlayerSignal.COUNTDOWN_TICK
                }
                if (timerRemainingMs == 0L) {
                    signals += PlayerSignal.PHASE_CHANGE
                    startPendingWork()
                }
            }
            InternalMode.WORKING_TIMED -> {
                timerRemainingMs = (timerRemainingMs - dt).coerceAtLeast(0L)
                if (timerRemainingMs == 0L) {
                    completeCurrentTimedSet(signals)
                }
            }
            InternalMode.WORKING_REP -> {
                val step = steps[stepIndex]
                val phases = step.tempoPhases
                val currentPhase = phases[phaseIndex]
                val phaseDurMs = currentPhase.secondsMin.coerceAtLeast(1) * 1000L
                phaseElapsedMs += dt
                if (phaseElapsedMs >= phaseDurMs) {
                    phaseElapsedMs -= phaseDurMs
                    phaseIndex += 1
                    if (phaseIndex >= phases.size) {
                        phaseIndex = 0
                        onTempoCycleCompleted(step, signals)
                    } else {
                        signals += PlayerSignal.PHASE_CHANGE
                    }
                }
            }
            InternalMode.RESTING -> {
                timerRemainingMs = (timerRemainingMs - dt).coerceAtLeast(0L)
                if (timerRemainingMs == 0L) {
                    signals += PlayerSignal.REST_END
                    val currentStep = steps[stepIndex]
                    if (pendingNextStepAfterRest) {
                        // In cardio circuit, flow directly into next 45s move!
                        val nextIdx = stepIndex + 1
                        val nextIsCardio = steps.getOrNull(nextIdx)?.isCardioCircuit == true
                        moveToNextStep(withCountdown = !(currentStep.isCardioCircuit && nextIsCardio))
                    } else {
                        beginCountdownFor(workModeFor(currentStep))
                    }
                }
            }
            InternalMode.SIDE_SWITCH,
            InternalMode.COMPLETED -> Unit
        }
    }

    private fun onTempoCycleCompleted(step: SessionStep, signals: MutableList<PlayerSignal>) {
        val isPair = step.countType == "คู่ซ้ายขวา"
        if (isPair) {
            if (pairHalf == 0) {
                pairHalf = 1
                signals += PlayerSignal.PHASE_CHANGE
                return
            } else {
                pairHalf = 0
                completedReps += 1
            }
        } else {
            completedReps += 1
        }

        if (completedReps >= step.maxReps) {
            finishCurrentSetInternal(step, signals)
        } else {
            signals += PlayerSignal.PHASE_CHANGE
        }
    }

    private fun completeCurrentTimedSet(signals: MutableList<PlayerSignal>) {
        val step = steps[stepIndex]
        markStepSetCompleted(step, setNumber)

        if (step.isCardioCircuit) {
            val nextStep = steps.getOrNull(stepIndex + 1)
            if (nextStep?.isCardioCircuit == true && step.roundNumber < nextStep.roundNumber) {
                cardioRoundsCompleted = maxOf(cardioRoundsCompleted, step.roundNumber)
            } else if (nextStep?.isCardioCircuit != true) {
                cardioRoundsCompleted = maxOf(cardioRoundsCompleted, step.roundNumber)
            }
            if (step.restSec > 0 && nextStep != null) {
                startRest(step.restSec, nextStepAfterRest = true)
            } else {
                moveToNextStep(withCountdown = false)
            }
            return
        }

        // Timed stretch / continuous hold
        if (setNumber < step.sets) {
            setNumber += 1
            if (step.restSec > 0) {
                startRest(step.restSec, nextStepAfterRest = false)
            } else {
                beginCountdownFor(InternalMode.WORKING_TIMED)
            }
        } else if (step.restSec > 0 && stepIndex + 1 < steps.size) {
            startRest(step.restSec, nextStepAfterRest = true)
        } else {
            moveToNextStep(withCountdown = true)
        }
    }

    fun finishCurrentSet(): List<PlayerSignal> {
        val signals = mutableListOf<PlayerSignal>()
        val step = steps.getOrNull(stepIndex) ?: return signals
        when (mode) {
            InternalMode.WORKING_REP -> {
                if (completedReps >= step.minReps) {
                    finishCurrentSetInternal(step, signals)
                }
            }
            InternalMode.WORKING_TIMED -> completeCurrentTimedSet(signals)
            InternalMode.WARMUP -> {
                signals += PlayerSignal.PHASE_CHANGE
                moveToNextStep(withCountdown = true)
            }
            else -> Unit
        }
        return signals
    }

    private fun finishCurrentSetInternal(step: SessionStep, signals: MutableList<PlayerSignal>) {
        val isPerSide = step.countType == "ครั้งต่อข้าง"
        val pulsesFinisher = pulsesFinisherFor(step)

        if (isPerSide && sideIndex == 0) {
            sideIndex = 1
            completedReps = 0
            phaseIndex = 0
            phaseElapsedMs = 0L
            if (pulsesFinisher != null) {
                mode = InternalMode.SIDE_SWITCH
                pendingSideSwitchAfterPrompt = true
                signals += PlayerSignal.SIDE_SWITCH
            } else {
                signals += PlayerSignal.SIDE_SWITCH
                beginCountdownFor(InternalMode.WORKING_REP)
            }
            return
        }

        // Both sides done (or single-side exercise done)
        if (isPerSide && pulsesFinisher != null && mode != InternalMode.SIDE_SWITCH) {
            mode = InternalMode.SIDE_SWITCH
            pendingSideSwitchAfterPrompt = false
            signals += PlayerSignal.SIDE_SWITCH
            return
        }

        completeRepSetAndAdvance(step, signals)
    }

    fun continueFromSideSwitch(): List<PlayerSignal> {
        if (mode != InternalMode.SIDE_SWITCH) return emptyList()
        val signals = mutableListOf<PlayerSignal>()
        val step = steps[stepIndex]
        if (pendingSideSwitchAfterPrompt) {
            beginCountdownFor(InternalMode.WORKING_REP)
        } else {
            completeRepSetAndAdvance(step, signals)
        }
        return signals
    }

    private fun completeRepSetAndAdvance(step: SessionStep, signals: MutableList<PlayerSignal>) {
        markStepSetCompleted(step, setNumber)
        if (setNumber < step.sets) {
            setNumber += 1
            sideIndex = 0
            completedReps = 0
            pairHalf = 0
            phaseIndex = 0
            phaseElapsedMs = 0L
            if (step.restSec > 0) {
                startRest(step.restSec, nextStepAfterRest = false)
            } else {
                beginCountdownFor(InternalMode.WORKING_REP)
            }
        } else if (step.restSec > 0 && stepIndex + 1 < steps.size) {
            startRest(step.restSec, nextStepAfterRest = true)
        } else {
            moveToNextStep(withCountdown = true)
        }
    }

    private fun markStepSetCompleted(step: SessionStep, setNum: Int) {
        completedSetsCount += 1
        step.exercise?.let { completedExerciseNames += it.nameTh }
        if (step.checkIds.isNotEmpty()) {
            val checkId = step.checkIds.getOrNull(setNum - 1) ?: step.checkIds.last()
            completedCheckIds += checkId
        }
    }

    fun addRestSeconds(seconds: Int) {
        if (mode != InternalMode.RESTING || seconds <= 0) return
        val addMs = seconds * 1000L
        timerRemainingMs += addMs
        timerTotalMs += addMs
    }

    fun skipRest(): List<PlayerSignal> {
        if (mode != InternalMode.RESTING) return emptyList()
        val currentStep = steps[stepIndex]
        if (pendingNextStepAfterRest) {
            val nextIdx = stepIndex + 1
            val nextIsCardio = steps.getOrNull(nextIdx)?.isCardioCircuit == true
            moveToNextStep(withCountdown = !(currentStep.isCardioCircuit && nextIsCardio))
        } else {
            beginCountdownFor(workModeFor(currentStep))
        }
        return listOf(PlayerSignal.PHASE_CHANGE)
    }

    fun skipWarmup(): List<PlayerSignal> {
        if (mode != InternalMode.WARMUP) return emptyList()
        moveToNextStep(withCountdown = true)
        return listOf(PlayerSignal.PHASE_CHANGE)
    }

    fun skipCountdown(): List<PlayerSignal> {
        if (mode != InternalMode.COUNTDOWN) return emptyList()
        startPendingWork()
        return listOf(PlayerSignal.PHASE_CHANGE)
    }

    private fun startRest(restSec: Int, nextStepAfterRest: Boolean) {
        mode = InternalMode.RESTING
        timerTotalMs = restSec.coerceAtLeast(1) * 1000L
        timerRemainingMs = timerTotalMs
        pendingNextStepAfterRest = nextStepAfterRest
    }

    private fun moveToNextStep(withCountdown: Boolean) {
        stepIndex += 1
        if (stepIndex >= steps.size) {
            mode = InternalMode.COMPLETED
            return
        }
        enterStep(stepIndex, skipInitialCountdown = !withCountdown)
    }

    private fun workModeFor(step: SessionStep): InternalMode =
        when (step.countType) {
            "ทำเป็นวินาที",
            "ค้างเป็นวินาที",
            "ทำต่อเนื่องเป็นนาที" -> InternalMode.WORKING_TIMED
            else -> InternalMode.WORKING_REP
        }

    private fun enterStep(index: Int, skipInitialCountdown: Boolean) {
        val step = steps[index]
        setNumber = 1
        sideIndex = 0
        completedReps = 0
        pairHalf = 0
        phaseIndex = 0
        phaseElapsedMs = 0L

        if (step.section == SessionSection.WARMUP) {
            mode = InternalMode.WARMUP
            timerTotalMs = step.warmupDurationSec.coerceAtLeast(1) * 1000L
            timerRemainingMs = timerTotalMs
            return
        }

        val targetMode = workModeFor(step)

        if (skipInitialCountdown || countdownDurationSec <= 0) {
            pendingAfterCountdown = targetMode
            startPendingWork()
        } else {
            beginCountdownFor(targetMode)
        }
    }

    private fun beginCountdownFor(nextMode: InternalMode) {
        pendingAfterCountdown = nextMode
        mode = InternalMode.COUNTDOWN
        timerTotalMs = countdownDurationSec.coerceAtLeast(1) * 1000L
        timerRemainingMs = timerTotalMs
        lastAnnouncedSec = countdownDurationSec + 1
    }

    private fun startPendingWork() {
        val step = steps[stepIndex]
        mode = pendingAfterCountdown
        if (mode == InternalMode.WORKING_TIMED) {
            val durSec =
                if (step.countType == "ทำต่อเนื่องเป็นนาที") step.minReps * 60 else step.minReps
            timerTotalMs = durSec.coerceAtLeast(1) * 1000L
            timerRemainingMs = timerTotalMs
        } else {
            phaseIndex = 0
            phaseElapsedMs = 0L
        }
    }

    private fun activeFinisherBanner(step: SessionStep, currentRepNumber: Int): String? {
        val finisher = step.exercise?.volume?.finisher ?: return null
        if (finisher.contains("1.5", ignoreCase = true)) {
            val triggerFrom = maxOf(1, step.minReps - 4)
            if (currentRepNumber >= triggerFrom) {
                return "5 ครั้งสุดท้าย: ทำแบบ 1.5 Reps"
            }
        }
        return null
    }

    private fun pulsesFinisherFor(step: SessionStep): String? {
        val finisher = step.exercise?.volume?.finisher ?: return null
        return if (finisher.contains("Pulses", ignoreCase = true)) {
            "จบข้างนี้: ทำ Pulses 5 ครั้ง"
        } else {
            null
        }
    }

    fun snapshot(): PlayerState {
        if (mode == InternalMode.COMPLETED || stepIndex >= steps.size) {
            return PlayerState.Completed(
                totalElapsedSec = (totalVirtualElapsedMs / 1000L).toInt(),
                completedExercises = completedExerciseNames.toList(),
                completedSetsCount = completedSetsCount,
                cardioRoundsCompleted = cardioRoundsCompleted,
            )
        }
        val step = steps[stepIndex]
        val nextStep = steps.getOrNull(stepIndex + 1)

        return when (mode) {
            InternalMode.WARMUP ->
                PlayerState.Warmup(
                    step = step,
                    remainingSec = ceil(timerRemainingMs / 1000.0).toInt(),
                    totalSec = (timerTotalMs / 1000L).toInt().coerceAtLeast(1),
                    nextTitle = nextStep?.title.orEmpty(),
                )
            InternalMode.COUNTDOWN -> {
                val sideLabel =
                    when {
                        step.sideOverride != null -> step.sideOverride
                        step.countType == "ครั้งต่อข้าง" -> if (sideIndex == 0) "ข้างซ้าย" else "ข้างขวา"
                        step.countType == "คู่ซ้ายขวา" -> "เริ่มข้างซ้ายก่อน"
                        else -> null
                    }
                PlayerState.Countdown(
                    section = step.section,
                    title = step.title,
                    sideLabel = sideLabel,
                    remainingSec = ceil(timerRemainingMs / 1000.0).toInt().coerceAtLeast(1),
                    totalSec = (timerTotalMs / 1000L).toInt().coerceAtLeast(1),
                )
            }
            InternalMode.WORKING_REP -> {
                val phases = step.tempoPhases
                val phase = phases[phaseIndex]
                val phaseDurSec = phase.secondsMin.coerceAtLeast(1)
                val currentRep = (completedReps + 1).coerceAtMost(step.maxReps)
                val sideLabel =
                    when {
                        step.countType == "คู่ซ้ายขวา" -> if (pairHalf == 0) "ข้างซ้าย" else "ข้างขวา"
                        step.countType == "ครั้งต่อข้าง" -> if (sideIndex == 0) "ข้างซ้าย" else "ข้างขวา"
                        else -> step.sideOverride
                    }
                PlayerState.WorkingRep(
                    step = step,
                    setNumber = setNumber,
                    totalSets = step.sets,
                    completedReps = completedReps,
                    currentRepNumber = currentRep,
                    minReps = step.minReps,
                    maxReps = step.maxReps,
                    isPair = step.countType == "คู่ซ้ายขวา",
                    isPerSide = step.countType == "ครั้งต่อข้าง",
                    sideLabel = sideLabel,
                    phaseName = phase.phase,
                    phaseIndex = phaseIndex,
                    totalPhases = phases.size,
                    phaseSecond = ((phaseElapsedMs / 1000L).toInt() + 1).coerceAtMost(phaseDurSec),
                    phaseDurationSec = phaseDurSec,
                    phaseProgress = (phaseElapsedMs.toFloat() / (phaseDurSec * 1000f)).coerceIn(0f, 1f),
                    finisherBanner = activeFinisherBanner(step, currentRep),
                    canFinishSet = completedReps >= step.minReps,
                )
            }
            InternalMode.WORKING_TIMED ->
                PlayerState.WorkingTimed(
                    step = step,
                    setNumber = setNumber,
                    totalSets = step.sets,
                    sideLabel = step.sideOverride,
                    remainingSec = ceil(timerRemainingMs / 1000.0).toInt(),
                    totalSec = (timerTotalMs / 1000L).toInt().coerceAtLeast(1),
                    nextMoveTitle = nextStep?.title,
                )
            InternalMode.SIDE_SWITCH ->
                PlayerState.SideSwitchPrompt(
                    step = step,
                    setNumber = setNumber,
                    totalSets = step.sets,
                    finishedSide = if (pendingSideSwitchAfterPrompt) "ข้างซ้าย" else "ข้างขวา",
                    nextSide = if (pendingSideSwitchAfterPrompt) "ข้างขวา" else null,
                    finisherText = pulsesFinisherFor(step).orEmpty(),
                )
            InternalMode.RESTING -> {
                val upcoming = if (pendingNextStepAfterRest) nextStep else step
                val upcomingSubtitle =
                    if (pendingNextStepAfterRest) {
                        upcoming?.section?.label.orEmpty()
                    } else {
                        "เซตที่ $setNumber / ${step.sets}"
                    }
                PlayerState.Resting(
                    section = step.section,
                    remainingSec = ceil(timerRemainingMs / 1000.0).toInt(),
                    totalSec = (timerTotalMs / 1000L).toInt().coerceAtLeast(1),
                    nextTitle = upcoming?.title.orEmpty(),
                    nextSubtitle = upcomingSubtitle,
                    isCardioRest = step.isCardioCircuit,
                    roundNumber = step.roundNumber,
                    totalRounds = step.totalRounds,
                )
            }
            InternalMode.COMPLETED ->
                PlayerState.Completed(
                    totalElapsedSec = (totalVirtualElapsedMs / 1000L).toInt(),
                    completedExercises = completedExerciseNames.toList(),
                    completedSetsCount = completedSetsCount,
                    cardioRoundsCompleted = cardioRoundsCompleted,
                )
        }
    }
}
