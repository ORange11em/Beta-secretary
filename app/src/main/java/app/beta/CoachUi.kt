package app.beta

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.view.WindowManager
import java.net.URLEncoder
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
        for ((id, name) in
            mapOf(
                "migraine" to "ปวดศีรษะ / ไมเกรน",
                "rib" to "เจ็บซี่โครง",
                "knee" to "แผล / เจ็บที่เข่า",
            )) {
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
        val flagged =
            listOf("migraine", "rib", "knee").any { symptoms.text(it) !in listOf("none", "") }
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
    noEquipment: Boolean = false,
    vibrateEnabled: Boolean = true,
    tickSoundEnabled: Boolean = false,
    programStartDate: String = "",
    lastDeloadStartDate: String = "",
    slot: Int = 0,
    onOpenChat: () -> Unit = {},
    say: (String) -> Unit,
) {
    val t = telemetry
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val trainingProgram = remember(context) { TrainingProgramStore.get(context) }
    val trainingLevel = TrainingLevel.fromLabel(level)

    val day = b.day(key)
    val w = day.obj("workout")
    val date = LocalDate.parse(key)
    val deloadStatus = computeDeloadStatus(date, programStartDate, lastDeloadStartDate)
    val deloadActive = deloadStatus.isActive
    val activeTags = activeSymptomTags(day.obj("symptoms"))

    val overrideType = w.text("overrideProgramId")
    val schedule = trainingProgram.scheduleFor(date, overrideType)
    val program = schedule.type
    val tomorrowSchedule =
        trainingProgram.scheduleFor(
            date.plusDays(1),
            b.day(date.plusDays(1).toString()).obj("workout").text("overrideProgramId"),
        )
    val duration = trainingProgram.estimateDuration(schedule, trainingLevel, noEquipment, deloadActive)

    val circuit = schedule.cardioCircuit
    val rounds =
        if (deloadActive) {
            3
        } else {
            when (trainingLevel) {
                TrainingLevel.REGRESSION -> 3
                TrainingLevel.NORMAL -> circuit?.roundsMin ?: 5
                TrainingLevel.PROGRESSION -> circuit?.roundsMax ?: 6
            }
        }

    val checks = w.obj("checks")
    val ids = trainingProgram.sessionCheckIds(schedule, trainingLevel, noEquipment, deloadActive)
    val doneCount = ids.count { checks.text(it) == "true" }
    val percent = if (ids.isEmpty()) 0 else (doneCount * 100) / ids.size
    var liveOpen by rememberSaveable { mutableStateOf(false) }
    var symptomCheckOpen by rememberSaveable { mutableStateOf(false) }
    var completeBurst by remember { mutableIntStateOf(0) }

    fun save(value: Obj, msg: String) =
        d.edit(b, msg, b.editDay(key, day.change("workout" to value)))

    fun handleSymptomSave(selectedIds: Set<String>, evaluation: SymptomEvaluation) {
        var nextDay = appendSymptomHistory(day, key, selectedIds, evaluation)
        if (evaluation.shouldStopToday) {
            val nextWorkout =
                nextDay.obj("workout").change("overrideProgramId" to JsonPrimitive("rest"))
            nextDay = nextDay.change("workout" to nextWorkout)
        }
        val msg =
            when (evaluation.severity) {
                SymptomSeverity.URGENT -> "บันทึกอาการเร่งด่วนแล้ว • หยุดฝึกทันทีและพบแพทย์"
                SymptomSeverity.STOP_TODAY -> "บันทึกอาการและเปลี่ยนวันนี้เป็นวันพักแล้ว"
                else -> "บันทึกอาการเรียบร้อย"
            }
        d.edit(b, msg, b.editDay(key, nextDay))
    }

    fun checkIdsFor(ex: Exercise): List<String> {
        val count =
            trainingProgram.resolveVolume(ex, trainingLevel, noEquipment, deloadActive)
                .interactiveSetCount
        return if (count <= 1) listOf(ex.id) else (1..count).map { "${ex.id}-s$it" }
    }

    fun toggleSet(id: String, restSec: Int) {
        val done = checks.text(id) != "true"
        val rest = if (done) restSec else 0
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        if (done && doneCount + 1 == ids.size && ids.isNotEmpty()) {
            completeBurst += 1
        }
        save(
            w.change(
                "checks" to checks.change(id to JsonPrimitive(done)),
                "restUntil" to
                    JsonPrimitive(if (rest > 0) System.currentTimeMillis() + rest * 1000L else 0L),
            ),
            when {
                !done -> "แก้รายการแล้ว"
                rest > 0 -> "✓ พัก $rest วินาที"
                else -> "✓ ทำแล้ว"
            },
        )
    }

    // Hero card driven by weeklySchedule in training_program.json
    Box(Modifier.fillMaxWidth()) {
        BetaHeroCard(
            page = "workout",
            slot = slot,
            badge = "วันนี้ • ${schedule.label}",
            title = schedule.groupTitle,
            subtitle = "ประมาณ ${duration.format()} • พรุ่งนี้ • ${tomorrowSchedule.label}",
            actionLabel = "เริ่มฝึก",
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
                    label = "DURATION",
                    value = duration.format().removeSuffix(" นาที"),
                    unit = "นาที",
                    modifier = Modifier.weight(1f),
                )
            }
        }
        BetaMiniConfettiBurst(
            trigger = completeBurst,
            modifier = Modifier.matchParentSize(),
        )
    }

    // Program switcher card (overrideProgramId)
    TelemetryCard(padding = PaddingValues(14.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "สลับแผนวันนี้",
                color = t.muted,
                style = MaterialTheme.typography.labelSmall,
            )
            if (overrideType.isNotBlank()) {
                Link("กลับไปตามตาราง") {
                    save(Obj(w - "overrideProgramId"), "ใช้ตารางประจำสัปดาห์แล้ว")
                }
            }
        }
        TelemetrySegmented(programs.values.toList(), programs[program] ?: schedule.label) { label ->
            save(
                w.change(
                    "overrideProgramId" to
                        JsonPrimitive(programs.entries.first { it.value == label }.key)
                ),
                "สลับเฉพาะวันนี้",
            )
        }
        if (schedule.warmup.description.isNotBlank()) {
            Text(
                "วอร์มอัพ (${formatRange(schedule.warmup.minutesMin, schedule.warmup.minutesMax)} นาที): ${schedule.warmup.description}",
                color = t.muted,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }

    // Spot-reduction myth card from JSON overview
    SpotReductionCard(trainingProgram.spotReductionNote)

    // Symptom Check button directly on workout screen
    BetaOutlinedButton(
        label = "เช็กอาการ",
        onClick = { symptomCheckOpen = true },
    )

    // Deload week status banner (suggests at 4 weeks, warns strongly at 6 weeks, active badge for 7 days)
    DeloadStatusCard(
        status = deloadStatus,
        onStartDeload = {
            d.setting("lastDeloadStartDate", key)
            d.status.value = "เริ่มสัปดาห์พัก 7 วันแล้ว (เวท 2 เซ็ต • คาร์ดิโอ 3 รอบ)"
        },
        onEndDeloadEarly = {
            d.setting("lastDeloadStartDate", date.minusDays(7).toString())
            d.status.value = "กลับสู่ตารางปกติและเริ่มนับสัปดาห์ใหม่แล้ว"
        },
    )

    // Session Track Map for today's exercises
    val todayMainExercises =
        (schedule.mainIds + schedule.cooldownIds)
            .distinct()
            .mapNotNull { trainingProgram.exercise(it) }
    if (todayMainExercises.isNotEmpty()) {
        val trackCompleted =
            todayMainExercises.map { ex ->
                val setList = checkIdsFor(ex)
                setList.isNotEmpty() && setList.all { checks.text(it) == "true" }
            }
        val activeTrackIdx =
            trackCompleted.indexOfFirst { !it }.let { if (it < 0) todayMainExercises.lastIndex else it }
        WorkoutCircuitTrack(
            stations = todayMainExercises.map { it.nameTh },
            completed = trackCompleted,
            activeIndex = activeTrackIdx,
        )
    }

    if (program == "cardio" && circuit != null) {
        val circuitNames =
            circuit.moveIds.mapNotNull { trainingProgram.exercise(it)?.nameTh }.ifEmpty { intervals }
        Circuit(
            w = w,
            goal = rounds,
            save = ::save,
            say = say,
            workSec = circuit.workSeconds,
            restSec = circuit.restSeconds,
            moveNames = circuitNames,
        )
    }

    // 3 exercise groups from training_program.json (today's group highlighted first)
    val strengthGroup =
        Triple(
            "วันเวทปั้นก้น",
            trainingProgram.categoryDescriptions["เวท"].orEmpty(),
            trainingProgram.groupStrength(),
        )
    val cardioGroup =
        Triple(
            "วันคาร์ดิโอไร้เสียง",
            trainingProgram.categoryDescriptions["คาร์ดิโอ"].orEmpty(),
            trainingProgram.groupCardio(),
        )
    val dailyStretchGroup =
        Triple(
            "ท่าระหว่างวันกับยืดเหยียด",
            listOfNotNull(
                    trainingProgram.categoryDescriptions["ระหว่างวัน"],
                    trainingProgram.categoryDescriptions["ยืดเหยียด"],
                )
                .joinToString(" • "),
            trainingProgram.groupDailyAndStretch(),
        )
    val orderedGroups =
        when (program) {
            "cardio" -> listOf(cardioGroup, strengthGroup, dailyStretchGroup)
            "rest" -> listOf(dailyStretchGroup, strengthGroup, cardioGroup)
            else -> listOf(strengthGroup, cardioGroup, dailyStretchGroup)
        }

    orderedGroups.forEachIndexed { groupIdx, (heading, desc, exercises) ->
        SectionHeader(if (groupIdx == 0) "$heading • ตามตารางวันนี้" else heading)
        if (desc.isNotBlank()) {
            Text(
                desc,
                color = t.muted,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 2.dp),
            )
        }
        exercises.forEach { ex ->
            val resolved = trainingProgram.resolveVolume(ex, trainingLevel, noEquipment, deloadActive)
            val matchedCautions = matchingCautions(ex, trainingLevel, activeTags)
            val setList = checkIdsFor(ex)
            TrainingExerciseCard(
                exercise = ex,
                resolved = resolved,
                activeCautions = matchedCautions,
                setIds = setList,
                checks = checks,
                onToggle = { id -> toggleSet(id, resolved.restSecMax ?: 0) },
                onOpenVideo = { url -> openYouTubeUrl(context, url) },
                onSearchVideo = { keyword -> openYouTubeSearch(context, keyword) },
            )
        }
    }

    // Deload overview card
    DeloadRuleCard(trainingProgram.deload)

    // Backward-compatible workout history (resolves both legacy and new exercise IDs)
    RecentWorkoutHistoryCard(b = b, endDate = date, program = trainingProgram)

    if (symptomCheckOpen) {
        SymptomCheckDialog(
            onSave = { selectedIds, evaluation ->
                symptomCheckOpen = false
                handleSymptomSave(selectedIds, evaluation)
            },
            onDismiss = { symptomCheckOpen = false },
        )
    }

    if (liveOpen) {
        WorkoutPlayerDialog(
            program = trainingProgram,
            schedule = schedule,
            level = trainingLevel,
            noEquipment = noEquipment,
            deloadActive = deloadActive,
            vibrateEnabled = vibrateEnabled,
            tickSoundEnabled = tickSoundEnabled,
            onCheckSymptoms = ::handleSymptomSave,
            onSaveProgress = { doneIds, cardioRounds, durationSec, finished ->
                val updatedChecks =
                    doneIds.fold(checks) { acc, cid -> acc.change(cid to JsonPrimitive(true)) }
                val prevRounds = w.number("cardioRounds")
                val nextRounds = maxOf(prevRounds, cardioRounds.toLong())
                val nextWorkout =
                    w.change(
                        "checks" to updatedChecks,
                        "cardioRounds" to JsonPrimitive(nextRounds),
                        "lastSessionDurationSec" to JsonPrimitive(durationSec.toLong()),
                        "lastSessionProgramType" to JsonPrimitive(schedule.type),
                        "restUntil" to JsonPrimitive(0L),
                    )
                save(
                    nextWorkout,
                    if (finished) "บันทึกเซสชันการฝึกแล้ว" else "บันทึกความคืบหน้าที่ทำแล้ว",
                )
            },
            onClose = { liveOpen = false },
        )
    }
}

