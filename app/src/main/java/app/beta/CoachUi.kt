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

@Composable
fun PreCheck(d: Desk, b: Obj, key: String) {
    val day = b.day(key)
    val symptoms = day.obj("symptoms")
    for ((id, name) in mapOf("migraine" to "ปวดศีรษะ", "rib" to "เจ็บซี่โครง")) {
        Tag(name)
        val labels =
            mapOf(
                "none" to "ไม่มี",
                (if (id == "rib") "tight" else "mild") to "เล็กน้อย",
                "yes" to "มีอาการ",
            )
        Choices(labels.values.toList(), labels[symptoms.text(id)] ?: "") { label ->
            val updated =
                symptoms.change(id to JsonPrimitive(labels.entries.first { it.value == label }.key))
            d.edit(b, "เช็กอาการแล้ว", b.editDay(key, day.change("symptoms" to updated)))
        }
    }
    if (listOf("migraine", "rib").any { symptoms.text(it) !in listOf("none", "") }) {
        Text("วันนี้พักก่อนได้นะคะ ถ้าอาการหนักหรือไม่ดีขึ้นควรปรึกษาบุคลากรทางการแพทย์")
        Action("พักการฝึก") { d.setting("coach", "พัก") }
    }
}

@Composable
fun Program(d: Desk, b: Obj, key: String, level: String, say: (String) -> Unit) {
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
    fun save(value: Obj, msg: String) =
        d.edit(b, msg, b.editDay(key, day.change("workout" to value)))
    Title("วันนี้ • " + programs.getValue(program))
    Tag(
        "พรุ่งนี้ • " +
            programs.getValue(
                routine(date.plusDays(1), b.day(date.plusDays(1).toString()).obj("workout"))
            )
    )
    Choices(programs.values.toList(), programs[program] ?: "") { label ->
        save(
            w.change(
                "overrideProgramId" to
                    JsonPrimitive(programs.entries.first { it.value == label }.key)
            ),
            "สลับเฉพาะวันนี้",
        )
    }
    if (w.text("overrideProgramId").isNotBlank())
        Link("กลับไปตามตาราง") { save(Obj(w - "overrideProgramId"), "ใช้ตารางประจำสัปดาห์แล้ว") }
    Text(
        "เช็กแล้ว ${ids.count{checks.text(it)=="true"}} / ${ids.size} • ทำเท่าที่สบาย หยุดเมื่อเจ็บ"
    )
    if (program == "cardio") Circuit(w, rounds, ::save, say)
    val moves =
        when (program) {
            "strength" -> warmups + strength + stretches
            "cardio" -> postureMoves
            else -> restMoves
        }
    moves.forEach { m ->
        if (m == warmups.first()) Tag("อบอุ่นร่างกาย")
        if (m == stretches.first()) Tag("ผ่อนคลายหลังฝึก")
        if (m == strength.first()) Tag("ฝึกแรงต้าน • $sets เซตต่อท่า")
        Title(m.title)
        if (m.help.isNotBlank()) Text(m.help)
        val list = ids.filter { it == m.id || it.startsWith(m.id + "-s") }
        val labels =
            list.mapIndexed { i, id ->
                (if (checks.text(id) == "true") "✓ " else "") +
                    (if (list.size == 1) "ทำแล้ว" else "เซต ${i+1}")
            }
        Choices(labels) { label ->
            val id = list[labels.indexOf(label)]
            val done = checks.text(id) != "true"
            val rest = if (done) m.rest else 0
            save(
                w.change(
                    "checks" to checks.change(id to JsonPrimitive(done)),
                    "restUntil" to
                        JsonPrimitive(
                            if (rest > 0) System.currentTimeMillis() + rest * 1000 else 0L
                        ),
                ),
                when {
                    !done -> "แก้รายการแล้ว"
                    rest > 0 -> "✓ พัก $rest วินาที"
                    else -> "✓ ทำแล้วค่ะ"
                },
            )
        }
    }
}

@Composable
fun Circuit(w: Obj, goal: Int, save: (Obj, String) -> Unit, say: (String) -> Unit) {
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
    Title("คาร์ดิโอ • $recorded รอบที่บันทึกไว้")
    Text("$target รอบ • ขยับ 45 วินาที พัก 15 วินาที")
    if (start > 0 || progress > 0) {
        Text("${stage.rounds} / $target รอบ • ${stage.name} ${stage.left} วินาที")
        LinearProgressIndicator(
            { (elapsed / (target * 60000f)).coerceIn(0f, 1f) },
            Modifier.fillMaxWidth(),
        )
    }
    if (!stage.finished)
        Action(if (start > 0) "หยุดชั่วคราว" else if (progress > 0) "ทำต่อ" else "เริ่มจับเวลา") {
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
    if (start > 0 || progress > 0)
        Link("จบและเก็บ ${stage.rounds} รอบที่ครบ") {
            save(
                Obj(w - listOf("circuitStartedAt", "circuitElapsed", "circuitTarget"))
                    .change("cardioRounds" to JsonPrimitive(recorded + stage.rounds)),
                "เก็บรอบแล้ว",
            )
        }
    Link("เพิ่มเอง 1 รอบ") {
        save(w.change("cardioRounds" to JsonPrimitive(recorded + 1)), "เพิ่มรอบแล้วค่ะ")
    }
}

@Composable
fun MealSets(n: Obj, save: (Obj) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    Link(if (open) "ย่อชุดอาหาร" else "เลือกชุดมื้อกลางวันและเย็น") { open = !open }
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
        labels.forEach { (id, name) ->
            val on = flags.text(id) == "true"
            Link((if (on) "✓ " else "＋ ") + name) {
                update(key, flags.change(id to JsonPrimitive(!on)))
            }
        }
    }
    if (open) {
        Tag("มื้อกลางวัน • แตะอีกครั้งเพื่อเอาออก")
        options("noodle", noodles.mapValues { it.value.label })
        options("lunchStyle", mapOf("dry" to "แห้ง", "soup" to "น้ำ ไม่ดื่มซุป"))
        flags("lunchAddons", addOns.mapValues { it.value.label })
        flags("sodiumSaver", savers.mapValues { it.value.first })
        Tag("มื้อเย็น")
        options("dinnerSet", dinners.mapValues { it.value.label })
        val bloated = n.text("sodiumBloated") == "true"
        Link((if (bloated) "✓ " else "") + "รู้สึกบวมหลังอาหาร") {
            update("sodiumBloated", JsonPrimitive(!bloated))
        }
        if (bloated)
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
