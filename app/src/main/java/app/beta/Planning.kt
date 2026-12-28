package app.beta

import android.app.AlarmManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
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
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.*
import java.time.*
import kotlinx.coroutines.*
import kotlinx.serialization.json.*

fun LazyListScope.planner(
    d: Desk,
    b: Obj,
    now: LocalDateTime,
    planDate: String?,
    model: ReadModel,
) {
    val visible = planDate ?: now.toLocalDate().toString()
    item("calendar") { Schedule(d, model, now, visible) }
    val start = dateKey(visible).atStartOfDay()
    val rows = model.days[start.toLocalDate()].orEmpty()
    if (rows.isEmpty()) item("clear") { Text("ไม่มีนัดในวันนี้") }
    items(rows, key = { "event" + it.text("id") }) { e ->
        var changing by rememberSaveable { mutableStateOf(false) }
        Column(Modifier.animateItem()) {
            if (e.start() < start) Tag("ต่อจากวันก่อน")
            Timeline(e) { changing = !changing }
            if (e.text("id") in model.collisions) Tag("เวลาชนกัน • แตะนัดเพื่อย้าย")
            if (changing) {
                EventForm(d, now, e, e.text("date"))
                Choices(listOf("เสร็จแล้ว", "ลบนัด")) { s ->
                    d.proposeEdit { book ->
                        val next =
                            if (s == "ลบนัด")
                                book.withRows("appointments", book.rows("appointments") - e)
                            else
                                book.upsert("appointments", e.change("done" to JsonPrimitive(true)))
                        Proposal(s + " • " + e.text("title"), next)
                    }
                }
            }
        }
    }
    item("alarms") {
        model.meetings
            .firstOrNull { it.row.text("title") == "เปลี่ยนท่า" && it.start > now }
            ?.row
            ?.let { next ->
                val min = Duration.between(now, next.start()).toMinutes()
                Tag("พักเปลี่ยนท่าอีก $min นาที • ${next.text("startTime")}")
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
        AlarmPanel(d, now)
    }
    items(b.rows("alarms"), key = { "alarm" + it.text("id") }) { alarm ->
        val enabled = alarm.text("enabled") == "true"
        val expired = alarm.number("once") in 1..System.currentTimeMillis()
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                alarm.text("time") +
                    " • " +
                    alarm.text("label") +
                    " " +
                    (if (alarm["days"].toString() == "[]") "ครั้งเดียว"
                    else "วัน " + alarm["days"]),
                Modifier.weight(1f),
            )
            Link("ลบ") {
                d.proposeEdit { book ->
                    Proposal(
                        "ลบปลุก " + alarm.text("time"),
                        book.withRows("alarms", book.rows("alarms") - alarm),
                    )
                }
            }
            Link(if (enabled && !expired) "ปิด" else "เปิด") {
                d.proposeEdit { book ->
                    val updated =
                        Obj(alarm - "once").change("enabled" to JsonPrimitive(!enabled || expired))
                    Proposal("เปลี่ยนนาฬิกา " + alarm.text("time"), book.upsert("alarms", updated))
                }
            }
        }
    }
    item("export") {
        val save =
            rememberLauncherForActivityResult(CreateDocument("text/calendar")) {
                it?.let { uri -> d.export(uri, "", true) }
            }
        Link("ส่งออกนัดที่ยังเปิดอยู่เป็น .ics") { save.launch("beta-calendar.ics") }
    }
}