private fun openYouTubeUrl(context: Context, url: String) {
    val uri = Uri.parse(url)
    val ytIntent = Intent(Intent.ACTION_VIEW, uri).setPackage("com.google.android.youtube")
    try {
        context.startActivity(ytIntent)
    } catch (_: ActivityNotFoundException) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
    }
}

private fun openYouTubeSearch(context: Context, keyword: String) {
    val encoded = URLEncoder.encode(keyword, Charsets.UTF_8.name())
    openYouTubeUrl(context, "https://www.youtube.com/results?search_query=$encoded")
}

@Composable
private fun SpotReductionCard(note: SpotReductionNote) {
    val t = telemetry
    TelemetryCard(
        accentBorder = t.amber.copy(alpha = 0.45f),
        padding = PaddingValues(14.dp),
    ) {
        Text(
            note.title,
            color = t.amber,
            style = MaterialTheme.typography.titleSmall,
        )
        Text(
            note.summary,
            color = t.ink,
            style = MaterialTheme.typography.bodyMedium,
        )
        note.details.forEach { bullet ->
            Text(
                "• $bullet",
                color = t.muted,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun DeloadStatusCard(
    status: DeloadStatus,
    onStartDeload: () -> Unit,
    onEndDeloadEarly: () -> Unit,
) {
    val t = telemetry
    val accent =
        when {
            status.isActive -> t.lime
            status.urgentDeload -> t.amber
            status.suggestDeload -> t.accent
            else -> t.border
        }
    TelemetryCard(
        accentBorder = if (status.isActive || status.suggestDeload || status.urgentDeload) accent else null,
        padding = PaddingValues(14.dp),
    ) {
        when {
            status.isActive -> {
                Text(
                    "อยู่ในสัปดาห์พัก (Deload) • วันที่ ${status.dayOfDeload}/7",
                    color = t.lime,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                    "วันเวททุกท่าเหลือ 2 เซ็ต • วันคาร์ดิโอเหลือ 3 รอบ • ท่ายืดและท่าระหว่างวันเหมือนเดิม ครบ 7 วันจะกลับสู่ปกติอัตโนมัติ",
                    color = t.ink,
                    style = MaterialTheme.typography.bodySmall,
                )
                Link("จบสัปดาห์พักก่อนกำหนด") { onEndDeloadEarly() }
            }
            status.urgentDeload -> {
                Text(
                    "ครบ ${status.weeksSinceReset} สัปดาห์แล้ว • แนะนำให้เริ่มสัปดาห์พัก",
                    color = t.amber,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                    "ฝึกต่อเนื่องครบ 6 สัปดาห์แล้ว พักฟื้น 7 วันเพื่อลดอาการล้าสะสมและช่วยให้ฝึกต่อได้ยาวขึ้น",
                    color = t.ink,
                    style = MaterialTheme.typography.bodySmall,
                )
                Action("รู้สึกล้าสะสม เริ่มสัปดาห์พักเลย") { onStartDeload() }
            }
            status.suggestDeload -> {
                Text(
                    "ครบ ${status.weeksSinceReset} สัปดาห์แล้ว • ชวนพักสัปดาห์หน้าหรือสัปดาห์นี้",
                    color = t.accent,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                    "คุณสามารถเริ่มสัปดาห์พัก 7 วัน (เวท 2 เซ็ต • คาร์ดิโอ 3 รอบ) เพื่อฟื้นฟูร่างกายได้",
                    color = t.muted,
                    style = MaterialTheme.typography.bodySmall,
                )
                BetaOutlinedButton("รู้สึกล้าสะสม เริ่มสัปดาห์พักเลย", onClick = onStartDeload)
            }
            else -> {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "สัปดาห์ฝึกที่ ${status.weeksSinceReset + 1} (แนะนำพักทุก 4–6 สัปดาห์)",
                        color = t.muted,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                BetaOutlinedButton("รู้สึกล้าสะสม เริ่มสัปดาห์พักเลย", onClick = onStartDeload)
            }
        }
    }
}

@Composable
private fun DeloadRuleCard(deload: DeloadRule) {
    val t = telemetry
    val reduceMotion = BetaThemeTokens.reduceMotion
    var expanded by rememberSaveable { mutableStateOf(false) }
    val arrowRotState =
        animateFloatAsState(
            targetValue = if (expanded) 180f else 0f,
            animationSpec = BetaMotionSpec.enterTween(reduceMotion, BetaMotionDuration.short),
            label = "deloadArrow",
        )
    TelemetryCard(
        modifier = Modifier.betaSmoothContentSize(),
        padding = PaddingValues(14.dp),
    ) {
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .heightIn(min = BetaTouchTarget.min)
                    .clip(RoundedCornerShape(BetaRadius.sm))
                    .clickable { expanded = !expanded },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(deload.title, color = t.ink, style = MaterialTheme.typography.titleSmall)
                Text(
                    "ทุก ${formatRange(deload.everyWeeksMin, deload.everyWeeksMax)} สัปดาห์ • ลดเซ็ต ${formatRange(deload.setReductionPercentMin, deload.setReductionPercentMax)}%",
                    color = t.muted,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowDown,
                contentDescription = if (expanded) "ย่อกติกาสัปดาห์พัก" else "ขยายกติกาสัปดาห์พัก",
                tint = t.muted,
                modifier = Modifier.size(22.dp).graphicsLayer { rotationZ = arrowRotState.value },
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = BetaTransitions.panelEnter(reduceMotion),
            exit = BetaTransitions.panelExit(reduceMotion),
        ) {
            Column(
                modifier = Modifier.padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(deload.effortNote, color = t.ink, style = MaterialTheme.typography.bodyMedium)
                deload.rules.forEach { rule ->
                    Text("• $rule", color = t.muted, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun RecentWorkoutHistoryCard(b: Obj, endDate: LocalDate, program: TrainingProgram) {
    val t = telemetry
    val recentEntries =
        remember(b, endDate) {
            (0L..13L).mapNotNull { offset ->
                val dateKey = endDate.minusDays(offset).toString()
                val w = b.day(dateKey).obj("workout")
                val doneIds =
                    w.obj("checks")
                        .entries
                        .filter { it.value == JsonPrimitive(true) }
                        .map { it.key }
                val cardioRounds = w.number("cardioRounds")
                if (doneIds.isEmpty() && cardioRounds == 0L) null
                else Triple(endDate.minusDays(offset), doneIds, cardioRounds)
            }
        }
    if (recentEntries.isEmpty()) return

    var expanded by rememberSaveable { mutableStateOf(false) }
    TelemetryCard(
        modifier = Modifier.betaSmoothContentSize(),
        padding = PaddingValues(14.dp),
    ) {
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .heightIn(min = BetaTouchTarget.min)
                    .clickable { expanded = !expanded },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "ประวัติการฝึกที่ผ่านมา",
                    color = t.ink,
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    "พบ ${recentEntries.size} วันที่มีบันทึกในช่วง 14 วันล่าสุด",
                    color = t.muted,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowDown,
                contentDescription = if (expanded) "ย่อประวัติการฝึก" else "ขยายประวัติการฝึก",
                tint = t.muted,
            )
        }
        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier.padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                recentEntries.forEach { (date, doneIds, rounds) ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            thaiDate(date),
                            color = t.lime,
                            style = MaterialTheme.typography.labelMedium,
                        )
                        if (rounds > 0L) {
                            Text(
                                "• คาร์ดิโอ $rounds รอบ",
                                color = t.ink,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        doneIds.map { program.resolveCheckTitle(it) }.distinct().forEach { title ->
                            Text(
                                "• $title",
                                color = t.muted,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TrainingExerciseCard(
    exercise: Exercise,
    resolved: ResolvedVolume,
    activeCautions: List<ExerciseCaution> = emptyList(),
    setIds: List<String>,
    checks: Obj,
    onToggle: (String) -> Unit,
    onOpenVideo: (String) -> Unit,
    onSearchVideo: (String) -> Unit,
) {
    val t = telemetry
    val reduceMotion = BetaThemeTokens.reduceMotion
    val haptic = LocalHapticFeedback.current
    val allDone = setIds.isNotEmpty() && setIds.all { checks.text(it) == "true" }
    var expanded by rememberSaveable(exercise.id) { mutableStateOf(false) }
    val arrowRotState =
        animateFloatAsState(
            targetValue = if (expanded) 180f else 0f,
            animationSpec = BetaMotionSpec.enterTween(reduceMotion, BetaMotionDuration.short),
            label = "trainingArrow",
        )
    val badgeCode = exercise.order.toString().padStart(2, '0')
    val tempoText = formatTempo(resolved.tempo)

    TelemetryCard(
        modifier = Modifier.betaSmoothContentSize(),
        accentBorder = if (allDone) t.lime.copy(alpha = 0.65f) else null,
        padding = PaddingValues(14.dp),
    ) {
        // Collapsed card header
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .heightIn(min = BetaTouchTarget.min)
                    .clip(RoundedCornerShape(BetaRadius.sm))
                    .clickable {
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
                    badgeCode,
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
                        exercise.nameTh,
                        color = t.ink,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (resolved.variantLabel != "ปกติ") {
                        Text(
                            resolved.variantLabel,
                            color = t.onLime,
                            style = MaterialTheme.typography.labelSmall,
                            modifier =
                                Modifier.clip(RoundedCornerShape(6.dp))
                                    .background(t.lime)
                                    .padding(horizontal = 6.dp, vertical = 1.dp),
                        )
                    }
                }
                Text(
                    exercise.nameEn,
                    color = t.muted,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    buildString {
                        append(resolved.formatTarget())
                        append(" • ")
                        append(formatRest(resolved.restSecMin, resolved.restSecMax))
                    },
                    color = t.accent,
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                )
                Text(
                    "อุปกรณ์: ${resolved.equipment.joinToString(", ")}",
                    color = t.muted,
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    "กล้ามเนื้อ: ${exercise.primaryMuscles.joinToString(", ")}",
                    color = t.muted,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowDown,
                contentDescription = if (expanded) "ย่อรายละเอียดท่าฝึก" else "ขยายรายละเอียดท่าฝึก",
                tint = t.muted,
                modifier = Modifier.size(22.dp).graphicsLayer { rotationZ = arrowRotState.value },
            )
        }

        // Caution warning banners matched to active symptom/injury tags (knee / rib / migraine)
        if (activeCautions.isNotEmpty()) {
            Column(
                modifier =
                    Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(BetaRadius.sm))
                        .background(t.amberSoft)
                        .border(1.dp, t.amber.copy(alpha = 0.65f), RoundedCornerShape(BetaRadius.sm))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                activeCautions.forEach { c ->
                    Text(
                        "${c.label}: ${c.message}",
                        color = t.ink,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    )
                }
            }
        }

        // Expanded details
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
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (exercise.secondaryMuscles.isNotEmpty()) {
                    DetailRow("กล้ามเนื้อรอง", exercise.secondaryMuscles.joinToString(" • "))
                }
                DetailRow(
                    "วิธีทำทีละขั้น",
                    exercise.steps.mapIndexed { i, step -> "${i + 1}. $step" }.joinToString("\n"),
                )
                DetailRow("จุดที่ควรรู้สึก", exercise.feelTarget, BetaThemeTokens.semantic.accentText)
                DetailRow(
                    "ข้อผิดพลาดที่พบบ่อย",
                    exercise.commonMistakes.joinToString("\n") { "• $it" },
                    t.amber,
                )
                if (tempoText.isNotBlank()) DetailRow("Tempo", tempoText, t.lime)
                exercise.volume.speed?.let { DetailRow("ความเร็ว", it) }
                exercise.volume.finisher?.let { DetailRow("เทคนิคท้ายเซ็ต", it) }
                exercise.volume.asymmetricSides?.let { asym ->
                    val sidesText =
                        asym.sides.joinToString(" • ") { s ->
                            "ข้าง${s.side}: ${formatRange(s.setsMin, s.setsMax)} รอบ"
                        }
                    DetailRow("จำนวนรอบแยกข้าง", "$sidesText (${asym.note})")
                }
                if (exercise.cautions.isNotEmpty()) {
                    DetailRow(
                        "คำเตือนรายท่า",
                        exercise.cautions.joinToString("\n") { "• ${it.label}: ${it.message}" },
                        t.amber,
                    )
                }
                exercise.volume.safetyNote?.let { DetailRow("ข้อควรระวัง", it, t.amber) }
                DetailRow("ความถี่", exercise.volume.frequency)
                exercise.variations.regression?.let { reg ->
                    val numHint = formatVariationNumbers(reg)
                    DetailRow(
                        "แบบง่าย (Regression)",
                        if (numHint.isBlank()) reg.description else "${reg.description}\n($numHint)",
                    )
                }
                exercise.variations.progression?.let { prog ->
                    val numHint = formatVariationNumbers(prog)
                    DetailRow(
                        "แบบยาก (Progression)",
                        if (numHint.isBlank()) prog.description else "${prog.description}\n($numHint)",
                    )
                }
                exercise.variations.noEquipment?.let { noEq ->
                    val numHint = formatVariationNumbers(noEq)
                    DetailRow(
                        "แบบไม่มีอุปกรณ์",
                        if (numHint.isBlank()) noEq.description else "${noEq.description}\n($numHint)",
                    )
                }
            }
        }

        // Video & YouTube Search buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(BetaSpacing.xs),
        ) {
            if (exercise.videos.isNotEmpty()) {
                Box(Modifier.weight(1f)) {
                    BetaOutlinedButton("ดูคลิป", onClick = { onOpenVideo(exercise.videos.first().url) })
                }
            }
            val searchKeyword =
                exercise.searchKeywords.firstOrNull().orEmpty().ifBlank { exercise.nameEn }
            Box(Modifier.weight(1f)) {
                BetaOutlinedButton("ค้นหาคลิปอื่น", onClick = { onSearchVideo(searchKeyword) })
            }
        }

        // Checkable set pills
        @OptIn(ExperimentalLayoutApi::class)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(BetaSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(BetaSpacing.xs),
        ) {
            setIds.forEachIndexed { idx, id ->
                val done = checks.text(id) == "true"
                val setLabel = if (setIds.size == 1) "ทำแล้ว" else "เซต ${idx + 1}"
                val pillSrc =
                    remember(id) {
                        androidx.compose.foundation.interaction.MutableInteractionSource()
                    }
                val bgState =
                    animateColorAsState(
                        targetValue = if (done) t.lime else t.surfaceRaised,
                        animationSpec =
                            BetaMotionSpec.enterTween(reduceMotion, BetaMotionDuration.short),
                        label = "trSetBg",
                    )
                val fgState =
                    animateColorAsState(
                        targetValue = if (done) t.onLime else t.ink,
                        animationSpec =
                            BetaMotionSpec.enterTween(reduceMotion, BetaMotionDuration.short),
                        label = "trSetFg",
                    )
                val setLabelStyle =
                    MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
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
                            .clickable(interactionSource = pillSrc, indication = null) {
                                onToggle(id)
                            }
                            .padding(horizontal = BetaSpacing.md, vertical = BetaSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (done) {
                        BetaAnimatedCheckmark(
                            checked = true,
                            size = 16.dp,
                            color = t.onLime,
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

private fun formatVariationNumbers(v: ExerciseVariation): String {
    val parts = mutableListOf<String>()
    if (v.setsMin != null && v.setsMax != null) {
        parts += "${formatRange(v.setsMin, v.setsMax)} เซ็ต"
    }
    if (v.amountMin != null && v.amountMax != null) {
        parts += "${formatRange(v.amountMin, v.amountMax)} ครั้ง/วิ"
    }
    if (v.restSecMin != null && v.restSecMax != null) {
        parts += "พัก ${formatRange(v.restSecMin, v.restSecMax)} วิ"
    }
    if (!v.tempo.isNullOrEmpty()) {
        parts += "tempo: ${formatTempo(v.tempo)}"
    }
    return parts.joinToString(" • ")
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
fun Circuit(
    w: Obj,
    goal: Int,
    save: (Obj, String) -> Unit,
    say: (String) -> Unit,
    workSec: Int = 45,
    restSec: Int = 15,
    moveNames: List<String> = intervals,
) {
    val t = telemetry
    val start = w.number("circuitStartedAt")
    val progress = w.number("circuitElapsed")
    val target = w.number("circuitTarget").toInt().takeIf { it > 0 } ?: goal
    var now by remember(start) { mutableLongStateOf(System.currentTimeMillis()) }
    val elapsed = progress + if (start > 0) (now - start).coerceAtLeast(0) else 0
    val stage = phase(elapsed, target, workSec, restSec, moveNames)
    LaunchedEffect(start) {
        while (start > 0 && !stage.finished) {
            now = System.currentTimeMillis()
            if (phase(progress + now - start, target, workSec, restSec, moveNames).finished) break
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
            isRest -> (stage.left / restSec.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
            else -> (stage.left / workSec.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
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
                "$target รอบ • ขยับ $workSec วินาที พัก $restSec วินาที",
                color = t.muted,
                style = MaterialTheme.typography.bodySmall,
            )
        }

        if (!stage.finished) {
            val cycleMs = (workSec + restSec) * 1000L
            Action(
                if (start > 0) "หยุดชั่วคราว" else if (progress > 0) "ทำต่อ" else "เริ่มจับเวลา"
            ) {
                save(
                    w.change(
                        "circuitStartedAt" to
                            JsonPrimitive(if (start > 0) 0L else System.currentTimeMillis()),
                        "circuitElapsed" to JsonPrimitive(elapsed.coerceAtMost(target * cycleMs)),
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
