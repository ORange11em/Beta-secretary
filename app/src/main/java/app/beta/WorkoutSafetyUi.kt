package app.beta

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.beta.ui.components.BetaMascot
import app.beta.ui.components.BetaMood
import app.beta.ui.components.BetaOutlinedButton
import app.beta.ui.theme.BetaRadius
import app.beta.ui.theme.BetaSpacing
import app.beta.ui.theme.BetaTouchTarget
import kotlinx.coroutines.delay
import kotlinx.serialization.json.JsonPrimitive

@Composable
fun SymptomCheckDialog(
    onSave: (selectedIds: Set<String>, evaluation: SymptomEvaluation) -> Unit,
    onDismiss: () -> Unit,
) {
    val t = telemetry
    var selected by remember { mutableStateOf(setOf<String>()) }
    val eval = remember(selected) { evaluateSymptoms(selected) }

    Dialog(
        onDismissRequest = onDismiss,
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
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "เช็กอาการ",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = t.ink,
                    )
                    GlassIconButton(onDismiss, "ปิดหน้าเช็กอาการ") {
                        Icon(Icons.Outlined.Close, null, modifier = Modifier.size(20.dp))
                    }
                }

                Text(
                    "เลือกอาการที่มีตอนนี้ เพื่อรับคำแนะนำและบันทึกลงประวัติ",
                    color = t.muted,
                    style = MaterialTheme.typography.bodyMedium,
                )

                val sections =
                    listOf(
                        "ปวดเมื่อยหลังฝึกปกติ" to SymptomSeverity.DOMS,
                        "อาการที่ควรหยุดฝึกวันนี้" to SymptomSeverity.STOP_TODAY,
                        "อาการเร่งด่วน" to SymptomSeverity.URGENT,
                    )
                sections.forEach { (title, sev) ->
                    val opts = workoutSymptomOptions.filter { it.severity == sev }
                    Text(
                        title,
                        color = if (sev == SymptomSeverity.URGENT) t.amber else t.muted,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        opts.forEach { opt ->
                            val isOn = opt.id in selected
                            val borderColor =
                                when {
                                    !isOn -> t.border
                                    sev == SymptomSeverity.URGENT -> t.amber
                                    sev == SymptomSeverity.STOP_TODAY -> t.accent
                                    else -> t.lime
                                }
                            val bgColor =
                                when {
                                    !isOn -> t.surface
                                    sev == SymptomSeverity.URGENT -> t.amberSoft
                                    sev == SymptomSeverity.STOP_TODAY -> t.accent.copy(alpha = 0.14f)
                                    else -> t.limeSoft
                                }
                            Row(
                                modifier =
                                    Modifier.fillMaxWidth()
                                        .heightIn(min = BetaTouchTarget.min)
                                        .clip(RoundedCornerShape(BetaRadius.sm))
                                        .background(bgColor)
                                        .border(1.dp, borderColor, RoundedCornerShape(BetaRadius.sm))
                                        .clickable {
                                            selected =
                                                if (isOn) selected - opt.id else selected + opt.id
                                        }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    opt.label,
                                    color = t.ink,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    if (isOn) "✓" else "",
                                    color = borderColor,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                        }
                    }
                }

                // Live triage result banner (shows Worried Beta mascot on STOP_TODAY / URGENT)
                if (selected.isNotEmpty()) {
                    val accent =
                        when (eval.severity) {
                            SymptomSeverity.URGENT -> t.amber
                            SymptomSeverity.STOP_TODAY -> t.amber
                            SymptomSeverity.DOMS -> t.lime
                            SymptomSeverity.NONE -> t.accent
                        }
                    TelemetryCard(
                        accentBorder = accent,
                        padding = PaddingValues(14.dp),
                    ) {
                        if (eval.showWorriedMascot) {
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                BetaMascot(
                                    mood = BetaMood.Worried,
                                    size = 112.dp,
                                    showMorphBackdrop = true,
                                    enableTapReaction = false,
                                )
                            }
                        }
                        Text(
                            eval.title,
                            color = accent,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                        Text(
                            eval.message,
                            color = t.ink,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }

                Button(
                    onClick = { onSave(selected, eval) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor =
                                if (eval.shouldStopToday) t.amber else t.lime,
                            contentColor =
                                if (eval.shouldStopToday) t.bg else t.onLime,
                        ),
                ) {
                    Text(
                        when {
                            eval.severity == SymptomSeverity.URGENT -> "บันทึกและหยุดฝึกทันที"
                            eval.shouldStopToday -> "บันทึกและเปลี่ยนวันนี้เป็นวันพัก"
                            else -> "บันทึกอาการ"
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
        }
    }
}

@Composable
fun SoleusPushupCard(
    d: Desk,
    b: Obj,
    dateKey: String,
    vibrateEnabled: Boolean,
) {
    val t = telemetry
    val context = LocalContext.current
    val day = b.day(dateKey)
    val soleusMins = day.number("soleusMinutes").toInt()
    val walkMins = day.number("postDinnerWalkMinutes").toInt()
    val progress = (soleusMins / 20f).coerceIn(0f, 1f)
    var activeMinutes by rememberSaveable { mutableStateOf<Int?>(null) }
    var reminderOpen by rememberSaveable { mutableStateOf(false) }

    val (lunchTime, lunchOn) = findSoleusAlarm(b, SOLEUS_LUNCH_ALARM_ID, "12:30")
    val (dinnerTime, dinnerOn) = findSoleusAlarm(b, SOLEUS_DINNER_ALARM_ID, "18:30")
    var lunchDraft by remember(lunchTime) { mutableStateOf(lunchTime) }
    var dinnerDraft by remember(dinnerTime) { mutableStateOf(dinnerTime) }

    TelemetryCard(padding = PaddingValues(14.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "ท่าระหว่างวัน • Soleus Pushup",
                    color = t.ink,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                    "ทำหลังมื้อเที่ยงและมื้อเย็น ครั้งละ 10–15 นาที (จังหวะ 1 ครั้ง/วินาที)",
                    color = t.muted,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Text(
                "$soleusMins / 20–30 นาที",
                color = if (soleusMins >= 20) t.lime else t.accent,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum",
                ),
            )
        }

        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
            color = if (soleusMins >= 20) t.lime else t.accent,
            trackColor = t.surfaceRaised,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(BetaSpacing.xs),
        ) {
            Box(Modifier.weight(1f)) {
                Action("เริ่ม 10 นาที") { activeMinutes = 10 }
            }
            Box(Modifier.weight(1f)) {
                BetaOutlinedButton("เริ่ม 15 นาที", onClick = { activeMinutes = 15 })
            }
        }

        // Optional post-dinner walk (exercise 8 variant)
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(BetaRadius.sm))
                    .background(t.surfaceRaised)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "ตัวเลือกเสริม: เดิน 10 นาทีหลังมื้อเย็น (ท่า 8)",
                    color = t.ink,
                    style = MaterialTheme.typography.bodySmall,
                )
                if (walkMins > 0) {
                    Text(
                        "บันทึกแล้ว $walkMins นาที",
                        color = t.lime,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
            Link("+10 นาที") {
                d.edit(
                    b,
                    "บันทึกเดินหลังมื้อเย็น 10 นาที",
                    b.editDay(
                        dateKey,
                        day.change("postDinnerWalkMinutes" to JsonPrimitive(walkMins + 10)),
                    ),
                )
            }
        }

        // Expandable lunch/dinner reminder controls backed by existing Reminders.sync alarms
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .heightIn(min = 42.dp)
                    .clickable { reminderOpen = !reminderOpen },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "เตือนหลังมื้อเที่ยง ($lunchTime) • เย็น ($dinnerTime)",
                color = t.muted,
                style = MaterialTheme.typography.bodySmall,
            )
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowDown,
                contentDescription = "ตั้งเวลาเตือนท่าระหว่างวัน",
                tint = t.muted,
                modifier = Modifier.size(18.dp),
            )
        }

        AnimatedVisibility(visible = reminderOpen) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MealReminderRow(
                    label = "หลังมื้อเที่ยง",
                    timeValue = lunchDraft,
                    enabled = lunchOn,
                    onTimeChange = { lunchDraft = it },
                    onSave = { on ->
                        runCatching {
                            val next = upsertSoleusAlarm(b, SOLEUS_LUNCH_ALARM_ID, lunchDraft.trim(), on)
                            d.edit(b, if (on) "ตั้งเตือนเที่ยง $lunchDraft" else "ปิดเตือนเที่ยงแล้ว", next)
                        }.onFailure {
                            d.status.value = "กรุณากรอกเวลาแบบ HH:mm เช่น 12:30"
                        }
                    },
                )
                MealReminderRow(
                    label = "หลังมื้อเย็น",
                    timeValue = dinnerDraft,
                    enabled = dinnerOn,
                    onTimeChange = { dinnerDraft = it },
                    onSave = { on ->
                        runCatching {
                            val next = upsertSoleusAlarm(b, SOLEUS_DINNER_ALARM_ID, dinnerDraft.trim(), on)
                            d.edit(b, if (on) "ตั้งเตือนเย็น $dinnerDraft" else "ปิดเตือนเย็นแล้ว", next)
                        }.onFailure {
                            d.status.value = "กรุณากรอกเวลาแบบ HH:mm เช่น 18:30"
                        }
                    },
                )
            }
        }
    }

    activeMinutes?.let { mins ->
        SoleusTimerDialog(
            targetMinutes = mins,
            vibrateEnabled = vibrateEnabled,
            context = context,
            onComplete = { loggedMins ->
                d.edit(
                    b,
                    "บันทึก Soleus Pushup $loggedMins นาทีแล้ว",
                    b.editDay(
                        dateKey,
                        day.change("soleusMinutes" to JsonPrimitive(soleusMins + loggedMins)),
                    ),
                )
                activeMinutes = null
            },
            onClose = { activeMinutes = null },
        )
    }
}

