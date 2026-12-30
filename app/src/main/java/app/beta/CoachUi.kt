package app.beta

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.*
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.beta.ui.components.BetaOutlinedButton
import app.beta.ui.motion.BetaAnimatedCheckmark
import app.beta.ui.motion.BetaMiniConfettiBurst
import app.beta.ui.motion.BetaMotionDuration
import app.beta.ui.motion.BetaMotionEasing
import app.beta.ui.motion.BetaMotionSpec
import app.beta.ui.motion.BetaTransitions
import app.beta.ui.motion.pressScale
import app.beta.ui.motion.betaSmoothContentSize
import app.beta.ui.theme.BetaRadius
import app.beta.ui.theme.BetaSpacing
import app.beta.ui.theme.BetaThemeTokens
import app.beta.ui.theme.BetaTouchTarget
import java.time.*
import kotlinx.coroutines.*
import kotlinx.serialization.json.*

@Composable
fun PreCheck(d: Desk, b: Obj, key: String) {
    val t = telemetry
    val reduceMotion = BetaThemeTokens.reduceMotion
    val day = b.day(key)
    val symptoms = day.obj("symptoms")
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        for ((id, name) in mapOf("migraine" to "ปวดศีรษะ", "rib" to "เจ็บซี่โครง")) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    name,
                    color = t.muted,
                    style = MaterialTheme.typography.labelMedium,
                )
                val labels =
                    mapOf(
                        "none" to "ไม่มี",
                        (if (id == "rib") "tight" else "mild") to "เล็กน้อย",
                        "yes" to "มีอาการ",
                    )
                val current = labels[symptoms.text(id)] ?: "ไม่มี"
                TelemetrySegmented(labels.values.toList(), current) { label ->
                    val updated =
                        symptoms.change(
                            id to JsonPrimitive(labels.entries.first { it.value == label }.key)
                        )
                    d.edit(b, "เช็กอาการแล้ว", b.editDay(key, day.change("symptoms" to updated)))
                }
            }
        }
        val flagged = listOf("migraine", "rib").any { symptoms.text(it) !in listOf("none", "") }
        AnimatedVisibility(
            visible = flagged,
            enter = BetaTransitions.panelEnter(reduceMotion),
            exit = BetaTransitions.panelExit(reduceMotion),
        ) {
            Column(
                modifier =
                    Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(t.amberSoft)
                        .border(1.dp, t.amber.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    "วันนี้พักก่อนได้นะคะ ถ้าอาการหนักหรือไม่ดีขึ้นควรปรึกษาบุคลากรทางการแพทย์",
                    color = t.ink,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Action("พักการฝึก") { d.setting("coach", "พัก") }
            }
        }
    }
}

