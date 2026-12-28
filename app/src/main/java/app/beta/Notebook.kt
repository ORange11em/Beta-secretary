package app.beta

import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.*
import java.time.*
import kotlinx.coroutines.*
import kotlinx.serialization.json.*

typealias Prefs = Map<String, String>

@Composable
fun Stack(content: @Composable ColumnScope.() -> Unit) =
    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )

fun LazyListScope.today(
    d: Desk,
    b: Obj,
    prefs: Prefs,
    now: LocalDateTime,
    slot: Int,
    go: Go,
    model: ReadModel,
) {
    val date = now.toLocalDate().toString()
    val day = b.day(date)
    val first = prefs["started"] != "1"
    val agenda = model.next(now)
    val primary = agenda.firstOrNull()
    item("hello") {
        val wash = listOf(0xffffe1c1, 0xffffd4b2, 0xffffbd88, 0xffedc2bd, 0xffccb4d9)[slot]
        if (first) {
            Column(
                Modifier.fillMaxWidth().padding(top = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Tag("B E T A    /    สมุดนัดส่วนตัว")
                Spacer(Modifier.height(24.dp))
                Box(
                    Modifier.background(
                        Color(wash).copy(alpha = .38f),
                        RoundedCornerShape(120.dp, 120.dp, 24.dp, 24.dp),
                    ),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Avatar("today", slot, 214) { go("chat") }
                }
                Spacer(Modifier.height(24.dp))
                Text(
                    "สวัสดีค่ะ เบต้าเอง",
                    fontSize = 29.sp,
                    lineHeight = 42.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text("มาจัดวันของเราให้ง่ายขึ้นกันนะคะ", textAlign = TextAlign.Center)
            }
        } else if (LocalDensity.current.fontScale >= 1.5f) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Tag("เบต้า")
                    Link("คุยกับเบต้า") { go("chat") }
                }
                Avatar("today", slot, 76) { go("chat") }
            }
        } else {
            Row(
                Modifier.fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(wash).copy(.09f), Color(wash).copy(.38f))
                        ),
                        RoundedCornerShape(22.dp),
                    )
                    .clip(RoundedCornerShape(22.dp)),
                verticalAlignment = Alignment.Bottom,
            ) {
                Column(Modifier.weight(1f).padding(12.dp)) {
                    Tag(
                        listOf("อรุณสวัสดิ์", "สวัสดี", "เย็นแล้ว", "พักกันเถอะ", "ราตรีสวัสดิ์")[
                            slot] + prefs["name"].orEmpty() + "ค่ะ"
                    )
                    Title(
                        if (primary == null) "วันนี้อยากเริ่มจากอะไรดีคะ"
                        else "มาเตรียมตัวสำหรับนัดถัดไปกันค่ะ"
                    )
                    Link("คุยกับเบต้า") { go("chat") }
                }
                Avatar("today", slot, 116) { go("chat") }
            }
        }
    }
    if (first) {
        item("welcome") {
            Stack {
                Action("เริ่มด้วยสมุดเปล่า") { d.setting("started", "1") }
                OutlinedButton({ go("backup") }, wideButton) { Text("นำเข้าจาก Orange Fit") }
                Text(
                    "เก็บข้อมูลในเครื่อง • ไม่มีบัญชีออนไลน์",
                    Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    fontSize = 14.sp,
                )
            }
        }
        return
    }
    item("focus") {
        Stack {
            if (primary == null)
                Action("＋  เพิ่มกิจกรรม") {
                    d.setting("viewDate", date)
                    d.addMeeting.value = true
                    go("plan")
                }
            else {
                Tag(
                    if (primary.start() <= now) "กำลังถึงเวลา"
                    else "นัดถัดไป  •  " + thaiDate(primary.start().toLocalDate())
                )
                Text(
                    primary.text("startTime"),
                    fontSize = 40.sp,
                    lineHeight = 46.sp,
                    fontWeight = FontWeight.Bold,
                )
                Title(primary.text("title"))
                Action("เปิดในตาราง") {
                    d.setting("viewDate", primary.text("date"))
                    go("plan")
                }
            }
        }
    }
    items(agenda.drop(1), key = { "next" + it.text("id") }) {
        Timeline(it) {
            d.setting("viewDate", it.text("date"))
            go("plan")
        }
    }
    item("pins") {
        Stack {
            HorizontalDivider()
            Tag("ทางลัดของฉัน")
            val pins =
                prefs["pins"]?.split(",")?.filter { it in modules }
                    ?: listOf("water", "workout", "food")
            Choices(pins.map { titles.getValue(it) }) { s -> go(pins.first { titles[it] == s }) }
            Text(
                "น้ำดื่ม  " +
                    (day.text("waterMl").takeIf { it.isNotBlank() }?.plus(" มล.")
                        ?: "ยังไม่ได้บันทึก")
            )
            Link("จัดทางลัด") { go("profile") }
        }
    }
}

