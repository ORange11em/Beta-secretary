package app.beta

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.*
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
fun MoneyForm(d: Desk, original: Obj?, now: LocalDateTime) {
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
    Choices(listOf("รายจ่าย", "รายรับ"), kind) { kind = it }
    app.beta.ui.components.BetaTextField(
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
    Text("ตัวเลขอาจผิดได้ ตรวจยอดกับภาพต้นฉบับก่อนยืนยัน")
    val fields =
        linkedMapOf(
            "category" to "หมวด",
            "note" to "บันทึก",
            "date" to "วันที่ ค.ศ. YYYY-MM-DD",
            "time" to "เวลา HH:mm",
            "sender" to "ผู้โอน",
            "recipient" to "ผู้รับ",
            "reference" to "เลขอ้างอิง",
        )
    val states =
        fields.mapValues { (id, label) ->
            val value =
                field(
                    id,
                    when (id) {
                        "category" -> "อื่น ๆ"
                        "date" -> now.toLocalDate().toString()
                        "time" -> now.toLocalTime().withSecond(0).toString()
                        else -> ""
                    },
                )
            Entry(label, value.value) { value.value = it }
            value
        }
    Action("ตรวจจำนวนเงิน") {
        val values = states.mapValues { JsonPrimitive(it.value.value.trim()) }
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
    }
}
