package app.beta

import android.speech.tts.TextToSpeech
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.*
import java.time.*
import java.util.Locale
import kotlinx.coroutines.*
import kotlinx.serialization.json.*

fun LazyListScope.care(d: Desk, b: Obj, prefs: Prefs, now: LocalDateTime, go: Go) {
    val ordered = prefs["order"]?.split(",")?.filter { it in modules } ?: modules
    val hidden = prefs["hidden"].orEmpty().split(",").filter { it in modules }
    item("resume") {
        Stack {
            Title(prefs["goal"].orEmpty().ifBlank { "วันนี้อยากดูแลตัวเองแบบไหน" })
            prefs["latest"]
                ?.takeIf { it in modules && it !in hidden }
                ?.let { key -> Action("ทำต่อ • " + titles[key]) { go(key) } }
            Tag("กิจกรรม • " + thaiDate(now.toLocalDate()))
        }
    }
    items(ordered, key = { it }) { key ->
        Row(Modifier.fillMaxWidth().animateItem(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                titles.getValue(key),
                Modifier.weight(1f)
                    .clickable(enabled = key !in hidden) { go(key) }
                    .padding(vertical = 14.dp),
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
            )
            if (key != ordered.first())
                Link("ขึ้นบน") {
                    d.setting("order", (listOf(key) + (ordered - key)).joinToString(","))
                }
            Link(if (key in hidden) "เปิด" else "ซ่อน") {
                d.setting(
                    "hidden",
                    (if (key in hidden) hidden - key else hidden + key).joinToString(","),
                )
            }
        }
    }
    item("history") { Title("7 วันที่ผ่านมา") }
    items((0..6).map { now.toLocalDate().minusDays(it.toLong()) }, key = { "day" + it }) { date ->
        val day = b.day(date.toString())
        Tag(thaiDate(date))
        Text(if (day.isEmpty()) "ยังไม่ได้บันทึก" else daySummary(day))
    }
}

fun daySummary(day: Obj) =
    listOf("waterMl" to "มล.", "steps" to "ก้าว", "mood" to "")
        .mapNotNull { (k, unit) -> day.text(k).takeIf { it.isNotBlank() }?.plus(" $unit") }
        .plus(
            day.obj("sleep").text("durationMins").takeIf { it.isNotBlank() }?.let { "นอน $it นาที" }
        )
        .filterNotNull()
        .joinToString(" • ")
        .ifBlank { "มีบันทึกกิจกรรม" }

