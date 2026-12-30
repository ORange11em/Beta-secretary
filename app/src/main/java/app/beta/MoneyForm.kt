package app.beta

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.*
import app.beta.ui.components.BetaMorphingSubmitButton
import app.beta.ui.components.BetaTextField
import app.beta.ui.components.MorphButtonPhase
import app.beta.ui.motion.BetaMotionDuration
import app.beta.ui.motion.BetaMotionSpec
import app.beta.ui.motion.BetaTransitions
import app.beta.ui.motion.betaSmoothContentSize
import app.beta.ui.theme.BetaRadius
import app.beta.ui.theme.BetaSpacing
import app.beta.ui.theme.BetaThemeTokens
import app.beta.ui.theme.BetaTouchTarget
import java.time.*
import kotlinx.coroutines.*
import kotlinx.serialization.json.*

fun transaction(book: Obj, original: Obj?, values: Obj): Proposal {
    val row =
        Obj((original ?: empty) + values)
            .change(
                "id" to (original?.get("id") ?: JsonPrimitive(opId())),
                "createdAt" to
                    (original?.get("createdAt") ?: JsonPrimitive(System.currentTimeMillis())),
            )
    val next = book.upsert("financeEntries", row)
    validate(next)
    val duplicate =
        book.rows("financeEntries").any { e ->
            e.text("id") != row.text("id") &&
                ((row.text("reference").isNotBlank() &&
                    e.text("reference") == row.text("reference")) ||
                    listOf("amount", "type", "date", "note").all { row.text(it) == e.text(it) })
        }
    val label = if (row.text("type") == "income") "รับ" else "จ่าย"
    val before = if (original != null) "แก้จาก ${money(original.number("amount"))} บาท → " else ""
    val warning = if (duplicate) "\nพบรายการคล้ายกัน โปรดตรวจว่าซ้ำหรือไม่" else ""
    return Proposal(
        "$before$label ${money(row.number("amount"))} บาท • ${row.text("category")}\n${row.text("date")} ${row.text("time")} ${row.text("note")}$warning",
        next,
    )
}