@Composable
private fun Schedule(d: Desk, model: ReadModel, now: LocalDateTime, date: String) {
    val selected = dateKey(date)
    var add by rememberSaveable { mutableStateOf(false) }
    val start by d.addMeeting.collectAsStateWithLifecycle()
    LaunchedEffect(start) {
        if (start) {
            add = true
            d.addMeeting.value = false
        }
    }
    val status by d.alarms.collectAsStateWithLifecycle()
    Stack {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Link("‹  7 วัน") { d.setting("viewDate", selected.minusWeeks(1).toString()) }
            Tag(thaiDate(selected))
            Link("7 วัน  ›") { d.setting("viewDate", selected.plusWeeks(1).toString()) }
        }
        val columns =
            if (
                LocalConfiguration.current.screenWidthDp < 360 ||
                    LocalDensity.current.fontScale > 1.35f
            )
                4
            else 7
        for (line in (0..6).chunked(columns)) Row(Modifier.fillMaxWidth()) {
            line.forEach { i ->
                val day = selected.minusDays(selected.dayOfWeek.value - 1L).plusDays(i.toLong())
                val pick = day == selected
                Column(
                    Modifier.weight(1f)
                        .heightIn(min = 48.dp)
                        .semantics {
                            contentDescription = thaiDate(day)
                            this.selected = pick
                        }
                        .background(
                            if (pick) colors.primary else Color.Transparent,
                            RoundedCornerShape(16.dp),
                        )
                        .clickable { d.setting("viewDate", day.toString()) }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    val c = if (pick) colors.onPrimary else colors.onSurface
                    Text(listOf("จ", "อ", "พ", "พฤ", "ศ", "ส", "อา")[i], color = c)
                    Text(day.dayOfMonth.toString(), fontWeight = FontWeight.Bold, color = c)
                    Spacer(
                        Modifier.padding(top = 3.dp)
                            .size(5.dp)
                            .background(
                                if (day in model.days) c else Color.Transparent,
                                CircleShape,
                            )
                    )
                }
            }
        }
        if (selected != now.toLocalDate())
            Link("กลับวันปัจจุบัน") { d.setting("viewDate", now.toLocalDate().toString()) }
        Tag(status)
        Action(if (add) "ปิดฟอร์ม" else "＋  เพิ่มงานหรือนัด") { add = !add }
        if (add) key(date) { EventForm(d, now, null, date) }
        Title("กำหนดการ")
    }
}

@Composable
private fun EventForm(d: Desk, now: LocalDateTime, e: Obj?, date: String) {
    var title by
        if (e == null) draft(d, "event-" + date)
        else rememberSaveable(e) { mutableStateOf(e.text("title")) }
    var day by rememberSaveable { mutableStateOf(date) }
    var time by rememberSaveable { mutableStateOf(e?.text("startTime") ?: "09:00") }
    var length by rememberSaveable {
        mutableStateOf(
            e?.let { Duration.between(it.start(), it.end()).toMinutes().toString() } ?: "30"
        )
    }
    var before by rememberSaveable {
        mutableStateOf(e?.number("remindBeforeMins")?.toString() ?: "0")
    }
    var note by rememberSaveable { mutableStateOf(e?.text("note").orEmpty()) }
    var repeat by rememberSaveable { mutableStateOf("ครั้งเดียว") }
    var category by rememberSaveable { mutableStateOf(e?.text("category") ?: "นัด") }
    Stack {
        if (e == null)
            Choices(listOf("งาน", "นัด", "เวร", "ฝึก", "เตือน"), category) { category = it }
        Entry("ชื่อกิจกรรม", title) { title = it }
        Entry("วันที่ ค.ศ. YYYY-MM-DD", day) { day = it }
        Entry("เริ่ม HH:mm", time) { time = it }
        Entry("ระยะเวลา (นาที)", length) { length = it }
        Entry("เตือนล่วงหน้า (นาที)", before) { before = it }
        Entry("หมายเหตุ", note) { note = it }
        if (e == null)
            Choices(listOf("ครั้งเดียว", "ทุกวัน 7 วัน", "ทุกสัปดาห์ 4 ครั้ง"), repeat) {
                repeat = it
            }
        Action(if (e == null) "ตรวจนัด" else "ตรวจเวลาใหม่") {
            d.proposeEdit(if (e == null) "event-" + date else null) { b ->
                val event =
                    IntentItem.Event(
                        title,
                        dateKey(day).atTime(timeKey(time)),
                        e,
                        category,
                        length.toLong(),
                    )
                val offsets =
                    when (repeat) {
                        "ทุกวัน 7 วัน" -> (0..6).toList()
                        "ทุกสัปดาห์ 4 ครั้ง" -> listOf(0, 7, 14, 21)
                        else -> listOf(0)
                    }
                val lead = before.toLong().also { require(it in 0L..525600L) }
                var model = b
                val summaries =
                    offsets.map { offset ->
                        val change =
                            propose(
                                event.copy(start = event.start.plusDays(offset.toLong())),
                                model,
                                now,
                            )
                        val row =
                            change.next
                                .rows("appointments")
                                .last()
                                .change(
                                    "remindBeforeMins" to JsonPrimitive(lead),
                                    "note" to JsonPrimitive(note),
                                )
                        model = model.upsert("appointments", row)
                        change.summary
                    }
                Proposal(summaries.joinToString("\n") + " • เตือนก่อน $lead นาที", model)
            }
        }
    }
}

