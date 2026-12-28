package app.beta

import java.time.*
import kotlin.math.roundToInt
import kotlinx.serialization.json.*

data class Move(val id: String, val title: String, val help: String, val rest: Int = 0)

val strength =
    listOf(
        Move(
            "ex-bridge",
            "ยกสะโพกกับยางยืด • 15–20 ครั้ง",
            "นอนหงาย ชันเข่า คล้องยางเหนือเข่า ค่อย ๆ ยกสะโพกจนลำตัวตรง แล้ววางลง",
            60,
        ),
        Move(
            "ex-clamshell",
            "เปิดเข่าชิดผนัง • 15–20 ครั้งต่อข้าง",
            "นอนตะแคง พิงหลังกับผนัง งอเข่า เท้าชิด เปิดเข่าบนช้า ๆ โดยไม่บิดเอว",
            45,
        ),
        Move(
            "ex-deadbug",
            "เดดบั๊ก • 8–10 คู่",
            "นอนหงาย ยกขางอเข่า เก็บหน้าท้องเบา ๆ เหยียดแขนขาตรงข้าม สลับด้าน หายใจตามปกติ",
            45,
        ),
        Move(
            "ex-angels",
            "กางแขนบนพื้น • 8–10 ครั้ง",
            "วางหลังบนพื้น งอศอก ค่อย ๆ เลื่อนแขนเหนือศีรษะในระยะที่สบาย",
            45,
        ),
        Move(
            "ex-birddog",
            "เบิร์ดด็อก • 8–10 คู่",
            "ตั้งสี่ขา แล้วยืดแขนและขาฝั่งตรงข้ามให้ขนานพื้น ค่อย ๆ กลับมาสลับข้าง",
            45,
        ),
    )
val warmups =
    listOf(
        Move("wu-shoulders", "หมุนไหล่กลับ 15 รอบ", ""),
        Move("wu-catcow", "สลับโก่งและแอ่นหลังเบา ๆ 10 รอบ", ""),
        Move("wu-bridge", "ยกสะโพกโดยไม่ใช้ยาง 10 ครั้ง", ""),
    )
val stretches =
    listOf(
        Move("cd-trap", "ผ่อนบ่าและยืดคอเบา ๆ", ""),
        Move("cd-chest", "ยืดอกที่วงกบ 30 วินาที", ""),
        Move("cd-knee", "นอนกอดเข่า 30 วินาที", ""),
    )
val postureMoves =
    listOf(
        Move("pr-angels", "กางแขนบนพื้น 3 เซต", strength[3].help),
        Move("pr-birddog", "เบิร์ดด็อก 3 เซต", strength[4].help),
        Move("pr-trap", "เอียงคอยืดบ่าเบา ๆ 2 รอบ", ""),
    )
val restMoves =
    listOf(
        Move("rest-stretch", "พักจากโต๊ะและคลายคอไหล่", ""),
        Move("rest-chest", "ยืดอกสบาย ๆ", ""),
        Move("rest-sleep", "เตรียมเวลานอนให้พอ", ""),
    )
val intervals = listOf("ก้าวข้างสลับแตะเท้า", "พับเข่าไปด้านหลังสลับเปิดแขน", "เดินเร็วอยู่กับที่")
val programs = linkedMapOf("strength" to "แรงต้าน", "cardio" to "คาร์ดิโอ", "rest" to "วันพัก")

fun routine(date: LocalDate, w: Obj): String =
    w.text("overrideProgramId").takeIf { it in programs }
        ?: when (weekday(date)) {
            0 -> "rest"
            1,
            3,
            5 -> "strength"
            else -> "cardio"
        }

fun setIds(program: String, sets: Int) =
    when (program) {
        "strength" ->
            warmups.map { it.id } +
                strength.flatMap { m -> (1..sets).map { "${m.id}-s$it" } } +
                stretches.map { it.id }
        "cardio" -> postureMoves.map { it.id }
        else -> restMoves.map { it.id }
    }

data class Phase(val name: String, val left: Long, val rounds: Int, val finished: Boolean)

fun phase(elapsed: Long, rounds: Int, work: Int = 45, recovery: Int = 15): Phase {
    require(work > 0 && recovery > 0 && rounds > 0)
    val cycle = work + recovery
    val seconds = elapsed.coerceAtLeast(0) / 1000
    val round = (seconds / cycle).coerceAtMost(rounds.toLong()).toInt()
    if (round == rounds) return Phase("ครบแล้วค่ะ", 0, rounds, true)
    val within = seconds % cycle
    return if (within >= work) Phase("พัก", cycle - within, round, false)
    else Phase(intervals[round % intervals.size], work - within, round, false)
}