@Composable
fun MoneyForm(d: Desk, original: Obj?, now: LocalDateTime, recentSaveSuccess: Boolean = false) {
    val t = telemetry
    val reduceMotion = BetaThemeTokens.reduceMotion
    @Composable
    fun field(id: String, initial: String = ""): MutableState<String> {
        return if (original == null && id in listOf("note", "amount", "category"))
            draft(d, if (id == "category") "cat" else id, initial)
        else rememberSaveable { mutableStateOf(original?.text(id) ?: initial) }
    }
    var amount by
        if (original == null) field("amount")
        else rememberSaveable { mutableStateOf(money(original.number("amount"))) }
    var kind by rememberSaveable {
        mutableStateOf(if (original?.text("type") == "income") "รายรับ" else "รายจ่าย")
    }
    var showMore by rememberSaveable(original) { mutableStateOf(original != null) }

    val primaryFields =
        linkedMapOf(
            "category" to "หมวด",
            "note" to "บันทึก",
        )
    val extraFields =
        linkedMapOf(
            "date" to "วันที่ ค.ศ. YYYY-MM-DD",
            "time" to "เวลา HH:mm",
            "sender" to "ผู้โอน",
            "recipient" to "ผู้รับ",
            "reference" to "เลขอ้างอิง",
        )

    val allStates =
        (primaryFields + extraFields).mapValues { (id, _) ->
            field(
                id,
                when (id) {
                    "category" -> "อื่น ๆ"
                    "date" -> now.toLocalDate().toString()
                    "time" -> now.toLocalTime().withSecond(0).toString()
                    else -> ""
                },
            )
        }

    Column(
        modifier = Modifier.fillMaxWidth().betaSmoothContentSize(),
        verticalArrangement = Arrangement.spacedBy(BetaSpacing.sm),
    ) {
        TelemetrySegmented(listOf("รายจ่าย", "รายรับ"), kind) { kind = it }
        BetaTextField(
            label = "บาท",
            value = amount,
            onValueChange = { amount = it },
            singleLine = true,
            keyboardOptions =
                androidx.compose.foundation.text.KeyboardOptions(
                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal
                ),
        )
        PhotoPicker("อ่านตัวเลขจากสลิปหรือใบเสร็จในเครื่อง", d, true) { amount = it }
        Text(
            "ตัวเลขอาจผิดได้ ตรวจยอดกับภาพต้นฉบับก่อนยืนยัน",
            color = t.muted,
            style = MaterialTheme.typography.bodySmall,
        )

        primaryFields.forEach { (id, label) ->
            val state = allStates.getValue(id)
            Entry(label, state.value) { state.value = it }
        }

        val arrowRotState =
            animateFloatAsState(
                targetValue = if (showMore) 180f else 0f,
                animationSpec = BetaMotionSpec.enterTween(reduceMotion, BetaMotionDuration.short),
                label = "moneyMoreArrow",
            )
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .heightIn(min = BetaTouchTarget.min)
                    .clip(RoundedCornerShape(BetaRadius.sm))
                    .background(t.surfaceRaised)
                    .border(1.dp, t.borderSubtle, RoundedCornerShape(BetaRadius.sm))
                    .clickable { showMore = !showMore }
                    .padding(horizontal = BetaSpacing.sm),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "รายละเอียดเพิ่มเติม (วันที่ • เวลา • ผู้โอน/รับ • เลขอ้างอิง)",
                color = t.muted,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowDown,
                contentDescription = if (showMore) "ย่อรายละเอียด" else "ขยายรายละเอียด",
                tint = t.muted,
                modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = arrowRotState.value },
            )
        }

        AnimatedVisibility(
            visible = showMore,
            enter = BetaTransitions.panelEnter(reduceMotion),
            exit = BetaTransitions.panelExit(reduceMotion),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(app.beta.ui.theme.BetaSpacing.sm)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(app.beta.ui.theme.BetaSpacing.xs),
                ) {
                    val dateState = allStates.getValue("date")
                    val timeState = allStates.getValue("time")
                    Box(Modifier.weight(1.3f)) {
                        Entry("วันที่ ค.ศ. YYYY-MM-DD", dateState.value) { dateState.value = it }
                    }
                    Box(Modifier.weight(1f)) {
                        Entry("เวลา HH:mm", timeState.value) { timeState.value = it }
                    }
                }
                listOf("sender" to "ผู้โอน", "recipient" to "ผู้รับ", "reference" to "เลขอ้างอิง")
                    .forEach { (id, label) ->
                        val state = allStates.getValue(id)
                        Entry(label, state.value) { state.value = it }
                    }
            }
        }

        val busy by d.busy.collectAsStateWithLifecycle()
        val undoRev by d.undo.collectAsStateWithLifecycle()
        val initialUndo = remember { undoRev }
        val scope = rememberCoroutineScope()
        var submitted by remember { mutableStateOf(false) }
        var loadingPulse by remember { mutableStateOf(false) }
        val buttonPhase =
            when {
                recentSaveSuccess || (submitted && undoRev != initialUndo) -> MorphButtonPhase.Success
                loadingPulse || (submitted && busy) -> MorphButtonPhase.Loading
                else -> MorphButtonPhase.Idle
            }
        LaunchedEffect(buttonPhase) {
            if (buttonPhase == MorphButtonPhase.Success) {
                delay(1400L)
                submitted = false
            }
        }
        BetaMorphingSubmitButton(
            label = if (original == null) "＋  บันทึกรายการ" else "＋  บันทึกการแก้ไข",
            phase = buttonPhase,
            onClick = {
                submitted = true
                if (!reduceMotion) {
                    loadingPulse = true
                    scope.launch {
                        delay(320L)
                        loadingPulse = false
                    }
                }
                val values = allStates.mapValues { JsonPrimitive(it.value.value.trim()) }
                val raw = amount
                val type = if (kind == "รายรับ") "income" else "expense"
                d.proposeEdit(if (original == null) "amount" else null) { book ->
                    transaction(
                        book,
                        original,
                        Obj(values)
                            .change("type" to JsonPrimitive(type), "amount" to JsonPrimitive(satang(raw))),
                    )
                }
            },
        )
    }
}
