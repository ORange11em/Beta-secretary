package app.beta

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.beta.ui.components.BetaMascot
import app.beta.ui.components.BetaMood
import app.beta.ui.components.BetaOutlinedButton
import app.beta.ui.motion.BetaMiniConfettiBurst
import app.beta.ui.theme.BetaRadius
import app.beta.ui.theme.BetaSpacing
import kotlinx.coroutines.delay

@Composable
fun WorkoutPlayerDialog(
    program: TrainingProgram,
    schedule: DaySchedule,
    level: TrainingLevel,
    noEquipment: Boolean,
    deloadActive: Boolean = false,
    vibrateEnabled: Boolean,
    tickSoundEnabled: Boolean,
    onCheckSymptoms: (Set<String>, SymptomEvaluation) -> Unit = { _, _ -> },
    onSaveProgress: (
        completedCheckIds: Set<String>,
        cardioRounds: Int,
        durationSec: Int,
        finished: Boolean,
    ) -> Unit,
    onClose: () -> Unit,
) {
    val t = telemetry
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    // Keep screen awake during the entire workout session
    DisposableEffect(context) {
        val window = context.findHostActivity()?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    // Optional soft tick sound (default OFF for dorm quietness)
    val toneGenerator = remember(tickSoundEnabled) {
        if (tickSoundEnabled) {
            runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 25) }.getOrNull()
        } else {
            null
        }
    }
    DisposableEffect(toneGenerator) { onDispose { toneGenerator?.release() } }

    val engine = remember(schedule.type, level, noEquipment, deloadActive) {
        val steps = buildSessionSteps(program, schedule, level, noEquipment, deloadActive)
        WorkoutPlayerEngine(steps = steps, initialElapsedRealtimeMs = SystemClock.elapsedRealtime())
    }

    var state by remember(engine) { mutableStateOf(engine.snapshot()) }
    var paused by remember(engine) { mutableStateOf(false) }
    var fast10x by remember(engine) { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }
    var showSymptomCheck by remember { mutableStateOf(false) }
    var savedCompleted by remember(engine) { mutableStateOf(false) }
    var confettiBurst by remember(engine) { mutableIntStateOf(0) }

    fun dispatchSignals(signals: List<PlayerSignal>) {
        signals.forEach { sig ->
            when (sig) {
                PlayerSignal.PHASE_CHANGE,
                PlayerSignal.COUNTDOWN_TICK -> {
                    if (vibrateEnabled) {
                        context.vibratePattern(strong = false)
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    if (tickSoundEnabled) {
                        runCatching { toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 25) }
                    }
                }
                PlayerSignal.SIDE_SWITCH -> {
                    if (vibrateEnabled) {
                        context.vibratePattern(strong = false)
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                }
                PlayerSignal.REST_END -> {
                    if (vibrateEnabled) {
                        context.vibratePattern(strong = true)
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    if (tickSoundEnabled) {
                        runCatching { toneGenerator?.startTone(ToneGenerator.TONE_PROP_ACK, 80) }
                    }
                }
                PlayerSignal.SESSION_COMPLETE -> {
                    if (vibrateEnabled) context.vibratePattern(strong = true)
                }
            }
        }
    }

    // Real-time loop driven by SystemClock.elapsedRealtime() deltas (never tick counting)
    LaunchedEffect(engine) {
        while (true) {
            val now = SystemClock.elapsedRealtime()
            val signals = engine.advanceTo(now)
            if (signals.isNotEmpty()) dispatchSignals(signals)
            val next = engine.snapshot()
            state = next
            if (next is PlayerState.Completed && !savedCompleted) {
                savedCompleted = true
                confettiBurst += 1
                onSaveProgress(
                    engine.completedCheckIds.toSet(),
                    engine.cardioRoundsCompleted,
                    next.totalElapsedSec.coerceAtLeast(1),
                    true,
                )
            }
            delay(80L)
        }
    }

    fun requestExit() {
        if (state is PlayerState.Completed) {
            onClose()
        } else {
            if (!paused) {
                engine.pause(SystemClock.elapsedRealtime())
                paused = true
            }
            showExitConfirm = true
        }
    }

    BackHandler(onBack = ::requestExit)

    Dialog(
        onDismissRequest = ::requestExit,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = false),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = t.bg,
            contentColor = t.ink,
        ) {
            Box(Modifier.fillMaxSize()) {
                Column(
                    modifier =
                        Modifier.fillMaxSize()
                            .safeDrawingPadding()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    // Top bar: section badge + debug 10x chip + pause + close
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val badgeLabel =
                            if (state is PlayerState.Completed) "สรุปการฝึก"
                            else engine.currentSection.label
                        LiveBadge(
                            label = if (paused) "PAUSED • $badgeLabel" else badgeLabel,
                            active = !paused && state !is PlayerState.Completed,
                            color = if (state is PlayerState.Resting) t.lime else t.accent,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (BuildConfig.DEBUG && state !is PlayerState.Completed) {
                                Text(
                                    text = if (fast10x) "10x ON" else "10x",
                                    color = if (fast10x) t.onLime else t.muted,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    modifier =
                                        Modifier.clip(RoundedCornerShape(8.dp))
                                            .background(if (fast10x) t.lime else t.surfaceRaised)
                                            .border(1.dp, if (fast10x) t.lime else t.border, RoundedCornerShape(8.dp))
                                            .clickable {
                                                fast10x = !fast10x
                                                engine.setSpeedMultiplier(if (fast10x) 10 else 1)
                                            }
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                            if (state !is PlayerState.Completed) {
                                Text(
                                    text = if (paused) "ต่อ" else "พัก",
                                    color = t.ink,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    modifier =
                                        Modifier.heightIn(min = 40.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(t.surfaceRaised)
                                            .border(1.dp, t.border, RoundedCornerShape(10.dp))
                                            .clickable {
                                                val now = SystemClock.elapsedRealtime()
                                                if (paused) {
                                                    engine.resume(now)
                                                    paused = false
                                                } else {
                                                    dispatchSignals(engine.pause(now))
                                                    paused = true
                                                }
                                            }
                                            .padding(horizontal = 14.dp, vertical = 8.dp),
                                )
                            }
                            GlassIconButton(::requestExit, "ออกจากหน้าฝึก") {
                                Icon(Icons.Outlined.Close, null, modifier = Modifier.size(20.dp))
                            }
                        }
                    }

                    // Whole-session progress bar
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                schedule.groupTitle,
                                color = t.muted,
                                style = MaterialTheme.typography.labelSmall,
                            )
                            Text(
                                "${(engine.sessionProgressFraction * 100).toInt()}% • ${formatClock(engine.totalVirtualElapsedMs / 1000L)}",
                                color = t.lime,
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            )
                        }
                        LinearProgressIndicator(
                            progress = { engine.sessionProgressFraction },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(6.dp)),
                            color = t.lime,
                            trackColor = t.surfaceRaised,
                        )
                    }

                    when (val s = state) {
                        is PlayerState.Warmup -> {
                            WarmupView(
                                state = s,
                                onSkip = {
                                    dispatchSignals(engine.skipWarmup())
                                    state = engine.snapshot()
                                },
                            )
                        }
                        is PlayerState.Countdown -> {
                            CountdownView(
                                state = s,
                                onSkip = {
                                    dispatchSignals(engine.skipCountdown())
                                    state = engine.snapshot()
                                },
                            )
                        }
                        is PlayerState.WorkingRep -> {
                            WorkingRepView(
                                state = s,
                                onFinishSet = {
                                    dispatchSignals(engine.finishCurrentSet())
                                    state = engine.snapshot()
                                },
                            )
                        }
                        is PlayerState.WorkingTimed -> {
                            WorkingTimedView(
                                state = s,
                                onFinishNow = {
                                    dispatchSignals(engine.finishCurrentSet())
                                    state = engine.snapshot()
                                },
                            )
                        }
                        is PlayerState.SideSwitchPrompt -> {
                            SideSwitchView(
                                state = s,
                                onContinue = {
                                    dispatchSignals(engine.continueFromSideSwitch())
                                    state = engine.snapshot()
                                },
                            )
                        }
                        is PlayerState.Resting -> {
                            RestingView(
                                state = s,
                                onAdd15 = {
                                    engine.addRestSeconds(15)
                                    state = engine.snapshot()
                                },
                                onSkip = {
                                    dispatchSignals(engine.skipRest())
                                    state = engine.snapshot()
                                },
                            )
                        }
                        is PlayerState.Completed -> {
                            CompletedView(
                                state = s,
                                confettiTrigger = confettiBurst,
                                onDone = onClose,
                            )
                        }
                    }

                    // Always-accessible symptom check button on player and completion summary
                    BetaOutlinedButton(
                        label = "เช็กอาการ",
                        onClick = {
                            if (!paused && state !is PlayerState.Completed) {
                                engine.pause(SystemClock.elapsedRealtime())
                                paused = true
                            }
                            showSymptomCheck = true
                        },
                    )
                }
            }
        }
    }

    if (showSymptomCheck) {
        SymptomCheckDialog(
            onSave = { selectedIds, evaluation ->
                showSymptomCheck = false
                onCheckSymptoms(selectedIds, evaluation)
                if (evaluation.shouldStopToday && state !is PlayerState.Completed) {
                    if (engine.completedCheckIds.isNotEmpty() || engine.cardioRoundsCompleted > 0) {
                        onSaveProgress(
                            engine.completedCheckIds.toSet(),
                            engine.cardioRoundsCompleted,
                            (engine.totalVirtualElapsedMs / 1000L).toInt().coerceAtLeast(1),
                            false,
                        )
                    }
                    onClose()
                } else if (state !is PlayerState.Completed && paused) {
                    engine.resume(SystemClock.elapsedRealtime())
                    paused = false
                }
            },
            onDismiss = {
                showSymptomCheck = false
                if (state !is PlayerState.Completed && paused) {
                    engine.resume(SystemClock.elapsedRealtime())
                    paused = false
                }
            },
        )
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = {
                showExitConfirm = false
                engine.resume(SystemClock.elapsedRealtime())
                paused = false
            },
            title = { Text("ออกกลางคันหรือไม่") },
            text = {
                Text(
                    if (engine.completedCheckIds.isNotEmpty() || engine.cardioRoundsCompleted > 0) {
                        "ระบบจะบันทึกท่าและรอบที่ทำเสร็จไปแล้วลงประวัติการฝึก"
                    } else {
                        "ยังไม่มีเซ็ตที่ทำจบ หากออกตอนนี้จะกลับไปหน้าฝึก"
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExitConfirm = false
                        if (engine.completedCheckIds.isNotEmpty() || engine.cardioRoundsCompleted > 0) {
                            onSaveProgress(
                                engine.completedCheckIds.toSet(),
                                engine.cardioRoundsCompleted,
                                (engine.totalVirtualElapsedMs / 1000L).toInt().coerceAtLeast(1),
                                false,
                            )
                        }
                        onClose()
                    }
                ) {
                    Text("ออกจากการฝึก", color = t.amber)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showExitConfirm = false
                        engine.resume(SystemClock.elapsedRealtime())
                        paused = false
                    }
                ) {
                    Text("ฝึกต่อ")
                }
            },
        )
    }
}