@Composable
private fun AlarmPanel(d: Desk, now: LocalDateTime) {
    var time by draft(d, "wake", "07:00")
    var days by rememberSaveable { mutableStateOf("") }
    val context = LocalContext.current
    val permission = rememberLauncherForActivityResult(RequestPermission()) { d.refresh() }
    var bedside by rememberSaveable { mutableStateOf(false) }
    Stack {
        HorizontalDivider()
        Title("นาฬิกาปลุก")
        Text("แจ้งเตือนในเครื่อง • เสียงขึ้นกับช่องแจ้งเตือนและระบบ")
        if (Build.VERSION.SDK_INT >= 33)
            Link("อนุญาตแจ้งเตือน") {
                permission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            }
        if (
            Build.VERSION.SDK_INT >= 31 &&
                !context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
        )
            Link("ตั้งสิทธิ์เตือนตรงเวลา") {
                runCatching {
                    context.startActivity(
                        Intent(
                            Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                            Uri.parse("package:" + context.packageName),
                        )
                    )
                }
            }
        var createAlarm by rememberSaveable { mutableStateOf(false) }
        Link(if (createAlarm) "ปิดฟอร์มปลุก" else "＋  ตั้งปลุกครั้งเดียวหรือซ้ำ") {
            createAlarm = !createAlarm
        }
        if (createAlarm) {
            Entry("เวลา HH:mm", time) { time = it }
            Tag(if (days.isBlank()) "ครั้งเดียว" else "ปลุกซ้ำ")
            val labels = listOf("อา", "จ", "อ", "พ", "พฤ", "ศ", "ส")
            Choices(labels.mapIndexed { i, s -> if (i.toString() in days) "✓ $s" else s }) { s ->
                val i = labels.indexOf(s.removePrefix("✓ ")).toString()
                days = if (i in days) days.replace(i, "") else days + i
            }
            Action("ตรวจเวลาปลุก") {
                d.proposeEdit { book ->
                    val t = timeKey(time)
                    val row = buildJsonObject {
                        put("id", opId())
                        put("time", time)
                        put("label", "ปลุก")
                        put("enabled", true)
                        put("days", JsonArray(days.map { JsonPrimitive(it.digitToInt()) }))
                        if (days.isEmpty()) {
                            var next = now.with(t)
                            if (next <= LocalDateTime.now()) next = next.plusDays(1)
                            put(
                                "once",
                                next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
                            )
                        }
                    }
                    Proposal(
                        "ปลุก $time " + days.map { labels[it.digitToInt()] }.joinToString(),
                        book.upsert("alarms", row),
                    )
                }
            }
        }
        Link(if (bedside) "ปิดข้างเตียง" else "นาฬิกาข้างเตียง") { bedside = !bedside }
        if (bedside)
            androidx.compose.ui.window.Dialog(
                onDismissRequest = { bedside = false },
                properties =
                    androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
            ) {
                val view = LocalView.current
                DisposableEffect(view) {
                    val old = view.keepScreenOn
                    view.keepScreenOn = true
                    onDispose { view.keepScreenOn = old }
                }
                Column(
                    Modifier.fillMaxSize()
                        .background(Color(0xff211927))
                        .safeDrawingPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Portrait("plan", slot(Clock.systemDefaultZone()), 116)
                    Text(thaiDate(now.toLocalDate()), color = Color.White)
                    val size =
                        (minOf(72f, LocalConfiguration.current.screenWidthDp / 4.6f) /
                                LocalDensity.current.fontScale)
                            .sp
                    Text(
                        now.toLocalTime().toString().take(5),
                        fontFamily = FontFamily.Monospace,
                        fontSize = size,
                        lineHeight = size * 1.4f,
                        color = Color(0xffffdbc5),
                    )
                    Text("เปิดหน้าจอค้างไว้", color = Color.White)
                    Action("ปิดข้างเตียง") { bedside = false }
                }
            }
    }
}