@Composable
private fun MealReminderRow(
    label: String,
    timeValue: String,
    enabled: Boolean,
    onTimeChange: (String) -> Unit,
    onSave: (Boolean) -> Unit,
) {
    val t = telemetry
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(label, color = t.ink, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(88.dp))
        OutlinedTextField(
            value = timeValue,
            onValueChange = onTimeChange,
            singleLine = true,
            modifier = Modifier.weight(1f),
            label = { Text("HH:mm") },
        )
        Switch(
            checked = enabled,
            onCheckedChange = onSave,
            modifier = Modifier.semantics { contentDescription = "เตือน$label" },
        )
    }
}

@Composable
private fun SoleusTimerDialog(
    targetMinutes: Int,
    vibrateEnabled: Boolean,
    context: Context,
    onComplete: (Int) -> Unit,
    onClose: () -> Unit,
) {
    val t = telemetry
    val haptic = LocalHapticFeedback.current
    val totalSec = targetMinutes * 60
    var remainingMs by remember(targetMinutes) { mutableLongStateOf(totalSec * 1000L) }
    var paused by remember { mutableStateOf(false) }
    var vibOn by remember { mutableStateOf(vibrateEnabled) }
    var lastBeat by remember { mutableIntStateOf(-1) }
    var beatUp by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val window = (context as? android.app.Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    LaunchedEffect(paused) {
        var last = SystemClock.elapsedRealtime()
        while (!paused && remainingMs > 0L) {
            delay(80L)
            val now = SystemClock.elapsedRealtime()
            val dt = (now - last).coerceAtLeast(0L)
            last = now
            remainingMs = (remainingMs - dt).coerceAtLeast(0L)
            val elapsedSec = ((totalSec * 1000L - remainingMs) / 1000L).toInt()
            if (elapsedSec != lastBeat) {
                lastBeat = elapsedSec
                beatUp = elapsedSec % 2 == 0
                if (vibOn) {
                    runCatching {
                        val v =
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                context.getSystemService(VibratorManager::class.java)?.defaultVibrator
                            } else {
                                @Suppress("DEPRECATION")
                                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                            }
                        v?.vibrate(VibrationEffect.createOneShot(25L, 90))
                    }
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
            }
        }
        if (remainingMs == 0L) {
            onComplete(targetMinutes)
        }
    }

    val pulseScale by animateFloatAsState(
        targetValue = if (beatUp && !paused) 1.12f else 0.94f,
        animationSpec = tween(durationMillis = 320),
        label = "soleusBeat",
    )

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(Modifier.fillMaxSize(), color = t.bg, contentColor = t.ink) {
            Column(
                modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Soleus Pushup • $targetMinutes นาที",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                    GlassIconButton(onClose, "ปิดตัวจับเวลา") {
                        Icon(Icons.Outlined.Close, null, modifier = Modifier.size(20.dp))
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    Box(
                        modifier =
                            Modifier.size(180.dp)
                                .scale(pulseScale)
                                .clip(CircleShape)
                                .background(if (beatUp) t.limeSoft else t.surfaceRaised)
                                .border(3.dp, if (beatUp) t.lime else t.accent, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                if (beatUp) "ยกส้น" else "ผ่อนลง",
                                color = if (beatUp) t.lime else t.accent,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            )
                            Text(
                                "1 ครั้ง/วิ",
                                color = t.muted,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }

                    val remSec = (remainingMs / 1000L).toInt()
                    Text(
                        "${(remSec / 60).toString().padStart(2, '0')}:${(remSec % 60).toString().padStart(2, '0')}",
                        color = t.ink,
                        fontSize = 64.sp,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum"),
                    )
                    Text(
                        "นั่งหลังตรง วางเท้าบนพื้น ยกส้นขึ้นลงเป็นจังหวะสม่ำเสมอ",
                        color = t.muted,
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("สั่นตามจังหวะ 1 ครั้ง/วิ", color = t.ink, style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = vibOn, onCheckedChange = { vibOn = it })
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(BetaSpacing.sm),
                    ) {
                        Box(Modifier.weight(1f)) {
                            BetaOutlinedButton(if (paused) "ทำต่อ" else "หยุดชั่วคราว", onClick = { paused = !paused })
                        }
                        Box(Modifier.weight(1f)) {
                            Action("จบและบันทึก") {
                                val doneMins = (((totalSec * 1000L - remainingMs) / 60000L).toInt()).coerceAtLeast(1)
                                onComplete(doneMins)
                            }
                        }
                    }
                }
            }
        }
    }
}