@Composable
private fun WarmupView(state: PlayerState.Warmup, onSkip: () -> Unit) {
    val t = telemetry
    TelemetryCard(padding = PaddingValues(18.dp)) {
        Text(
            "วอร์มอัพ",
            color = t.accent,
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            state.step.warmupDescription,
            color = t.ink,
            style = MaterialTheme.typography.bodyLarge,
        )
    }
    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
        CircularTelemetryTimer(
            fraction = state.remainingSec.toFloat() / state.totalSec.coerceAtLeast(1),
            timeText = formatClock(state.remainingSec.toLong()),
            subtitle = "เตรียมพร้อมก่อนเริ่มท่าหลัก",
            accent = t.accent,
        )
    }
    if (state.nextTitle.isNotBlank()) {
        NextPreviewCard("ท่าถัดไป", state.nextTitle)
    }
    BigPrimaryButton("เริ่มท่าหลักเลย", onClick = onSkip)
}

@Composable
private fun CountdownView(state: PlayerState.Countdown, onSkip: () -> Unit) {
    val t = telemetry
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            "เตรียมตัว",
            color = t.accent,
            style = MaterialTheme.typography.titleLarge,
        )
        Text(
            state.title,
            color = t.ink,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            textAlign = TextAlign.Center,
        )
        state.sideLabel?.let {
            Text(
                it,
                color = t.lime,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            )
        }
        Text(
            "${state.remainingSec}",
            color = t.lime,
            fontSize = 96.sp,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum"),
        )
    }
    BigPrimaryButton("เริ่มทันที", onClick = onSkip)
}