fun LazyListScope.module(page: String, d: Desk, b: Obj, prefs: Prefs, now: LocalDateTime, go: Go) {
    val key = now.toLocalDate().toString()
    val day = b.day(key)
    item("summary") { Tag(thaiDate(now.toLocalDate()) + " • " + daySummary(day)) }
    item(page) {
        Stack {
            fun save(msg: String, vararg fields: Pair<String, JsonElement>) =
                d.edit(b, msg, b.editDay(key, day.change(*fields)))
            when (page) {
                "water" -> {
                    val qty = day.number("waterMl")
                    val fill by
                        animateFloatAsState(
                            (qty % 1000).toFloat() / 1000,
                            tween(230),
                            label = "water",
                        )
                    Title(
                        if ("waterMl" in day && day["waterMl"] != JsonNull) "$qty มล."
                        else "ยังไม่ได้บันทึก"
                    )
                    Text("ครบ ${qty/1000} ลิตร • ส่วนที่เพิ่ม ${qty%1000} มล.")
                    LinearProgressIndicator({ fill }, Modifier.fillMaxWidth().height(10.dp))
                    var ml by draft(d, "drink", "250")
                    Entry("ปริมาณ (มล.)", ml) { ml = it }
                    val drinkId = rememberSaveable(ml, key) { opId() }
                    Action("เพิ่มน้ำดื่ม") {
                        if (ml.isNotBlank())
                            d.send("ดื่มน้ำ $ml มล.", LocalDateTime.now(), false, drinkId)
                    }
                    var size by
                        rememberSaveable(b.text("bottleMl")) { mutableStateOf(b.text("bottleMl")) }
                    Entry("ขนาดขวดที่ใช้ประจำ (มล.)", size) { size = it }
                    Link("จำขนาดขวด") {
                        d.proposeEdit { book ->
                            val ml = size.toInt().also { require(it in 1..9999) }
                            Proposal("ขวดละ $ml มล.", book.change("bottleMl" to JsonPrimitive(ml)))
                        }
                    }
                    Link("แก้จำนวนขวดผ่านแชต") { go("chat") }
                }
                "workout" -> Workout(d, b, key, prefs)
                "food" -> Food(d, b, key)
                "health" -> {
                    var steps by rememberSaveable(key) { mutableStateOf(day.text("steps")) }
                    var symptoms by
                        rememberSaveable(key) {
                            mutableStateOf(day.obj("healthNotes").text("general"))
                        }
                    Entry("ก้าวเดิน", steps) { steps = it }
                    Entry("อาการก่อนฝึกและบันทึกสุขภาพ", symptoms) { symptoms = it }
                    Action("บันทึกสุขภาพ") {
                        if (steps.isNotEmpty() && steps.toLongOrNull() !in 0L..10000000L)
                            d.status.value = "ตรวจจำนวนก้าว"
                        else
                            save(
                                "บันทึกสุขภาพแล้ว",
                                "steps" to JsonPrimitive(steps.toLongOrNull()),
                                "healthNotes" to
                                    day.obj("healthNotes")
                                        .change("general" to JsonPrimitive(symptoms)),
                            )
                    }
                    for ((field, label) in
                        listOf("postureDesk" to "ท่านั่ง", "postureSleep" to "ท่านอน")) {
                        Link((if (day.text(field) == "true") "✓ " else "") + label) {
                            save(
                                "อัปเดตท่าทางแล้ว",
                                field to JsonPrimitive(day.text(field) != "true"),
                            )
                        }
                    }
                    Link("เตือนเปลี่ยนท่าใน 30 นาที") {
                        d.proposeEdit { book ->
                            propose(
                                IntentItem.Event(
                                    "เปลี่ยนท่า",
                                    LocalDateTime.now().plusMinutes(30).withNano(0),
                                    length = 1,
                                ),
                                book,
                                now,
                            )
                        }
                    }
                }
                "sleep" -> {
                    val sleep = day.obj("sleep")
                    val active = b.obj("activeSleepSession")
                    var bed by rememberSaveable(key) { mutableStateOf(sleep.text("bedTime")) }
                    var wake by rememberSaveable(key) { mutableStateOf(sleep.text("wakeTime")) }
                    var quality by rememberSaveable(key) { mutableStateOf(sleep.text("quality")) }
                    if (active.number("startedAt") > 0)
                        Action("ตื่นแล้ว") {
                            val started =
                                Instant.ofEpochMilli(active.number("startedAt"))
                                    .atZone(ZoneId.systemDefault())
                            val date = started.toLocalDate().toString()
                            val stored = b.day(date)
                            val end = ZonedDateTime.now()
                            val update =
                                stored
                                    .obj("sleep")
                                    .change(
                                        "bedTime" to
                                            JsonPrimitive(
                                                started.toLocalTime().withNano(0).toString()
                                            ),
                                        "wakeTime" to
                                            JsonPrimitive(end.toLocalTime().withNano(0).toString()),
                                        "durationMins" to
                                            JsonPrimitive(
                                                Duration.between(started, end).toMinutes()
                                            ),
                                    )
                            d.edit(
                                b,
                                "บันทึกคืน $date แล้ว",
                                b.change("activeSleepSession" to JsonNull)
                                    .editDay(date, stored.change("sleep" to update)),
                            )
                        }
                    else
                        Action("เริ่มนอน") {
                            d.edit(
                                b,
                                "เริ่มจับเวลาแล้ว",
                                b.change(
                                    "activeSleepSession" to
                                        buildJsonObject {
                                            put("startedAt", System.currentTimeMillis())
                                            put("active", true)
                                            put("dateKey", key)
                                            put("bedTime", now.toLocalTime().toString())
                                        }
                                ),
                            )
                        }
                    Entry("เข้านอน HH:mm", bed) { bed = it }
                    Entry("ตื่น HH:mm", wake) { wake = it }
                    Entry("คุณภาพการนอน", quality) { quality = it }
                    Action("บันทึกช่วงนอน") {
                        val mins = runCatching { duration(bed, wake) }.getOrNull()
                        if (mins == null) d.status.value = "ตรวจเวลาอีกครั้ง"
                        else
                            save(
                                "นอน $mins นาที",
                                "sleep" to
                                    sleep.change(
                                        "bedTime" to JsonPrimitive(bed),
                                        "wakeTime" to JsonPrimitive(wake),
                                        "durationMins" to JsonPrimitive(mins),
                                        "quality" to JsonPrimitive(quality),
                                    ),
                            )
                    }
                    Link("ตั้งปลุก") { go("plan") }
                }
                "checkin" -> {
                    Tag("ความรู้สึกตอนนี้")
                    Choices(listOf("สดใส", "สงบ", "เหนื่อย", "อยากพัก"), day.text("mood")) {
                        save("บันทึกอารมณ์แล้ว", "mood" to JsonPrimitive(it))
                    }
                    Title("ดูแลตัวเอง")
                    val glow = day.obj("glowUp")
                    for (goal in listOf("ดูแลผิว", "ยืดตัว", "พักสายตา", "เตรียมเสื้อผ้า")) Link(
                        (if (glow.text(goal) == "true") "✓ " else "") + goal
                    ) {
                        save(
                            "อัปเดตแล้ว",
                            "glowUp" to
                                glow.change(goal to JsonPrimitive(glow.text(goal) != "true")),
                        )
                    }
                }
                "progress" -> Progress(d, b, key, now)
            }
        }
    }
    if (page == "progress")
        items(
            b.rows("bodyLogs").sortedByDescending { it.text("date") },
            key = { "body" + it.text("id") },
        ) { row ->
            Tag(
                row.text("date") +
                    (if (row.text("id").startsWith("seed-")) " • ค่าเริ่มต้นเดิม" else "")
            )
            Text(
                "น้ำหนัก " +
                    row.text("weightKg").ifBlank { "—" } +
                    " กก.  •  สะโพก " +
                    row.text("hipCm").ifBlank { "—" } +
                    " ซม."
            )
        }
}