@Composable
fun Timeline(e: Obj, click: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = click).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.widthIn(min = 76.dp)) {
            Tag(e.text("startTime"))
            Text(e.text("date").drop(5), fontSize = 13.sp)
        }
        Box(Modifier.width(3.dp).height(44.dp).background(colors.primary, RoundedCornerShape(3.dp)))
        Text(
            e.text("title"),
            Modifier.weight(1f).padding(start = 16.dp),
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
fun Chat(
    d: Desk,
    b: Obj,
    prefs: Prefs,
    now: LocalDateTime,
    context: String,
    slot: Int,
    model: ReadModel,
) {
    var message by draft(d, "chat")
    var operation by rememberSaveable { mutableStateOf(opId()) }
    val nearest = remember(model, now) { model.near(now) }
    val gap = nearest?.let { Duration.between(now, it.start()).toMinutes() }
    Stack {
        Tag("คำสั่งในเครื่อง • " + titles[context])
        val hint =
            when {
                gap != null && gap in 6..60 ->
                    "ก่อนนัด ${nearest.text("startTime")} มี $gap นาที ยังไม่รวมเวลาเดินทาง จะยืดตัว 5 นาทีหรือพักก่อนดีคะ"
                context in listOf("food", "workout", "health", "progress") ->
                    when (context) {
                        "food" -> "พิมพ์ “กินแล้ว ข้าวต้ม 250 kcal” หรือถาม “อาหารวันนี้” ได้นะคะ"
                        "workout" -> "ลองถาม “การฝึกวันนี้” เพื่อดูตาราง Femboy ค่ะ"
                        "health" -> "พิมพ์ “เดินแล้ว 3000 ก้าว” เพื่อบันทึกยอดรวมวันนี้ค่ะ"
                        else -> "พิมพ์ “สรุปสัปดาห์” เพื่อทบทวนกันค่ะ"
                    }
                context == "finance" -> "พิมพ์ “จ่ายค่าเน็ตแล้ว 599 บาท” เพื่อร่างรายจ่ายได้ค่ะ"
                context == "plan" -> "ลองพิมพ์ “พรุ่งนี้เก้าโมงเตือนส่งงาน” ดูนะคะ"
                else -> "บอกเบต้าได้เลยค่ะ เช่น ดื่มน้ำไป 2 ขวด ขวดละ 600 มล."
            }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Portrait("chat", slot, 92)
            Text(hint, Modifier.weight(1f))
        }
        PushInbox()
        Entry("ข้อความถึงเบต้า", message) {
            message = it
            operation = opId()
        }
        Action("ส่ง") {
            if (message.isNotBlank()) d.send(message, LocalDateTime.now(), operation = operation)
        }
        if (message.isNotBlank()) {
            ServiceButton(d, Feature.CHAT, message)
            ServiceButton(d, Feature.SEARCH, message)
        }
        @OptIn(ExperimentalLayoutApi::class)
        FlowRow(Modifier.fillMaxWidth()) {
            listOf("ตารางวันนี้", "สรุปสัปดาห์", "อาหารวันนี้", "ท่านั่งยังไง", "แต่งตัวยังไง")
                .forEach { label -> Link(label) { d.send(label, LocalDateTime.now()) } }
        }
        Tag("กล่องข้อความ • คำตอบล่าสุด")
        Text(prefs["reply"] ?: "ยังไม่มีข้อความ")

        Text("การเงินและการเปลี่ยนนัดจะถามก่อนบันทึกเสมอ")
    }
}