@Composable
private fun WorkingRepView(state: PlayerState.WorkingRep, onFinishSet: () -> Unit) {
    val t = telemetry

    // Exercise header + set info
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            state.step.title,
            color = t.ink,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            textAlign = TextAlign.Center,
        )
        Text(
            buildString {
                append("เซต ${state.setNumber}/${state.totalSets}")
                if (state.sideLabel != null) append(" • ${state.sideLabel}")
            },
            color = t.accent,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        )
    }

    // Finisher banner (1.5 Reps last 5 reps on exercise 1)
    AnimatedVisibility(visible = state.finisherBanner != null) {
        Box(
            modifier =
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(t.amberSoft)
                    .border(1.5.dp, t.amber, RoundedCornerShape(14.dp))
                    .padding(14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                state.finisherBanner.orEmpty(),
                color = t.ink,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                textAlign = TextAlign.Center,
            )
        }
    }

    // Giant mat-readable rep counter & tempo phase name
    TelemetryCard(accentBorder = t.lime.copy(alpha = 0.7f), padding = PaddingValues(20.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                "${state.currentRepNumber}",
                color = t.lime,
                fontSize = 72.sp,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum"),
            )
            Text(
                buildString {
                    append("เป้าหมาย ${state.minReps}–${state.maxReps} ")
                    append(if (state.isPair) "คู่" else if (state.isPerSide) "ครั้ง/ข้าง" else "ครั้ง")
                    if (state.canFinishSet) append(" • ครบขั้นต่ำแล้ว")
                },
                color = t.muted,
                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "${state.phaseName} ${state.phaseSecond}/${state.phaseDurationSec} วิ",
                color = t.ink,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
            )
            // Tempo progress bar
            LinearProgressIndicator(
                progress = { state.phaseProgress },
                modifier = Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(8.dp)),
                color = t.accent,
                trackColor = t.surfaceRaised,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                state.step.tempoPhases.forEachIndexed { idx, p ->
                    val active = idx == state.phaseIndex
                    Text(
                        "${p.phase} ${p.secondsMin}",
                        color = if (active) t.lime else t.muted,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                            fontFeatureSettings = "tnum",
                        ),
                    )
                }
            }
        }
    }

    // Short feel target cue
    FeelCueCard(state.step.feelTarget)

    // Large finish-set button once minimum reps reached (or disabled hint until reached)
    if (state.canFinishSet) {
        BigPrimaryButton(
            label = if (state.isPerSide && state.sideLabel == "ข้างซ้าย") "จบข้างซ้าย" else "จบเซ็ต",
            onClick = onFinishSet,
        )
    } else {
        Text(
            "นับอัตโนมัติตามจังหวะ • ปุ่ม “จบเซ็ต” จะพร้อมเมื่อครบ ${state.minReps} " +
                (if (state.isPair) "คู่" else "ครั้ง"),
            color = t.muted,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun WorkingTimedView(state: PlayerState.WorkingTimed, onFinishNow: () -> Unit) {
    val t = telemetry
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (state.step.isCardioCircuit) {
            Text(
                "รอบ ${state.step.roundNumber}/${state.step.totalRounds}",
                color = t.lime,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            )
        }
        Text(
            state.step.title,
            color = t.ink,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            textAlign = TextAlign.Center,
        )
        Text(
            buildString {
                if (state.step.isCardioCircuit) {
                    append("คาร์ดิโอวงจร")
                } else {
                    append("รอบ ${state.setNumber}/${state.totalSets}")
                }
                if (state.sideLabel != null) append(" • ${state.sideLabel}")
            },
            color = t.accent,
            style = MaterialTheme.typography.titleMedium,
        )
    }

    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
        CircularTelemetryTimer(
            fraction = state.remainingSec.toFloat() / state.totalSec.coerceAtLeast(1),
            timeText = formatClock(state.remainingSec.toLong()),
            subtitle = if (state.step.isCardioCircuit) "ทำต่อเนื่อง" else "ค้างท่า",
            accent = t.lime,
        )
    }

    FeelCueCard(state.step.feelTarget)

    if (!state.nextMoveTitle.isNullOrBlank()) {
        NextPreviewCard("ท่าถัดไป", state.nextMoveTitle)
    }

    BigPrimaryButton("เสร็จรอบนี้", onClick = onFinishNow)
}