@Composable
fun Progress(d: Desk, b: Obj, key: String, now: LocalDateTime) {
    val log =
        b.rows("bodyLogs").find { it.text("date") == key && !it.text("id").startsWith("seed-") }
            ?: empty
    val names =
        listOf(
            "weightKg" to "น้ำหนัก (กก.)",
            "waistMinCm" to "เอวแคบสุด (ซม.)",
            "waistNavelCm" to "เอวระดับสะดือ (ซม.)",
            "hipCm" to "สะโพก (ซม.)",
        )
    val fields =
        names.map { (field, label) ->
            val value = rememberSaveable(key) { mutableStateOf(log.text(field)) }
            Entry(label, value.value) { value.value = it }
            field to value
        }
    Action("ตรวจสัดส่วน") {
        d.proposeEdit { book ->
            val row =
                Obj(
                        log +
                            fields.associate { (k, v) ->
                                k to
                                    if (v.value.isBlank()) JsonNull
                                    else JsonPrimitive(v.value.toDouble())
                            }
                    )
                    .change(
                        "date" to JsonPrimitive(key),
                        "id" to JsonPrimitive(log.text("id").ifEmpty { opId() }),
                    )
            Proposal("สัดส่วน • $key", book.upsert("bodyLogs", row))
        }
    }
    Gallery(d, b, "progress", key)
    Title("ทบทวนสัปดาห์")
    Text(weekReport(b, now.toLocalDate()))
    ServiceButton(d, Feature.REVIEW, weekReport(b, now.toLocalDate()))
    val recent = (0..6).map { b.day(now.toLocalDate().minusDays(it.toLong()).toString()) }
    val prev = (7..13).map { b.day(now.toLocalDate().minusDays(it.toLong()).toString()) }
    val delta = recent.count { it.isNotEmpty() } - prev.count { it.isNotEmpty() }
    Text(
        "บันทึก ${recent.count{it.isNotEmpty()}} วัน • เทียบ 7 วันก่อน " +
            if (delta == 0) "เท่าเดิม"
            else if (delta > 0) "เพิ่ม $delta วัน" else "ลด ${-delta} วัน"
    )
    var notes by rememberSaveable { mutableStateOf(b.text("weeklyNotes")) }
    Entry("อยากจำอะไรไว้บ้าง", notes) { notes = it }
    Link("บันทึกสัปดาห์") {
        d.edit(b, "บันทึกแล้ว", b.change("weeklyNotes" to JsonPrimitive(notes)))
    }
}

