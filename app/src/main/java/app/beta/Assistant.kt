package app.beta

import java.time.*
import java.time.format.DateTimeFormatter
import kotlinx.serialization.json.*

fun slot(clock: Clock): Int {
    val minute = LocalTime.now(clock).toSecondOfDay() / 60
    return when (minute) {
        in 330..509 -> 0
        in 510..990 -> 1
        in 991..1140 -> 2
        in 1141..1319 -> 3
        else -> 4
    }
}

fun Obj.upsert(k: String, row: Obj) =
    withRows(k, rows(k).filterNot { it.text("id") == row.text("id") } + row)

fun Obj.start() = LocalDateTime.of(dateKey(text("date")), timeKey(text("startTime")))

fun Obj.end(): LocalDateTime {
    val start = start()
    if (text("endTime").isBlank()) return start.plusMinutes(30)
    val end = start.with(timeKey(text("endTime")))
    return if (end > start) end else end.plusDays(1)
}

fun Obj.agenda() = rows("appointments").filter { it.text("done") != "true" }.sortedBy { it.start() }

fun Obj.overlap(item: Obj) =
    agenda().any {
        it.text("id") != item.text("id") && it.start() < item.end() && it.end() > item.start()
    }

fun Obj.free(date: LocalDate, minutes: Long = 30, exclude: String = ""): LocalDateTime? =
    (16..43)
        .map { date.atStartOfDay().plusMinutes(it * 30L) }
        .firstOrNull { candidate ->
            agenda().none {
                it.text("id") != exclude &&
                    it.start() < candidate.plusMinutes(minutes) &&
                    it.end() > candidate
            }
        }

fun Obj.ical(zone: ZoneId): String {
    val format = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC)
    fun stamp(dt: LocalDateTime) = format.format(dt.atZone(zone).toInstant())
    fun escape(s: String) =
        s.replace("\\", "\\\\")
            .replace("\r", "")
            .replace("\n", "\\n")
            .replace(",", "\\,")
            .replace(";", "\\;")
    return buildList {
            add("BEGIN:VCALENDAR")
            add("VERSION:2.0")
            add("PRODID:-//Beta//Planner//TH")
            for (e in agenda()) {
                add("BEGIN:VEVENT")
                add("UID:" + escape(e.text("id")) + "@beta")
                add("DTSTAMP:" + format.format(Instant.now()))
                add("DTSTART:" + stamp(e.start()))
                add("DTEND:" + stamp(e.end()))
                add("SUMMARY:" + escape(e.text("title")))
                add("END:VEVENT")
            }
            add("END:VCALENDAR")
        }
        .joinToString("\r\n", postfix = "\r\n")
}

sealed interface IntentItem {
    data class Reply(val message: String) : IntentItem

    data class Drink(val count: Int, val ml: Int, val correct: Boolean = false) : IntentItem

    data class Steps(val total: Long) : IntentItem

    data class Meal(val title: String, val calories: Int?) : IntentItem

    data class Payment(
        val note: String,
        val amount: Long,
        val category: String = "บิลและบริการ",
        val income: Boolean = false,
    ) : IntentItem

    data class Event(
        val title: String,
        val start: LocalDateTime,
        val original: Obj? = null,
        val category: String = "งาน",
        val length: Long = 30,
    ) : IntentItem
}

fun satang(input: String): Long {
    require(input.matches(Regex("[0-9]+(\\.[0-9]{1,2})?")))
    return input.toBigDecimal().movePointRight(2).longValueExact().also {
        require(it in 1..9007199254740991L)
    }
}