@Composable
private fun SideSwitchView(state: PlayerState.SideSwitchPrompt, onContinue: () -> Unit) {
    val t = telemetry
    TelemetryCard(accentBorder = t.amber, padding = PaddingValues(20.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "ครบ${state.finishedSide}แล้ว",
                color = t.accent,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            )
            if (state.finisherText.isNotBlank()) {
                Text(
                    state.finisherText,
                    color = t.amber,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
            }
            Text(
                if (state.nextSide != null) "ทำจบแล้วกดปุ่มเพื่อสลับไป${state.nextSide}"
                else "ทำจบแล้วกดปุ่มเพื่อเข้าช่วงพัก",
                color = t.muted,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
            )
        }
    }
    BigPrimaryButton(
        label = if (state.nextSide != null) "สลับไป${state.nextSide}" else "ไปช่วงพัก",
        onClick = onContinue,
    )
}

@Composable
private fun RestingView(
    state: PlayerState.Resting,
    onAdd15: () -> Unit,
    onSkip: () -> Unit,
) {
    val t = telemetry
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            if (state.isCardioRest) "พักวงจร • รอบ ${state.roundNumber}/${state.totalRounds}"
            else "พักระหว่างเซต",
            color = t.accent,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
        )
    }

    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
        CircularTelemetryTimer(
            fraction = state.remainingSec.toFloat() / state.totalSec.coerceAtLeast(1),
            timeText = formatClock(state.remainingSec.toLong()),
            subtitle = "หายใจลึกๆ",
            accent = t.accent,
        )
    }

    if (state.nextTitle.isNotBlank()) {
        NextPreviewCard("ท่าถัดไป • ${state.nextSubtitle}", state.nextTitle)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(BetaSpacing.sm),
    ) {
        Box(Modifier.weight(1f)) {
            BetaOutlinedButton("+15 วิ", onClick = onAdd15)
        }
        Box(Modifier.weight(1f)) {
            BigPrimaryButton("ข้าม", onClick = onSkip)
        }
    }
}