fun LazyListScope.finance(
    d: Desk,
    b: Obj,
    now: LocalDateTime,
    prefs: Prefs,
    model: ReadModel,
    filter: MoneyFilter,
    balance: Balance?,
) {
    val rows = model.money
    val valid = filter.valid
    val period = filter.period
    val category = filter.category
    val filtered = balance?.rows.orEmpty()
    item("totals") {
        var query by draft(d, "search")
        var show by rememberSaveable { mutableStateOf(false) }
        val plus = balance?.plus ?: 0L
        val minus = balance?.minus ?: 0L
        Stack {
            Choices(listOf("วันนี้", "เดือนนี้", "ทั้งหมด", "เลือกช่วง"), period) {
                d.setting("period", it)
            }
            if (period == "เลือกช่วง") {
                var a by draft(d, "from")
                var z by draft(d, "until")
                Entry("จาก YYYY-MM-DD", a) { a = it }
                Entry("ถึง YYYY-MM-DD", z) { z = it }
                if (!valid) Tag("ระบุช่วงวันที่ให้ครบ")
            }
            Tag("สุทธิ • $period")
            if (balance == null) Spacer(Modifier.height(72.dp))
            else
                Column {
                    AnimatedContent(plus - minus, label = "balance") { n ->
                        Text(
                            money(n) + " ฿",
                            fontSize = 28.sp,
                            lineHeight = 42.sp,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                    Text("รับ ${money(plus)}  •  จ่าย ${money(minus)}")
                }
            Action(if (show) "ปิดฟอร์ม" else "＋  บันทึกรายการ") { show = !show }
            if (show) {
                key(prefs["financeForm"]) { MoneyForm(d, null, now) }
            }
            Entry("ค้นหารายการ", query) { query = it }
            Choices(listOf("ทุกหมวด") + model.categories, category) { d.setting("filter", it) }
            Tag("พบ ${filtered.size} รายการ")
        }
    }
    items(filtered, key = { it.text("id") }) { row ->
        var detail by rememberSaveable { mutableStateOf(false) }
        Column(Modifier.fillMaxWidth().clickable { detail = !detail }.padding(vertical = 6.dp)) {
            Tag(row.text("date") + "   " + row.text("time"))
            Text(row.text("category") + " • " + row.text("note"))
            Text(
                (if (row.text("type") == "expense") "−" else "+") + money(row.number("amount")),
                fontFamily = FontFamily.Monospace,
            )
            if (detail) {
                Text(
                    listOf("sender", "recipient", "reference")
                        .map { row.text(it) }
                        .filter { it.isNotBlank() }
                        .joinToString(" • ")
                )
                var editing by rememberSaveable { mutableStateOf(false) }
                Link(if (editing) "ปิดการแก้ไข" else "แก้ไขรายการ") { editing = !editing }
                if (editing) key(row) { MoneyForm(d, row, now) }
                Link("ลบรายการ") {
                    d.proposeEdit { book ->
                        Proposal(
                            "ลบ " + money(row.number("amount")) + " บาท",
                            book.withRows("financeEntries", book.rows("financeEntries") - row),
                        )
                    }
                }
            }
        }
    }
}