fun parseThai(raw: String, book: Obj, now: LocalDateTime): IntentItem {
    val s = raw.trim().map { if (it in '๐'..'๙') '0' + (it - '๐') else it }.joinToString("")
    val date = now.toLocalDate()
    val day = book.day(date.toString())
    val last = day.obj("lastDrink")
    if (s in listOf("สวัสดี", "สวัสดีค่ะ", "สวัสดีครับ", "หวัดดี", "เบต้า")) {
        val next = book.agenda().firstOrNull { it.start() >= now }
        return IntentItem.Reply(
            if (next != null)
                "สวัสดีค่ะ นัดถัดไป " +
                    next.text("title") +
                    " วันที่ " +
                    thaiDate(next.start().toLocalDate()) +
                    " " +
                    next.text("startTime")
            else "สวัสดีค่ะ ตารางยังว่าง ลองเพิ่มงานแรกกันไหมคะ"
        )
    }
    if (
        s.contains("ไม่ว่าง") ||
            s == "คืนนี้เลิกงานช้า เลื่อนฝึกไปพรุ่งนี้" ||
            s == "เลื่อนฝึกไปพรุ่งนี้"
    ) {
        val training =
            book.agenda().firstOrNull {
                it.text("date") == date.toString() &&
                    (it.text("category") == "ฝึก" || it.text("title").contains("ฝึก"))
            }
        val moving = s == "คืนนี้เลิกงานช้า เลื่อนฝึกไปพรุ่งนี้" || s == "เลื่อนฝึกไปพรุ่งนี้"
        val length =
            if (moving && training != null)
                Duration.between(training.start(), training.end()).toMinutes()
            else 30L
        val time =
            book.free(date.plusDays(1), length)
                ?: return IntentItem.Reply("พรุ่งนี้ยังไม่เจอช่วงว่าง ลองเลือกวันอื่นนะคะ")
        return if (moving && training != null)
            IntentItem.Event(training.text("title"), time, training, length = length)
        else IntentItem.Reply("พรุ่งนี้ ${time.toLocalTime()} ว่างตามตาราง ยังไม่รวมเวลาเดินทางค่ะ")
    }
    val hypothetical =
        Regex("ถ้า|เท่าไร|เท่าไหร่|ไหม|หรือ|[?？]|จะดื่ม|กี่|อะไร|เมื่อไหร่|ยังไง")
            .containsMatchIn(s)
    if (
        hypothetical ||
            s in
                listOf(
                    "สรุปวันนี้",
                    "สรุปสัปดาห์",
                    "ตารางวันนี้",
                    "ตารางพรุ่งนี้",
                    "การฝึกวันนี้",
                    "อาหารวันนี้",
                )
    ) {
        val target = if ("พรุ่งนี้" in s) date.plusDays(1) else date
        val info = book.day(target.toString())
        val ml =
            Regex("""ขวดละ\s*(\d{1,4})""").find(s)?.groupValues?.get(1)?.toLongOrNull()
                ?: last.number("ml").takeIf { it > 0 }
                ?: book.number("bottleMl")
        val bottles = Regex("""(\d{1,2})\s*ขวด""").find(s)?.groupValues?.get(1)?.toIntOrNull()
        val answer =
            when {
                "สัปดาห์" in s -> weekReport(book, date)
                "สรุปวันนี้" in s -> daySummary(day)
                "นัด" in s || "ตาราง" in s || "งาน" in s ->
                    book
                        .agenda()
                        .filter { it.text("date") == target.toString() }
                        .take(5)
                        .joinToString("\n") { it.text("startTime") + " • " + it.text("title") }
                        .ifBlank { "ยังไม่มีนัดในสมุดวันนี้ค่ะ" }
                "ฝึก" in s ->
                    "ตามตาราง Femboy คือ" +
                        programs.getValue(routine(target, info.obj("workout"))) +
                        "ค่ะ เลือกพักได้เสมอนะคะ"
                "ก้าว" in s ->
                    info.text("steps").takeIf { it.isNotEmpty() }?.plus(" ก้าวค่ะ")
                        ?: "ยังไม่ได้บันทึกจำนวนก้าวค่ะ"
                "อาหาร" in s || "โปรตีน" in s || "แคล" in s ->
                    totals(info.obj("nutrition"))?.let {
                        "รวมจากข้อมูลที่มี ${it.kcal} kcal โปรตีน ${it.protein} กรัมค่ะ"
                    } ?: "ยังไม่มีข้อมูลสารอาหารค่ะ"
                bottles != null && ml > 0 ->
                    "ถ้าขวดละ $ml มล. รวม ${bottles*ml} มล. ค่ะ ยังไม่ได้บันทึก"
                "ขวด" in s -> "ขวดละกี่มิลลิลิตรคะ ยังไม่ได้บันทึก"
                "น้ำ" in s ->
                    info.text("waterMl").takeIf { it.isNotEmpty() }?.plus(" มล. ค่ะ")
                        ?: "ยังไม่ได้บันทึกน้ำค่ะ"
                "แต่งตัว" in s || "ชุด" in s ->
                    "เริ่มจากชุดที่ขยับสบายก่อนค่ะ ถ้ามีนัดทางการ ลองเพิ่มเสื้อคลุมเรียบ ๆ สักตัวนะคะ"
                "บุคลิก" in s || "ท่านั่ง" in s ->
                    "ลองวางเท้าเต็มพื้น คลายไหล่ แล้วพักเปลี่ยนท่าเมื่อเริ่มเมื่อยนะคะ"
                else -> "ยังตอบจากสมุดไม่ได้ค่ะ ลองถามเรื่องตาราง น้ำ อาหาร หรือสรุปสัปดาห์นะคะ"
            }
        return IntentItem.Reply(answer)
    }
    fun match(pattern: String) = Regex(pattern).matchEntire(s)?.groupValues
    match("""(?:วันนี้)?เดิน(?:แล้ว|ไป)?\s*(\d{1,7})\s*ก้าว""")?.let {
        return IntentItem.Steps(it[1].toLong())
    }
    match("""กิน(?:แล้ว|ไป)\s*([^?]+?)\s*(?:(\d{1,5})\s*(?:แคล|kcal))?""")?.let {
        if (!Regex("ไม่|พรุ่งนี้|แทน|เพื่อน|เขา|แม่|พ่อ|อยาก|จะ").containsMatchIn(it[1]))
            return IntentItem.Meal(it[1], it[2].toIntOrNull())
    }
    match("""ดื่มน้ำ(?:ไป|แล้ว)?\s*(\d{1,2})\s*ขวด""")?.let {
        val size = book.number("bottleMl")
        return if (size in 1L..9999L) IntentItem.Drink(it[1].toInt(), size.toInt())
        else IntentItem.Reply("ขวดละกี่มิลลิลิตรคะ เติม “ขวดละ 500 มล.” ต่อท้ายข้อความได้เลยค่ะ")
    }
    match("""ดื่มน้ำ(?:ไป|แล้ว)?\s*(\d{1,2})\s*ขวด\s*ขวดละ\s*(\d{1,4})\s*(?:มล\.?)?""")?.let {
        return IntentItem.Drink(it[1].toInt(), it[2].toInt())
    }
    match("""ดื่มน้ำ(?:ไป|แล้ว)?\s*(\d{1,4})\s*มล\.?""")?.let {
        return IntentItem.Drink(1, it[1].toInt())
    }
    match("""จริง\s*ๆ\s*ขวดละ\s*(\d{1,4})\s*(?:มล\.?)?""")?.let {
        if (last.number("count") in 1..99)
            return IntentItem.Drink(last.number("count").toInt(), it[1].toInt(), true)
    }
    match("""พรุ่งนี้\s*(เก้าโมง|\d\d:\d\d)\s*เตือน\s*(.+)""")?.let {
        val time = if (it[1] == "เก้าโมง") LocalTime.of(9, 0) else timeKey(it[1])
        return IntentItem.Event(it[2], date.plusDays(1).atTime(time), category = "เตือน")
    }
    match("""จ่าย([^\d]+)แล้ว\s*(\d+(?:\.\d{1,2})?)\s*บาท""")?.let {
        if (!Regex("ไม่|แทน|เพื่อน|เขา|แม่|พ่อ").containsMatchIn(it[1]))
            return IntentItem.Payment(it[1].trim(), satang(it[2]))
    }
    return IntentItem.Reply(
        "ยังไม่ได้บันทึกค่ะ ลองบอกว่า “ดื่มน้ำไป 250 มล.” หรือ “พรุ่งนี้เก้าโมงเตือนส่งงาน”"
    )
}