@Composable
private fun CompletedView(
    state: PlayerState.Completed,
    confettiTrigger: Int,
    onDone: () -> Unit,
) {
    val t = telemetry
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(vertical = 8.dp),
        ) {
            BetaMascot(
                mood = BetaMood.Happy,
                size = 156.dp,
                showMorphBackdrop = true,
                enableTapReaction = false,
            )
            Text(
                "ฝึกครบแล้ว เก่งมาก!",
                color = t.lime,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                textAlign = TextAlign.Center,
            )
            Text(
                "เวลารวม ${formatDurationSummary(state.totalElapsedSec)}",
                color = t.ink,
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            )
            if (state.cardioRoundsCompleted > 0) {
                Text(
                    "คาร์ดิโอวงจร ${state.cardioRoundsCompleted} รอบ",
                    color = t.accent,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        BetaMiniConfettiBurst(
            trigger = confettiTrigger,
            modifier = Modifier.size(260.dp),
        )
    }

    TelemetryCard(padding = PaddingValues(14.dp)) {
        Text(
            "ท่าที่ทำ (${state.completedExercises.size} ท่า • ${state.completedSetsCount} เซ็ต/รอบ)",
            color = t.muted,
            style = MaterialTheme.typography.labelMedium,
        )
        if (state.completedExercises.isEmpty()) {
            Text("บันทึกเซสชันเรียบร้อย", color = t.ink, style = MaterialTheme.typography.bodyMedium)
        } else {
            state.completedExercises.forEach { name ->
                Text("✓ $name", color = t.ink, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }

    BigPrimaryButton("กลับหน้าฝึก", onClick = onDone)
}

@Composable
private fun FeelCueCard(cue: String) {
    if (cue.isBlank()) return
    val t = telemetry
    Column(
        modifier =
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(BetaRadius.md))
                .background(t.surfaceRaised)
                .border(1.dp, t.borderSubtle, RoundedCornerShape(BetaRadius.md))
                .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text("จุดที่ควรรู้สึก", color = t.accent, style = MaterialTheme.typography.labelMedium)
        Text(cue, color = t.ink, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun NextPreviewCard(label: String, title: String) {
    val t = telemetry
    Row(
        modifier =
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(BetaRadius.sm))
                .background(t.surface)
                .border(1.dp, t.borderSubtle, RoundedCornerShape(BetaRadius.sm))
                .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = t.muted, style = MaterialTheme.typography.labelMedium)
        Text(
            title,
            color = t.ink,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 12.dp),
        )
    }
}

@Composable
private fun BigPrimaryButton(label: String, onClick: () -> Unit) {
    val t = telemetry
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 58.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = t.lime, contentColor = t.onLime),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        )
    }
}

private fun formatClock(seconds: Long): String {
    val safe = seconds.coerceAtLeast(0L)
    return "${(safe / 60).toString().padStart(2, '0')}:${(safe % 60).toString().padStart(2, '0')}"
}

private fun formatDurationSummary(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val mins = safe / 60
    val rem = safe % 60
    return if (mins > 0) "$mins นาที $rem วินาที" else "$rem วินาที"
}

private tailrec fun Context.findHostActivity(): Activity? =
    when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findHostActivity()
        else -> null
    }

@Suppress("DEPRECATION")
private fun Context.vibratePattern(strong: Boolean) {
    runCatching {
        val vibrator =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return
        if (!vibrator.hasVibrator()) return
        val effect =
            if (strong) {
                VibrationEffect.createWaveform(longArrayOf(0L, 120L, 80L, 180L), -1)
            } else {
                VibrationEffect.createOneShot(35L, 110)
            }
        vibrator.vibrate(effect)
    }
}