data class Nutrients(val kcal: Int = 0, val protein: Int = 0, val sodium: Int = 0) {
    operator fun plus(other: Nutrients) =
        Nutrients(
            Math.addExact(kcal, other.kcal),
            Math.addExact(protein, other.protein),
            Math.addExact(sodium, other.sodium),
        )
}

data class MealOption(val label: String, val facts: Nutrients)

val noodles =
    linkedMapOf(
        "glass" to MealOption("วุ้นเส้น", Nutrients(160, 2, 650)),
        "vermicelli" to MealOption("หมี่ขาว", Nutrients(185, 4, 650)),
        "small" to MealOption("เส้นเล็ก", Nutrients(220, 4, 650)),
    )
val addOns =
    linkedMapOf(
        "extraMeat" to MealOption("เนื้อเพิ่ม", Nutrients(260, 34, 420)),
        "twoEggs" to MealOption("ไข่ต้มคู่", Nutrients(155, 13, 130)),
        "lessCrackling" to MealOption("แคบหมูถุงเล็ก", Nutrients(80, 4, 110)),
    )
val dinners =
    linkedMapOf(
        "setA" to MealOption("ข้าวกล้อง ไก่ ไข่ และนมถั่วเหลือง", Nutrients(700, 60, 680)),
        "setB" to MealOption("ซุปเส้นกับไก่และไข่", Nutrients(550, 50, 790)),
        "setC" to MealOption("แซนด์วิช ไก่ โยเกิร์ตและผลไม้", Nutrients(600, 48, 650)),
        "setD" to MealOption("สลัดหรือยำ ไก่ ไข่ และข้าว", Nutrients(600, 48, 740)),
    )
val savers =
    linkedMapOf(
        "chili" to ("ปรุงด้วยพริกและน้ำส้ม" to 60),
        "sauce" to ("จำกัดซอส" to 80),
        "noFishSauce" to ("งดน้ำปลาเพิ่ม" to 260),
    )

fun totals(n: Obj): Nutrients? {
    val noodle = noodles[n.text("noodle")]
    val dinner = dinners[n.text("dinnerSet")]
    val extras = addOns.filterKeys { n.obj("lunchAddons").text(it) == "true" }.values
    var lunch = extras.fold(noodle?.facts ?: Nutrients()) { a, v -> a + v.facts }
    if (noodle != null) {
        val dry = n.text("lunchStyle") == "dry"
        val saved =
            when (n.text("lunchStyle")) {
                "dry" -> 220
                "soup" -> 180
                else -> 0
            } +
                savers
                    .filterKeys { n.obj("sodiumSaver").text(it) == "true" }
                    .values
                    .sumOf { it.second }
        lunch =
            Nutrients(
                if (dry) maxOf(120, lunch.kcal - 45) else lunch.kcal,
                lunch.protein,
                maxOf(180, lunch.sodium - saved),
            )
    }
    fun Obj.amount(field: String, qty: Double = 1.0): Int {
        val value = (text(field).toDoubleOrNull() ?: 0.0) * qty
        require(value in 0.0..Int.MAX_VALUE.toDouble())
        return value.roundToInt()
    }
    var sum =
        lunch +
            (dinner?.facts ?: Nutrients()) +
            Nutrients(n.amount("extraKcal"), n.amount("extraProtein"), n.amount("extraSodium"))
    var recorded = noodle != null || dinner != null || extras.isNotEmpty() || sum != Nutrients()
    for (group in listOf("extraItems", "scannedMeals")) for (item in n.rows(group)) {
        val count = if (group == "extraItems") item.text("qty").toDoubleOrNull() ?: 1.0 else 1.0
        sum +=
            Nutrients(
                item.amount("kcal", count),
                item.amount("protein", count),
                item.amount("sodium", count),
            )
        recorded =
            recorded || listOf("kcal", "protein", "sodium").any { item.text(it).isNotEmpty() }
    }
    return sum.takeIf { recorded }
}

fun weekReport(b: Obj, end: LocalDate): String {
    val days = (0..6).map { b.day(end.minusDays(it.toLong()).toString()) }
    fun average(label: String, field: String, unit: String, items: List<Obj> = days): String {
        val entries = items.mapNotNull { it.text(field).toLongOrNull() }
        return if (entries.isEmpty()) "$label • ยังไม่ได้บันทึก"
        else "${label}เฉลี่ย ${entries.average().roundToInt()} $unit จาก ${entries.size} วัน"
    }
    val sessions =
        days.count { d ->
            val w = d.obj("workout")
            w.number("cardioRounds") > 0 || w.obj("checks").values.any { it == JsonPrimitive(true) }
        }
    return listOf(
            "ฝึก $sessions วัน",
            average("น้ำ", "waterMl", "มล."),
            average("เดิน", "steps", "ก้าว"),
            average("นอน", "durationMins", "นาที", days.map { it.obj("sleep") }),
        )
        .joinToString("\n")
}