@Composable
fun Program(
    d: Desk,
    b: Obj,
    key: String,
    level: String,
    slot: Int = 0,
    onOpenChat: () -> Unit = {},
    say: (String) -> Unit,
) {
    val t = telemetry
    val haptic = LocalHapticFeedback.current
    val day = b.day(key)
    val w = day.obj("workout")
    val date = LocalDate.parse(key)
    val program = routine(date, w)
    val sets =
        when (level) {
            "หนัก" -> 4
            "เบา" -> 2
            else -> 3
        }
    val rounds =
        when (level) {
            "หนัก" -> 7
            "เบา" -> 3
            else -> 5
        }
    val checks = w.obj("checks")
    val ids = setIds(program, sets)
    val doneCount = ids.count { checks.text(it) == "true" }
    val percent = if (ids.isEmpty()) 0 else (doneCount * 100) / ids.size
    var liveOpen by rememberSaveable { mutableStateOf(false) }
    var completeBurst by remember { mutableIntStateOf(0) }

    fun save(value: Obj, msg: String) =
        d.edit(b, msg, b.editDay(key, day.change("workout" to value)))

    fun toggleSet(id: String, move: Move) {
        val done = checks.text(id) != "true"
        val rest = if (done) move.rest else 0
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        if (done && doneCount + 1 == ids.size && ids.isNotEmpty()) {
            completeBurst += 1
        }
        save(
            w.change(
                "checks" to checks.change(id to JsonPrimitive(done)),
                "restUntil" to
                    JsonPrimitive(if (rest > 0) System.currentTimeMillis() + rest * 1000 else 0L),
            ),
            when {
                !done -> "แก้รายการแล้ว"
                rest > 0 -> "✓ พัก $rest วินาที"
                else -> "✓ ทำแล้วค่ะ"
            },
        )
    }

    val tomorrowProg =
        programs.getValue(
            routine(date.plusDays(1), b.day(date.plusDays(1).toString()).obj("workout"))
        )

    // Style B Beta Workout Hero Card + 100% completion mini confetti
    Box(Modifier.fillMaxWidth()) {
        BetaHeroCard(
            page = "workout",
            slot = slot,
            badge = "วันนี้ • ${programs.getValue(program)}",
            title =
                when (program) {
                    "strength" -> "ฝึกแรงต้าน $sets เซต"
                    "cardio" -> "คาร์ดิโอ $rounds รอบ"
                    else -> "วันพักฟื้นกล้ามเนื้อ"
                },
            subtitle = "พรุ่งนี้ • $tomorrowProg",
            actionLabel = "เริ่มโหมดฝึกสด",
            onAction = { liveOpen = true },
            onPortraitClick = onOpenChat,
            accentColor = if (doneCount == ids.size && ids.isNotEmpty()) t.lime else t.accent,
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TelemetryStat(
                    label = "PROGRESS",
                    value = "$percent",
                    unit = "%",
                    valueColor = if (percent == 100) t.lime else t.ink,
                    modifier = Modifier.weight(1f),
                )
                Box(Modifier.width(1.dp).height(34.dp).background(t.border))
                TelemetryStat(
                    label = "COMPLETED",
                    value = "$doneCount/${ids.size}",
                    modifier = Modifier.weight(1f),
                )
                Box(Modifier.width(1.dp).height(34.dp).background(t.border))
                TelemetryStat(
                    label = "LEVEL",
                    value = level,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        BetaMiniConfettiBurst(
            trigger = completeBurst,
            modifier = Modifier.matchParentSize(),
        )
    }

    // Program switcher card
    TelemetryCard(padding = PaddingValues(14.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "โปรแกรมวันนี้",
                color = t.muted,
                style = MaterialTheme.typography.labelSmall,
            )
            if (w.text("overrideProgramId").isNotBlank()) {
                Link("กลับไปตามตาราง") {
                    save(Obj(w - "overrideProgramId"), "ใช้ตารางประจำสัปดาห์แล้ว")
                }
            }
        }
        TelemetrySegmented(programs.values.toList(), programs[program] ?: "") { label ->
            save(
                w.change(
                    "overrideProgramId" to
                        JsonPrimitive(programs.entries.first { it.value == label }.key)
                ),
                "สลับเฉพาะวันนี้",
            )
        }
    }

    // Interactive Motorsport Session Track Map
    val trackMoves =
        when (program) {
            "strength" -> strength
            "cardio" -> postureMoves
            else -> restMoves
        }
    val trackCompleted =
        trackMoves.map { m ->
            val setList = ids.filter { it == m.id || it.startsWith(m.id + "-s") }
            setList.isNotEmpty() && setList.all { checks.text(it) == "true" }
        }
    val activeTrackIdx = trackCompleted.indexOfFirst { !it }.let { if (it < 0) trackMoves.lastIndex else it }
    WorkoutCircuitTrack(
        stations = trackMoves.map { it.title.substringBefore(" •") },
        completed = trackCompleted,
        activeIndex = activeTrackIdx,
    )

    if (program == "cardio") Circuit(w, rounds, ::save, say)

    val sections: List<Pair<String, List<Move>>> =
        when (program) {
            "strength" ->
                listOf(
                    "อบอุ่นร่างกาย" to warmups,
                    "ฝึกแรงต้าน • $sets เซตต่อท่า" to strength,
                    "ผ่อนคลายหลังฝึก" to stretches,
                )
            "cardio" -> listOf("ท่าปรับบุคลิกและแกนกลาง" to postureMoves)
            else -> listOf("รายการพักฟื้นวันนี้" to restMoves)
        }

    sections.forEach { (heading, group) ->
        SectionHeader(heading)
        group.forEachIndexed { idx, move ->
            val setList = ids.filter { it == move.id || it.startsWith(move.id + "-s") }
            val sectorCode =
                when {
                    move in strength -> "0${idx + 1}"
                    move in warmups -> "W${idx + 1}"
                    move in stretches -> "C${idx + 1}"
                    else -> "P${idx + 1}"
                }
            val isNewMove = move.id in setOf("ex-retraction", "ex-bridge-march", "pr-retraction", "pr-bridge-march")
            MoveCard(
                sectorCode = sectorCode,
                move = move,
                setIds = setList,
                checks = checks,
                highlightedBadge = if (isNewMove) "NEW" else null,
                onToggle = { id -> toggleSet(id, move) },
            )
        }
    }

    if (liveOpen) {
        val allMoves = sections.flatMap { it.second }
        LiveWorkoutSheet(
            programLabel = programs.getValue(program),
            moves = allMoves,
            ids = ids,
            checks = checks,
            restUntil = w.number("restUntil"),
            onToggleSet = ::toggleSet,
            onAdjustRest = { deltaMs ->
                val base = maxOf(System.currentTimeMillis(), w.number("restUntil"))
                val nextRest = if (deltaMs == 0L) 0L else base + deltaMs
                save(
                    w.change("restUntil" to JsonPrimitive(nextRest)),
                    if (nextRest == 0L) "พร้อมเริ่มเซตถัดไป" else "เพิ่มเวลาพักแล้ว",
                )
            },
            onClose = { liveOpen = false },
        )
    }
}

@Composable
fun SectionHeader(title: String) {
    val t = telemetry
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.width(3.dp).height(14.dp).clip(RoundedCornerShape(2.dp)).background(t.accent))
        Text(
            title,
            color = t.muted,
            style = MaterialTheme.typography.labelSmall,
        )
    }
}