@Composable
fun Profile(d: Desk, prefs: Prefs, go: Go) {
    var name by draft(d, "name")
    var goal by draft(d, "goal")
    Stack {
        Title("สมุดของฉัน")
        Text("กรอกเมื่ออยากให้เบต้าจำไว้ในเครื่อง ลบข้อความเพื่อลืมได้ค่ะ")
        Entry("ชื่อเล่น", name) { name = it }
        Entry("เป้าหมาย", goal) { goal = it }
        Choices(listOf("ระบบ", "สว่าง", "มืด"), prefs["theme"] ?: "ระบบ") { d.setting("theme", it) }
        Link("ตู้เสื้อผ้า • ทุกลุค") { go("closet") }
        Tag("ทางลัด • แตะเพื่อปักหรือเอาออก")
        val pins = (prefs["pins"] ?: "water,workout,food").split(",").filter { it in modules }
        Choices(modules.map { (if (it in pins) "✓ " else "") + titles[it] }) { s ->
            val key = modules.first { titles[it] == s.removePrefix("✓ ") }
            d.setting("pins", (if (key in pins) pins - key else pins + key).joinToString(","))
        }
        Title("ความเป็นส่วนตัว")
        val remember = prefs["history"] == "1"
        Link(if (remember) "ปิดการเก็บประวัติคำสั่ง" else "เก็บประวัติคำสั่งในเครื่อง") {
            d.setting("history", if (remember) "0" else "1")
        }
        val quick = prefs["quick"] == "1"
        Choices(
            listOf("ถามทุกครั้ง", "บันทึกน้ำด่วน"),
            if (quick) "บันทึกน้ำด่วน" else "ถามทุกครั้ง",
        ) {
            d.setting("quick", if (it == "ถามทุกครั้ง") "0" else "1")
        }
        ServiceSettings(d, prefs)
        Action("สำรองและย้ายข้อมูล") { go("backup") }
    }
}