@Composable
private fun Food(d: Desk, b: Obj, key: String) {
    val day = b.day(key)
    val n = day.obj("nutrition")
    var food by draft(d, "food")
    var calories by draft(d, "kcal")
    var protein by draft(d, "protein")
    var sodium by draft(d, "sodium")
    remember(n) { totals(n) }
        ?.let { total ->
            Tag("ประมาณจากค่าที่มี • ไม่รวมข้อมูลที่ขาด")
            Text("${total.kcal} kcal • โปรตีน ${total.protein} กรัม • โซเดียม ${total.sodium} มก.")
        }
    MealSets(n) { next ->
        d.edit(b, "อัปเดตมื้อแล้ว", b.editDay(key, day.change("nutrition" to next)))
    }
    var window by draft(d, "window-" + key, n.text("window"))
    Gallery(d, b, "food", key)
    Entry("ชื่อมื้อหรือรายการอาหาร", food) { food = it }
    if (food.isNotBlank()) ServiceButton(d, Feature.FOOD, food)
    Entry("พลังงาน (kcal)", calories) { calories = it }
    Entry("โปรตีน (กรัม)", protein) { protein = it }
    Entry("โซเดียม (มก.)", sodium) { sodium = it }
    Entry("ช่วงเวลากิน", window) { window = it }
    Link("เก็บช่วงเวลากิน") {
        d.edit(
            b,
            "บันทึกช่วงเวลาแล้ว",
            b.editDay(key, day.change("nutrition" to n.change("window" to JsonPrimitive(window)))),
        )
    }
    var servings by rememberSaveable { mutableStateOf("1") }
    Entry("จำนวนหน่วยที่กิน • กรอกสารอาหารต่อหน่วย", servings) { servings = it }
    Action("บันทึกมื้อ") {
        d.proposeEdit("food") { book ->
            require(food.isNotBlank())
            fun nutrient(s: String) =
                if (s.isBlank()) JsonNull
                else JsonPrimitive(s.toDouble().also { require(it in 0.0..100000.0) })
            val item = buildJsonObject {
                put("id", opId())
                put("name", food)
                put("qty", servings.toDouble().also { require(it in 0.01..100.0) })
                put("kcal", nutrient(calories))
                put("protein", nutrient(protein))
                put("sodium", nutrient(sodium))
                put("time", LocalTime.now().withNano(0).toString())
            }
            val next = n.change("window" to JsonPrimitive(window)).upsert("extraItems", item)
            Proposal(
                food + " × " + servings + " • " + calories.ifBlank { "—" } + " kcal ต่อหน่วย",
                book.editDay(key, day.change("nutrition" to next)),
            )
        }
    }
    for (group in listOf("extraItems", "scannedMeals")) n.rows(group).forEachIndexed { index, meal
        ->
        val label =
            meal
                .text("name")
                .ifEmpty { meal.text("label").ifEmpty { meal.text("title") } }
                .ifBlank { "มื้ออาหาร" }
        Text(
            label +
                " × " +
                meal.text("qty").ifBlank { "1" } +
                " • " +
                meal.text("kcal").ifBlank { "—" } +
                " kcal ต่อหน่วย"
        )
        Link("ลบ $label") {
            d.proposeEdit { book ->
                val remaining = n.rows(group).toMutableList().apply { removeAt(index) }
                Proposal(
                    "ลบ $label",
                    book.editDay(key, day.change("nutrition" to n.withRows(group, remaining))),
                )
            }
        }
    }
}