data class Proposal(val summary: String, val next: Obj, val id: String = opId())

fun propose(cmd: IntentItem, book: Obj, now: LocalDateTime): Proposal {
    val date = now.toLocalDate().toString()
    val day = book.day(date)
    val id = opId()
    return when (cmd) {
        is IntentItem.Reply -> error(cmd.message)
        is IntentItem.Drink -> {
            require(cmd.count in 1..99 && cmd.ml in 1..9999)
            val last = day.obj("lastDrink")
            val amount = cmd.count * cmd.ml
            val prior =
                if (cmd.correct) {
                    require(
                        last.number("count") == cmd.count.toLong() &&
                            last.number("total") == day.number("waterMl")
                    )
                    last.number("ml") * cmd.count
                } else 0
            val total = day.number("waterMl") - prior + amount
            require(total in 0..10000000)
            val record = buildJsonObject {
                put("id", if (cmd.correct) last.text("id") else id)
                put("ml", cmd.ml)
                put("count", cmd.count)
                put("total", total)
            }
            Proposal(
                (if (cmd.correct) "แก้รายการล่าสุดเป็น " else "เพิ่มน้ำ ") +
                    "$amount มล. • วันนี้รวม $total มล.",
                book.editDay(
                    date,
                    day.change("waterMl" to JsonPrimitive(total), "lastDrink" to record),
                ),
                id,
            )
        }
        is IntentItem.Steps -> {
            require(cmd.total in 0..10000000)
            Proposal(
                "ตั้งยอดเดินวันนี้จาก ${day.text("steps").ifEmpty{"ยังไม่ได้บันทึก"}} เป็น ${cmd.total} ก้าว",
                book.editDay(date, day.change("steps" to JsonPrimitive(cmd.total))),
                id,
            )
        }
        is IntentItem.Meal -> {
            require(cmd.title.isNotBlank())
            val item = buildJsonObject {
                put("id", id)
                put("name", cmd.title)
                put("kcal", JsonPrimitive(cmd.calories))
                put("time", now.toLocalTime().withNano(0).toString())
            }
            val nutrition = day.obj("nutrition").upsert("extraItems", item)
            Proposal(
                "เพิ่มมื้อ ${cmd.title} • " +
                    (cmd.calories?.let { "$it kcal" } ?: "ยังไม่มีข้อมูลพลังงาน"),
                book.editDay(date, day.change("nutrition" to nutrition)),
                id,
            )
        }
        is IntentItem.Payment -> {
            val row = buildJsonObject {
                put("id", id)
                put("date", date)
                put("time", now.toLocalTime().withNano(0).toString())
                put("amount", cmd.amount)
                put("type", if (cmd.income) "income" else "expense")
                put("note", cmd.note)
                put("category", cmd.category)
                put("createdAt", System.currentTimeMillis())
            }
            val hint =
                if (
                    !cmd.income &&
                        cmd.note.isNotBlank() &&
                        book.agenda().any { cmd.note in it.text("title") }
                )
                    " • มีงานที่อาจตรงกัน ปิดงานได้ที่วางแผน"
                else ""
            Proposal(
                (if (cmd.income) "รับ " else "จ่าย ") +
                    "${money(cmd.amount)} บาท • ${cmd.category} ${cmd.note}$hint",
                book.upsert("financeEntries", row),
                id,
            )
        }
        is IntentItem.Event -> {
            require(cmd.length in 1..1440 && cmd.title.isNotBlank())
            val old = cmd.original
            val event =
                (old
                        ?: buildJsonObject {
                            put("id", id)
                            put("category", cmd.category)
                            put("remindBeforeMins", 0)
                        })
                    .change(
                        "date" to JsonPrimitive(cmd.start.toLocalDate().toString()),
                        "title" to JsonPrimitive(cmd.title),
                        "startTime" to
                            JsonPrimitive(cmd.start.toLocalTime().withNano(0).toString()),
                        "endTime" to
                            JsonPrimitive(
                                cmd.start
                                    .plusMinutes(cmd.length)
                                    .toLocalTime()
                                    .withNano(0)
                                    .toString()
                            ),
                    )
            val previous = old?.let { "${it.text("date")} ${it.text("startTime")} → " }.orEmpty()
            val hint = if (book.overlap(event)) " • เวลาชนกับนัดอื่น" else ""
            Proposal(
                "${cmd.title} • $previous${event.text("date")} ${event.text("startTime")}$hint",
                book.upsert("appointments", event),
                id,
            )
        }
    }
}