@Composable
fun MoveCard(
    sectorCode: String,
    move: Move,
    setIds: List<String>,
    checks: Obj,
    highlightedBadge: String? = null,
    onToggle: (String) -> Unit,
) {
    val t = telemetry
    val reduceMotion = BetaThemeTokens.reduceMotion
    val haptic = LocalHapticFeedback.current
    val allDone = setIds.isNotEmpty() && setIds.all { checks.text(it) == "true" }
    var expanded by rememberSaveable(move.id) { mutableStateOf(false) }
    val hasRichDetails =
        move.help.isNotBlank() ||
            move.muscles.isNotBlank() ||
            move.tempo.isNotBlank() ||
            move.cue.isNotBlank() ||
            move.mistakes.isNotBlank() ||
            move.progression.isNotBlank()
    val arrowRotState =
        animateFloatAsState(
            targetValue = if (expanded) 180f else 0f,
            animationSpec = BetaMotionSpec.enterTween(reduceMotion, BetaMotionDuration.short),
            label = "moveArrow",
        )

    TelemetryCard(
        modifier = Modifier.betaSmoothContentSize(),
        accentBorder = if (allDone) t.lime.copy(alpha = 0.65f) else null,
        padding = PaddingValues(14.dp),
    ) {
        // Card header (tappable to expand telemetry details)
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .heightIn(min = BetaTouchTarget.min)
                    .clip(RoundedCornerShape(BetaRadius.sm))
                    .clickable(enabled = hasRichDetails) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        expanded = !expanded
                    },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier =
                    Modifier.size(36.dp)
                        .clip(RoundedCornerShape(BetaRadius.sm))
                        .background(if (allDone) t.limeSoft else t.surfaceRaised)
                        .border(
                            1.dp,
                            if (allDone) t.lime.copy(alpha = 0.6f) else t.border,
                            RoundedCornerShape(BetaRadius.sm),
                        ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    sectorCode,
                    color = if (allDone) t.lime else t.ink,
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        move.title,
                        color = t.ink,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (highlightedBadge != null) {
                        Text(
                            highlightedBadge,
                            color = t.onLime,
                            style = MaterialTheme.typography.labelSmall,
                            modifier =
                                Modifier.clip(RoundedCornerShape(6.dp))
                                    .background(t.lime)
                                    .padding(horizontal = 6.dp, vertical = 1.dp),
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (move.rest > 0) {
                        Text(
                            "พัก ${move.rest} วิ",
                            color = t.muted,
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        )
                    }
                    if (move.tempo.isNotBlank()) {
                        Text(
                            move.tempo.substringBefore(" ("),
                            color = t.muted,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            if (hasRichDetails) {
                Icon(
                    imageVector = Icons.Outlined.KeyboardArrowDown,
                    contentDescription = if (expanded) "ย่อรายละเอียดท่าฝึก" else "ขยายรายละเอียดท่าฝึก",
                    tint = t.muted,
                    modifier = Modifier.size(22.dp).graphicsLayer { rotationZ = arrowRotState.value },
                )
            }
        }

        // Expandable Exercise Details
        AnimatedVisibility(
            visible = expanded,
            enter = BetaTransitions.panelEnter(reduceMotion),
            exit = BetaTransitions.panelExit(reduceMotion),
        ) {
            Column(
                modifier =
                    Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(BetaRadius.sm))
                        .background(if (t.dark) t.bg.copy(alpha = 0.7f) else t.surfaceRaised)
                        .border(1.dp, t.borderSubtle, RoundedCornerShape(BetaRadius.sm))
                        .padding(BetaSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                if (move.help.isNotBlank()) DetailRow("วิธีทำ", move.help)
                if (move.muscles.isNotBlank()) DetailRow("กล้ามเนื้อ", move.muscles, t.lime)
                if (move.cue.isNotBlank()) DetailRow("จุดที่ควรรู้สึก", move.cue, BetaThemeTokens.semantic.accentText)
                if (move.mistakes.isNotBlank()) DetailRow("ระวัง", move.mistakes, t.amber)
                if (move.progression.isNotBlank()) DetailRow("ปรับระดับ", move.progression)
            }
        }

        // Tactile Set Completion Pills (>=48dp touch height + animated checkmark draw)
        @OptIn(ExperimentalLayoutApi::class)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(BetaSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(BetaSpacing.xs),
        ) {
            setIds.forEachIndexed { idx, id ->
                val done = checks.text(id) == "true"
                val setLabel = if (setIds.size == 1) "ทำแล้ว" else "เซต ${idx + 1}"
                val pillSrc = remember(id) { androidx.compose.foundation.interaction.MutableInteractionSource() }
                val bgState =
                    animateColorAsState(
                        targetValue = if (done) t.lime else t.surfaceRaised,
                        animationSpec = BetaMotionSpec.enterTween(reduceMotion, BetaMotionDuration.short),
                        label = "setBg",
                    )
                val fgState =
                    animateColorAsState(
                        targetValue = if (done) t.onLime else t.ink,
                        animationSpec = BetaMotionSpec.enterTween(reduceMotion, BetaMotionDuration.short),
                        label = "setFg",
                    )
                val setLabelStyle = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                Row(
                    modifier =
                        Modifier.heightIn(min = BetaTouchTarget.min)
                            .pressScale(pillSrc, 0.96f)
                            .clip(app.beta.ui.theme.BetaShapeTokens.chip)
                            .drawBehind {
                                val r = size.height / 2f
                                drawRoundRect(color = bgState.value, cornerRadius = CornerRadius(r, r))
                            }
                            .border(
                                1.dp,
                                if (done) t.lime else t.border,
                                app.beta.ui.theme.BetaShapeTokens.chip,
                            )
                            .clickable(
                                interactionSource = pillSrc,
                                indication = null,
                            ) { onToggle(id) }
                            .padding(horizontal = BetaSpacing.md, vertical = BetaSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (done) {
                        BetaAnimatedCheckmark(
                            checked = true,
                            size = 16.dp,
                            color = if (done) t.onLime else t.ink,
                            strokeWidth = 2.2.dp,
                        )
                    }
                    BasicText(
                        text = setLabel,
                        style = setLabelStyle,
                        color = { fgState.value },
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, body: String, accent: Color = telemetry.muted) {
    val t = telemetry
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            label,
            color = accent,
            style = MaterialTheme.typography.labelSmall,
        )
        Text(body, color = t.ink.copy(alpha = 0.92f), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun Circuit(w: Obj, goal: Int, save: (Obj, String) -> Unit, say: (String) -> Unit) {
    val t = telemetry
    val start = w.number("circuitStartedAt")
    val progress = w.number("circuitElapsed")
    val target = w.number("circuitTarget").toInt().takeIf { it > 0 } ?: goal
    var now by remember(start) { mutableLongStateOf(System.currentTimeMillis()) }
    val elapsed = progress + if (start > 0) (now - start).coerceAtLeast(0) else 0
    val stage = phase(elapsed, target)
    LaunchedEffect(start) {
        while (start > 0 && !stage.finished) {
            now = System.currentTimeMillis()
            if (phase(progress + now - start, target).finished) break
            delay(250)
        }
    }
    LaunchedEffect(stage.name, start) { if (start > 0) say(stage.name) }
    val recorded = w.number("cardioRounds")
    val isRest = stage.name == "พัก"
    val phaseFraction =
        when {
            stage.finished -> 1f
            start == 0L && progress == 0L -> 0f
            isRest -> (stage.left / 15f).coerceIn(0f, 1f)
            else -> (stage.left / 45f).coerceIn(0f, 1f)
        }

    TelemetryCard(accentBorder = if (start > 0) t.accent else null) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LiveBadge(
                label = if (start > 0) "LIVE • CARDIO" else "CARDIO CIRCUIT",
                active = start > 0,
                color = if (isRest) t.lime else t.accent,
            )
            Text(
                "บันทึกแล้ว $recorded รอบ",
                color = t.muted,
                style = MaterialTheme.typography.labelMedium,
            )
        }

        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            CircularTelemetryTimer(
                fraction = phaseFraction,
                timeText =
                    if (stage.finished) "DONE"
                    else "${(stage.left / 60).toString().padStart(2, '0')}:${(stage.left % 60).toString().padStart(2, '0')}",
                subtitle = "รอบที่ ${stage.rounds} / $target",
                accent = if (isRest || stage.finished) t.lime else t.accent,
            )
        }

        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                stage.name,
                color = t.ink,
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                "$target รอบ • ขยับ 45 วินาที พัก 15 วินาที",
                color = t.muted,
                style = MaterialTheme.typography.bodySmall,
            )
        }

        if (!stage.finished) {
            Action(
                if (start > 0) "หยุดชั่วคราว" else if (progress > 0) "ทำต่อ" else "เริ่มจับเวลา"
            ) {
                save(
                    w.change(
                        "circuitStartedAt" to
                            JsonPrimitive(if (start > 0) 0L else System.currentTimeMillis()),
                        "circuitElapsed" to JsonPrimitive(elapsed.coerceAtMost(target * 60000L)),
                        "circuitTarget" to JsonPrimitive(target),
                    ),
                    if (start > 0) "พักก่อนค่ะ" else "เริ่มแล้วค่ะ",
                )
            }
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (start > 0 || progress > 0) {
                Link("จบและเก็บ ${stage.rounds} รอบที่ครบ") {
                    save(
                        Obj(w - listOf("circuitStartedAt", "circuitElapsed", "circuitTarget"))
                            .change("cardioRounds" to JsonPrimitive(recorded + stage.rounds)),
                        "เก็บรอบแล้ว",
                    )
                }
            }
            Link("เพิ่มเอง 1 รอบ") {
                save(w.change("cardioRounds" to JsonPrimitive(recorded + 1)), "เพิ่มรอบแล้วค่ะ")
            }
        }
    }
}

@Composable
fun LiveWorkoutSheet(
    programLabel: String,
    moves: List<Move>,
    ids: List<String>,
    checks: Obj,
    restUntil: Long,
    onToggleSet: (String, Move) -> Unit,
    onAdjustRest: (Long) -> Unit,
    onClose: () -> Unit,
) {
    val t = telemetry
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    // Keep screen awake while live workout session is open
    DisposableEffect(context) {
        val window = context.findActivity()?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    var restLeft by remember(restUntil) { mutableLongStateOf(0L) }
    var restMax by remember(restUntil) { mutableLongStateOf(60L) }
    LaunchedEffect(restUntil) {
        val initial = ((restUntil - System.currentTimeMillis() + 999) / 1000).coerceAtLeast(0L)
        if (initial > 0) restMax = maxOf(initial, 1L)
        var prev = initial
        while (true) {
            val sec = ((restUntil - System.currentTimeMillis() + 999) / 1000).coerceAtLeast(0L)
            restLeft = sec
            if (prev > 0L && sec == 0L) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            prev = sec
            if (sec <= 0L) break
            delay(250)
        }
    }

    val nextSetId = ids.firstOrNull { checks.text(it) != "true" }
    val currentMove =
        if (nextSetId == null) null
        else moves.firstOrNull { nextSetId == it.id || nextSetId.startsWith(it.id + "-s") }
    val doneCount = ids.count { checks.text(it) == "true" }
    val currentMoveSets =
        if (currentMove == null) emptyList()
        else ids.filter { it == currentMove.id || it.startsWith(currentMove.id + "-s") }
    val currentSetNumber =
        if (nextSetId == null) 0 else (currentMoveSets.indexOf(nextSetId) + 1).coerceAtLeast(1)
    val nextMovePreview =
        currentMove?.let { cur ->
            val idx = moves.indexOf(cur)
            moves.getOrNull(idx + 1)
        }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = t.bg,
            contentColor = t.ink,
        ) {
            Column(
                modifier =
                    Modifier.fillMaxSize()
                        .safeDrawingPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LiveBadge("LIVE • $programLabel", active = true)
                    GlassIconButton(onClose, "ปิดโหมดฝึกสด") {
                        Icon(Icons.Outlined.Close, null, modifier = Modifier.size(20.dp))
                    }
                }

                // Session progress bar
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            "SESSION PROGRESS",
                            color = t.muted,
                            style = MaterialTheme.typography.labelSmall,
                        )
                        Text(
                            "$doneCount / ${ids.size}",
                            color = t.lime,
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        )
                    }
                    LinearProgressIndicator(
                        progress = { if (ids.isEmpty()) 1f else doneCount.toFloat() / ids.size },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
                        color = t.lime,
                        trackColor = t.surfaceRaised,
                    )
                }

                // Giant Telemetry Timer Ring + 100% completion confetti
                val reduceMotion = BetaThemeTokens.reduceMotion
                var liveBurst by remember { mutableIntStateOf(0) }
                LaunchedEffect(currentMove == null && ids.isNotEmpty()) {
                    if (currentMove == null && ids.isNotEmpty()) liveBurst += 1
                }
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    val isResting = restLeft > 0L
                    CircularTelemetryTimer(
                        fraction =
                            when {
                                isResting -> restLeft.toFloat() / restMax.toFloat()
                                currentMove == null -> 1f
                                else -> doneCount.toFloat() / ids.size.coerceAtLeast(1)
                            },
                        timeText =
                            when {
                                isResting -> "${(restLeft / 60).toString().padStart(2, '0')}:${(restLeft % 60).toString().padStart(2, '0')}"
                                currentMove == null -> "100%"
                                else -> "$currentSetNumber/${currentMoveSets.size}"
                            },
                        subtitle =
                            when {
                                isResting -> "พักระหว่างเซต"
                                currentMove == null -> "ฝึกครบทุกท่าแล้วค่ะ"
                                else -> "เซตปัจจุบัน"
                            },
                        accent = if (isResting) t.accent else t.lime,
                    )
                    BetaMiniConfettiBurst(
                        trigger = liveBurst,
                        modifier = Modifier.size(220.dp),
                    )
                }

                if (currentMove != null && nextSetId != null) {
                    AnimatedContent(
                        targetState = currentMove,
                        transitionSpec = {
                            BetaTransitions.sharedAxisXEnter(true, reduceMotion) togetherWith
                                BetaTransitions.sharedAxisXExit(true, reduceMotion)
                        },
                        label = "liveMoveSlide",
                    ) { moveNow ->
                        TelemetryCard(accentBorder = t.border) {
                            Text(
                                "CURRENT EXERCISE",
                                color = BetaThemeTokens.semantic.accentText,
                                style = MaterialTheme.typography.labelSmall,
                            )
                            Title(moveNow.title)
                            val hintText = moveNow.cue.ifBlank { moveNow.help }
                            if (hintText.isNotBlank()) {
                                Text(hintText, color = t.muted, style = MaterialTheme.typography.bodyMedium)
                            }
                            if (moveNow.tempo.isNotBlank()) {
                                Text(
                                    "จังหวะ • ${moveNow.tempo}",
                                    color = t.lime,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                        }
                    }

                    if (restLeft > 0L) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(BetaSpacing.sm),
                        ) {
                            Box(Modifier.weight(1f)) {
                                BetaOutlinedButton("+15 วินาที", onClick = { onAdjustRest(15000L) })
                            }
                            Box(Modifier.weight(1f)) {
                                Action("ข้ามพัก") { onAdjustRest(0L) }
                            }
                        }
                    } else {
                        Action("✓ จบเซตที่ $currentSetNumber") { onToggleSet(nextSetId, currentMove) }
                    }

                    if (nextMovePreview != null) {
                        Row(
                            modifier =
                                Modifier.fillMaxWidth()
                                    .clip(RoundedCornerShape(BetaRadius.sm))
                                    .background(t.surface)
                                    .border(1.dp, t.borderSubtle, RoundedCornerShape(BetaRadius.sm))
                                    .padding(horizontal = BetaSpacing.md, vertical = BetaSpacing.sm),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("ถัดไป", color = t.muted, style = MaterialTheme.typography.labelSmall)
                            Text(
                                nextMovePreview.title,
                                color = t.ink,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(start = BetaSpacing.sm),
                            )
                        }
                    }
                } else {
                    Action("กลับหน้าสรุปการฝึก") { onClose() }
                }
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? =
    when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

@Composable
fun MealSets(n: Obj, save: (Obj) -> Unit) {
    val t = telemetry
    val reduceMotion = BetaThemeTokens.reduceMotion
    val haptic = LocalHapticFeedback.current
    var open by rememberSaveable { mutableStateOf(false) }
    val arrowRotState =
        animateFloatAsState(
            targetValue = if (open) 180f else 0f,
            animationSpec = BetaMotionSpec.enterTween(reduceMotion, BetaMotionDuration.short),
            label = "mealSetArrow",
        )
    fun update(key: String, value: JsonElement) = save(n.change(key to value))
    @Composable
    fun options(key: String, labels: Map<String, String>) {
        Choices(labels.values.toList(), labels[n.text(key)] ?: "") { label ->
            val id = labels.entries.first { it.value == label }.key
            update(key, if (n.text(key) == id) JsonNull else JsonPrimitive(id))
        }
    }
    @Composable
    fun flags(key: String, labels: Map<String, String>) {
        val flags = n.obj(key)
        @OptIn(ExperimentalLayoutApi::class)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(BetaSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(BetaSpacing.xs),
        ) {
            labels.forEach { (id, name) ->
                val on = flags.text(id) == "true"
                val src = remember(id) { androidx.compose.foundation.interaction.MutableInteractionSource() }
                val bgState =
                    animateColorAsState(
                        targetValue = if (on) t.limeSoft else t.surfaceRaised,
                        animationSpec = BetaMotionSpec.enterTween(reduceMotion, BetaMotionDuration.short),
                        label = "mealFlagBg",
                    )
                Row(
                    modifier =
                        Modifier.heightIn(min = BetaTouchTarget.min)
                            .pressScale(src, 0.96f)
                            .clip(app.beta.ui.theme.BetaShapeTokens.chip)
                            .drawBehind {
                                val r = size.height / 2f
                                drawRoundRect(color = bgState.value, cornerRadius = CornerRadius(r, r))
                            }
                            .border(
                                1.dp,
                                if (on) t.lime.copy(alpha = 0.65f) else t.border,
                                app.beta.ui.theme.BetaShapeTokens.chip,
                            )
                            .clickable(interactionSource = src, indication = null) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                update(key, flags.change(id to JsonPrimitive(!on)))
                            }
                            .padding(horizontal = BetaSpacing.sm + 2.dp, vertical = BetaSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (on) {
                        BetaAnimatedCheckmark(
                            checked = true,
                            size = 16.dp,
                            color = t.lime,
                            strokeWidth = 2.2.dp,
                        )
                    } else {
                        Text("＋", color = t.muted, style = MaterialTheme.typography.labelMedium)
                    }
                    Text(
                        name,
                        color = if (on) t.lime else t.ink,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }
    }
    TelemetryCard(
        modifier = Modifier.betaSmoothContentSize(),
        padding = PaddingValues(14.dp),
    ) {
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .heightIn(min = BetaTouchTarget.min)
                    .clip(RoundedCornerShape(BetaRadius.sm))
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        open = !open
                    }
                    .padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                if (open) "ย่อชุดอาหาร" else "เลือกชุดมื้อกลางวันและเย็น",
                color = t.ink,
                style = MaterialTheme.typography.titleSmall,
            )
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowDown,
                contentDescription = if (open) "ย่อชุดอาหาร" else "ขยายชุดอาหาร",
                tint = t.muted,
                modifier = Modifier.size(22.dp).graphicsLayer { rotationZ = arrowRotState.value },
            )
        }
        AnimatedVisibility(
            visible = open,
            enter = BetaTransitions.panelEnter(reduceMotion),
            exit = BetaTransitions.panelExit(reduceMotion),
        ) {
            Column(
                modifier = Modifier.padding(top = 6.dp),
                verticalArrangement = Arrangement.spacedBy(BetaSpacing.sm),
            ) {
                Tag("มื้อกลางวัน • แตะอีกครั้งเพื่อเอาออก")
                options("noodle", noodles.mapValues { it.value.label })
                options("lunchStyle", mapOf("dry" to "แห้ง", "soup" to "น้ำ ไม่ดื่มซุป"))
                flags("lunchAddons", addOns.mapValues { it.value.label })
                flags("sodiumSaver", savers.mapValues { it.value.first })
                HorizontalDivider(color = t.borderSubtle)
                Tag("มื้อเย็น")
                options("dinnerSet", dinners.mapValues { it.value.label })
                val bloated = n.text("sodiumBloated") == "true"
                Link((if (bloated) "✓ " else "") + "รู้สึกบวมหลังอาหาร") {
                    update("sodiumBloated", JsonPrimitive(!bloated))
                }
                AnimatedVisibility(
                    visible = bloated,
                    enter = BetaTransitions.panelEnter(reduceMotion),
                    exit = BetaTransitions.panelExit(reduceMotion),
                ) {
                    flags(
                        "recovery",
                        mapOf(
                            "recWater" to "จิบน้ำ",
                            "recPotassium" to "กินผักผลไม้",
                            "recSteps" to "เดินเบา ๆ",
                        ),
                    )
                }
            }
        }
    }
}