@Composable
private fun Workout(d: Desk, b: Obj, key: String, prefs: Prefs) {
    val day = b.day(key)
    val w = day.obj("workout")
    val checks = w.obj("checks")
    val mode = prefs["coach"] ?: "ทั่วไป"
    val level = prefs["level"] ?: if (mode == "Femboy") "ปานกลาง" else "เบา"
    val context = LocalContext.current
    var speaker by remember { mutableStateOf<TextToSpeech?>(null) }
    var ready by remember { mutableStateOf(false) }
    DisposableEffect(context) { onDispose { speaker?.shutdown() } }
    Choices(listOf("ทั่วไป", "Femboy", "พัก"), mode) { d.setting("coach", it) }
    if (mode == "พัก") {
        Text("วันนี้พักได้เต็มที่ค่ะ กลับมาเมื่อพร้อมนะคะ")
        return
    }
    Choices(listOf("เบา", "ปานกลาง", "หนัก"), level) { d.setting("level", it) }
    Text(
        day.obj("healthNotes").text("general").ifBlank { "เช็กอาการก่อนฝึก พักหากรู้สึกไม่สบายค่ะ" }
    )
    PreCheck(d, b, key)
    val before = day.text("preWorkoutWater") == "true"
    Link(if (before) "✓ ดื่มน้ำก่อนฝึกแล้ว" else "เช็กน้ำก่อนฝึก") {
        d.edit(
            b,
            "อัปเดตแล้ว",
            b.editDay(key, day.change("preWorkoutWater" to JsonPrimitive(!before))),
        )
    }
    Link(if (ready) "ปิดเสียงนำ" else "เปิดเสียงนำภาษาไทยจากเครื่อง") {
        if (speaker != null) {
            speaker?.shutdown()
            speaker = null
            ready = false
        } else
            speaker =
                TextToSpeech(context) { code ->
                    ready =
                        code == TextToSpeech.SUCCESS &&
                            (speaker?.setLanguage(Locale("th", "TH")) ?: -1) >= 0
                    if (ready) {
                        val offline =
                            speaker?.voices?.firstOrNull {
                                it.locale.language == "th" && !it.isNetworkConnectionRequired
                            }
                        ready =
                            offline != null && speaker?.setVoice(offline) == TextToSpeech.SUCCESS
                    }
                    if (!ready) d.status.value = "เครื่องยังไม่มีเสียงไทย"
                }
    }
    val rest = w.number("restUntil")
    val started = remember { rest }
    LaunchedEffect(rest) {
        if (ready && rest > started && rest > System.currentTimeMillis())
            speaker?.speak("พักสักครู่นะคะ", TextToSpeech.QUEUE_FLUSH, null, "rest")
    }
    Countdown(rest)
    if (mode == "Femboy") {
        Program(d, b, key, level) { phrase ->
            if (ready) speaker?.speak(phrase, TextToSpeech.QUEUE_FLUSH, null, "interval")
        }
        return
    }
    val moves = listOf("ลุกนั่ง", "ดันกำแพง", "ยืดไหล่")
    val hints =
        listOf(
            "ใช้เก้าอี้มั่นคง วางเท้าราบแล้วค่อย ๆ ลุก",
            "วางมือระดับอก ค่อย ๆ งอและเหยียดศอก",
            "คลายไหล่ ยืดแขนข้ามลำตัวเบา ๆ",
        )
    Tag("ทำเท่าที่ไหว • หยุดเมื่อรู้สึกเจ็บ")
    moves.forEachIndexed { i, name ->
        Title(name)
        Text(hints[i])
        repeat(listOf("เบา", "ปานกลาง", "หนัก").indexOf(level) + 1) { j ->
            val id = "beta-$mode-$i-$j"
            val done = checks.text(id) == "true"
            Link((if (done) "✓ " else "จบ") + "เซต ${j+1}") {
                val next =
                    w.change(
                        "checks" to checks.change(id to JsonPrimitive(!done)),
                        "restUntil" to
                            JsonPrimitive(if (done) 0L else System.currentTimeMillis() + 60000),
                    )
                d.edit(
                    b,
                    if (done) "แก้เซตแล้ว" else "✓ พักหนึ่งนาที",
                    b.editDay(key, day.change("workout" to next)),
                )
            }
        }
    }
    Action("คาร์ดิโอ • ${w.number("cardioRounds")} รอบ  ＋") {
        d.edit(
            b,
            "จบรอบแล้ว",
            b.editDay(
                key,
                day.change(
                    "workout" to
                        w.change("cardioRounds" to JsonPrimitive(w.number("cardioRounds") + 1))
                ),
            ),
        )
    }
}

@Composable
private fun Countdown(end: Long) {
    var seconds by remember(end) { mutableLongStateOf(0L) }
    LaunchedEffect(end) {
        do {
            seconds = (end - System.currentTimeMillis() + 999) / 1000
            delay(500)
        } while (seconds > 0)
    }
    if (seconds > 0) Tag("พักอีก $seconds วินาที")
}