@Composable
fun BackupScreen(d: Desk, b: Obj, go: Go) {
    var password by remember { mutableStateOf("") }
    var photos by rememberSaveable { mutableStateOf(false) }
    var chat by rememberSaveable { mutableStateOf(false) }
    val plan by d.plan.collectAsStateWithLifecycle()
    val busy by d.busy.collectAsStateWithLifecycle()
    val open =
        rememberLauncherForActivityResult(OpenDocument()) {
            it?.let { uri -> d.preview(uri, password, photos, chat) }
        }
    val save =
        rememberLauncherForActivityResult(CreateDocument("application/octet-stream")) { uri ->
            val request = d.exportRequest
            d.exportRequest = null
            if (uri != null) {
                if (request == null)
                    d.status.value = "กรุณาเลือกรูปแบบและรหัสผ่านใหม่ ยังไม่ได้ส่งออก"
                else d.export(uri, request.first, photos = request.second, chat = request.third)
            }
        }
    var restore by rememberSaveable { mutableStateOf(false) }
    Stack {
        Text(
            "เก็บแอปและไฟล์เดิมไว้จนตรวจยอดครบ • ไฟล์เดิมไม่รวมรูป ตู้เสื้อผ้า แชต รีวิว และค่าตั้งบางอย่าง"
        )
        Text(
            "ไฟล์ JSON อ่านได้โดยทุกคนที่มีไฟล์ ใส่รหัสผ่านอย่างน้อย 10 ตัวเพื่อเข้ารหัส หรือเว้นว่างเพื่อใช้ JSON"
        )
        OutlinedTextField(
            password,
            { password = it },
            Modifier.fillMaxWidth(),
            label = { Text("รหัสผ่านไฟล์") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
        )
        Text("เลือกหมวดส่วนตัวสำหรับนำเข้าและส่งออก")
        Link(if (photos) "✓ รวมรูปย่อ" else "ไม่รวมรูปย่อ") {
            photos = !photos
            d.plan.value = null
        }
        Link(if (chat) "✓ รวมประวัติคำสั่ง" else "ไม่รวมประวัติคำสั่ง") {
            chat = !chat
            d.plan.value = null
        }
        Action("เลือกไฟล์เพื่อดูตัวอย่าง") { open.launch(arrayOf("*/*")) }
        plan?.let { p ->
            val source = p.incoming
            val rows = source.rows("financeEntries").distinctBy { it.text("id") }
            val dates =
                (source.obj("days").keys +
                        rows.map { it.text("date") } +
                        source.rows("appointments").map { it.text("date") } +
                        source.rows("bodyLogs").map { it.text("date") })
                    .sorted()
            var choice by
                remember(p) {
                    mutableStateOf(if (p.preview.conflicts.isEmpty()) "เก็บของเดิม" else "")
                }
            var confirm by remember(p) { mutableStateOf(false) }
            Title("ตรวจไฟล์ก่อนนำเข้า")
            Text(
                "รูปย่อ ${source.rows("betaPhotos").size} • คำสั่ง ${source.rows("betaMessages").size} • ประวัติโค้ช ${source.obj("coachLog").obj("entries").size}"
            )
            Text(
                "วัน ${source.obj("days").size} • นัด ${source.rows("appointments").size} • ปลุก ${source.rows("alarms").size} • สัดส่วน ${source.rows("bodyLogs").size}"
            )
            if (dates.isNotEmpty()) Text(dates.first() + " – " + dates.last())
            Text(
                "การเงิน ${rows.size} รายการ • รับ " +
                    money(
                        rows.filter { it.text("type") == "income" }.sumOf { it.number("amount") }
                    ) +
                    " • จ่าย " +
                    money(
                        rows.filter { it.text("type") == "expense" }.sumOf { it.number("amount") }
                    ) +
                    " บาท"
            )
            Text("ซ้ำ ${p.preview.duplicates} • ขัดแย้ง ${p.preview.conflicts.size}")
            var choices by remember(p) { mutableStateOf(emptyMap<String, Boolean>()) }
            var page by remember(p) { mutableIntStateOf(0) }
            if (choice != "แทนที่ทั้งหมวด" && p.preview.conflicts.isNotEmpty()) {
                Text("เลือกข้อยกเว้นทีละรายการ • กำหนดแล้ว ${choices.size}")
                p.preview.conflicts.drop(page).take(5).forEach { path ->
                    Text(path)
                    val labels = listOf("ตามกลุ่ม", "ในเครื่อง", "จากไฟล์")
                    Choices(
                        labels,
                        labels[
                            when (choices[path]) {
                                null -> 0
                                false -> 1
                                true -> 2
                            }],
                    ) {
                        choices =
                            if (it == labels.first()) choices - path
                            else choices + (path to (it == labels.last()))
                        confirm = false
                    }
                }
                if (page > 0) Link("ก่อนหน้า") { page -= 5 }
                if (page + 5 < p.preview.conflicts.size) Link("ถัดไป") { page += 5 }
            }
            Text("รวมข้อมูลโดยเทียบ ID และวันที่ • หากแทนที่ จะล้างเฉพาะหมวดที่ไฟล์ระบุ")
            Choices(listOf("เก็บของเดิม", "ใช้ค่าจากไฟล์", "แทนที่ทั้งหมวด"), choice) {
                choice = it
                confirm = false
            }
            if (choice.isNotBlank() && !busy)
                Action(if (confirm) "ยืนยัน • $choice" else "นำเข้า • $choice") {
                    if (!confirm) confirm = true
                    else d.import(p, choice == "ใช้ค่าจากไฟล์", choice == "แทนที่ทั้งหมวด", choices)
                }
            Link("ยกเลิก") { d.plan.value = null }
        }
        HorizontalDivider()
        Text(
            "ข้อมูลในเครื่อง • ${b.obj("days").size} วัน • การเงิน ${b.rows("financeEntries").size} รายการ"
        )
        if (password.isEmpty() || password.length >= 10)
            Action(if (password.isEmpty()) "ส่งออก JSON ธรรมดา" else "ส่งออกแบบเข้ารหัส") {
                d.exportRequest = Triple(password, photos, chat)
                save.launch("beta-${LocalDate.now()}." + if (password.isEmpty()) "json" else "beta")
            }
        Link(
            if (restore) "ยืนยันแทนที่ข้อมูลปัจจุบันด้วยจุดกู้คืน" else "กู้คืนก่อนการนำเข้าล่าสุด"
        ) {
            if (restore) {
                d.state.value?.let { d.revert(it.revision, true) }
                restore = false
            } else restore = true
        }
        Link("กลับหน้าวันนี้") { go("today") }
    }
}

fun LazyListScope.chatAgenda(model: ReadModel, now: LocalDateTime, d: Desk, go: Go) {
    val list = model.chat(now.toLocalDate())
    if (list.isNotEmpty()) item("agenda") { Title("วันนี้และพรุ่งนี้") }
    items(list, key = { "slot-" + it.text("id") }) { e ->
        Column(Modifier.animateItem(placementSpec = tween(240))) {
            AnimatedContent(e.text("date") + " • " + e.text("startTime"), label = "meeting") {
                Tag(it)
            }
            Link(e.text("title")) {
                d.setting("viewDate", e.text("date"))
                go("plan")
            }
        }
    }
    val messages = model.messages
    if (messages.isNotEmpty()) item("history") { Title("ประวัติคำสั่ง") }
    items(messages, key = { "msg-" + it.text("id") }, contentType = { "chatLine" }) { row ->
        val accent = colors.primary
        Text(
            remember(row, accent) {
                buildAnnotatedString {
                    append(row.text("message"))
                    append("\n")
                    withStyle(
                        SpanStyle(
                            color = accent,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    ) {
                        append(row.text("reply"))
                    }
                }
            }
        )
    }
}
