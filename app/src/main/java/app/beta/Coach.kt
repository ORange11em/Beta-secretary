package app.beta

import java.time.*
import kotlin.math.roundToInt
import kotlinx.serialization.json.*

data class Move(
    val id: String,
    val title: String,
    val help: String,
    val rest: Int = 0,
    val muscles: String = "",
    val tempo: String = "",
    val cue: String = "",
    val mistakes: String = "",
    val progression: String = "",
)

val strength =
    listOf(
        Move(
            id = "ex-bridge",
            title = "ยกสะโพกกับยางยืด • 15–20 ครั้ง",
            help = "นอนหงาย ชันเข่า คล้องยางเหนือเข่า ดันส้นเท้ายกสะโพกจนลำตัวตรงเป็นเส้นเดียว บีบก้นค้างเล็กน้อยแล้วค่อย ๆ วางลง",
            rest = 60,
            muscles = "ก้นมัดใหญ่ (Gluteus Maximus) • ก้นด้านข้าง (Gluteus Medius)",
            tempo = "ยก 2 วิ • ค้าง 1 วิ • ลง 2 วิ",
            cue = "รู้สึกตึงแน่นที่แก้มก้นทั้งสองข้างและดันเข่าต้านยางออกเบา ๆ ตลอดจังหวะ",
            mistakes = "แอ่นหลังล่างเกินไป หรือวางเท้าห่างก้นจนตึงต้นขาหลังมากกว่าก้น",
            progression = "ลดความยาก: ทำโดยไม่ใช้ยางยืด • เพิ่มความยาก: เพิ่มแรงต้านยางหรือค้างด้านบน 3 วินาที",
        ),
        Move(
            id = "ex-clamshell",
            title = "เปิดเข่าชิดผนัง • 15–20 ครั้งต่อข้าง",
            help = "นอนตะแคงพิงหลังและสะโพกกับผนัง งอเข่าและเท้าชิดกัน เปิดเข่าบนขึ้นช้า ๆ โดยล็อกสะโพกไม่ให้หงายตาม",
            rest = 45,
            muscles = "ก้นด้านข้าง (Gluteus Medius) • กล้ามเนื้อหมุนสะโพกชั้นลึก",
            tempo = "เปิด 2 วิ • ค้าง 1 วิ • ปิด 2 วิ",
            cue = "รู้สึกเมื่อยหนึบที่ขอบก้นด้านข้างของขาบน ขณะที่สะโพกนิ่งติดผนัง",
            mistakes = "บิดเอวหรือหงายสะโพกไปด้านหลังเพื่อเปิดเข่าให้กว้างขึ้น",
            progression = "ลดความยาก: ทำตัวเปล่าไม่ต้องใส่ยาง • เพิ่มความยาก: คล้องยางยืดเหนือเข่า",
        ),
        Move(
            id = "ex-deadbug",
            title = "เดดบั๊ก • 8–10 คู่",
            help = "นอนหงาย ยกขางอเข่าตั้งฉาก เก็บหน้าท้องกดหลังล่างแนบพื้น เหยียดแขนและขาฝั่งตรงข้ามสลับข้างพร้อมหายใจปกติ",
            rest = 45,
            muscles = "แกนกลางลำตัวชั้นลึก (Transversus Abdominis) • หน้าท้องส่วนล่าง",
            tempo = "เหยียด 2 วิ • ค้าง 1 วิ • กลับ 2 วิ",
            cue = "หลังล่างแนบเสื่อตลอดเวลา รู้สึกหน้าท้องล่างเกร็งพยุงตัวไม่ให้หลังแอ่น",
            mistakes = "กลั้นหายใจ หรือหย่อนขาต่ำเกินไปจนหลังล่างลอยจากพื้น",
            progression = "ลดความยาก: แตะส้นเท้าลงพื้นทีละข้าง • เพิ่มความยาก: เหยียดแขนขาให้ใกล้พื้นมากขึ้น",
        ),
        Move(
            id = "ex-retraction",
            title = "นอนหงายบีบสะบักล็อกศอก • 10–12 ครั้ง",
            help = "นอนหงายชันเข่า วางต้นแขนแนบลำตัว งอศอกตั้งฉาก 90 องศา แบะข้อมือออกด้านข้างเล็กน้อย หายใจออกแล้วบีบสะบักทั้งสองข้างเข้าหากันพร้อมกดจมลงเสื่อ ค้าง 5 วินาทีแล้วคลาย",
            rest = 45,
            muscles = "ร่องสะบัก (Rhomboids) • หลังกลาง-ล่าง (Middle & Lower Trapezius) • หมุนข้อไหล่ชั้นลึก",
            tempo = "บีบเข้า 1 วิ • ค้าง 5 วิ • คลาย 2 วิ",
            cue = "รู้สึกเมื่อยตึงหนึบ ๆ ที่ร่องกลางหลังระหว่างสะบักเท่านั้น หัวไหล่ด้านบนและข้างต้องนิ่มผ่อนคลาย",
            mistakes = "ใช้ศอกดันพื้นจนหน้าอกแอ่นลอย หรือเผลอยักไหล่ขึ้นหาหู (ให้ดึงบ่าลงหากระเป๋ากางเกงด้านหลังเสมอ)",
            progression = "ลดความยาก: เหยียดแขนตรงข้างลำตัวหงายฝ่ามือแล้วบีบสะบักเบา ๆ • เพิ่มความยาก: ถือขวดน้ำเล็กในมือขณะบีบสะบักค้างไว้",
        ),
        Move(
            id = "ex-bridge-march",
            title = "สะพานโค้งยกเข่าสลับข้าง • 8–10 คู่",
            help = "นอนหงายชันเข่า ดึงส้นเท้าเข้าใกล้ก้น ดันสะโพกขึ้นจนลำตัวตรง บีบก้นค้างไว้ แล้วหายใจออกค่อย ๆ ยกเข่าเข้าหาอกทีละข้าง ค้าง 1–2 วินาที สลับซ้าย-ขวาโดยไม่ให้สะโพกตกหรือเอียง",
            rest = 60,
            muscles = "ก้นมัดใหญ่ (Gluteus Maximus) • ก้นด้านข้าง (Gluteus Medius) • แกนกลางชั้นลึก (TVA)",
            tempo = "ยกขา 2 วิ • ค้าง 1 วิ • วางลง 2 วิ (ไม่กดเข่า ไม่ทับซี่โครง)",
            cue = "แก้มก้นข้างที่เหยียบพื้นเกร็งแน่นสุด ๆ และหน้าท้องล่างล็อกตัวแน่นไม่ให้เอวบิดไปมา",
            mistakes = "สะโพกตกหรือส่ายซ้าย-ขวาตอนยกขา หรือวางเท้าห่างก้นเกินไปจนตะคริวกินต้นขาหลัง",
            progression = "ลดความยาก: ยกส้นเท้าลอยพ้นพื้นแค่ 2–3 ซม. (Mini March) • เพิ่มความยาก: สวมยางยืดเหนือเข่าหรือยกแขนกอดอก",
        ),
    )
val warmups =
    listOf(
        Move("wu-shoulders", "หมุนไหล่กลับ 15 รอบ", "ปล่อยบ่าสบาย ๆ หมุนไหล่ไปด้านหลังเป็นวงกว้างช้า ๆ เพื่อเปิดอก"),
        Move("wu-catcow", "สลับโก่งและแอ่นหลังเบา ๆ 10 รอบ", "ขยับแนวกระดูกสันหลังช้า ๆ ตามจังหวะลมหายใจ ไม่ฝืนช่วงเจ็บ"),
        Move("wu-bridge", "ยกสะโพกโดยไม่ใช้ยาง 10 ครั้ง", "กระตุ้นกล้ามเนื้อก้นและแกนกลางก่อนเริ่มเซตจริง"),
    )
val stretches =
    listOf(
        Move("cd-trap", "ผ่อนบ่าและยืดคอเบา ๆ", "เอียงศีรษะทีละข้าง ลดไหล่ฝั่งตรงข้ามลงช้า ๆ ค้างข้างละ 20–30 วินาที"),
        Move("cd-chest", "ยืดอกที่วงกบ 30 วินาที", "วางปลายแขนข้างวงกบ ก้าวตัวไปด้านหน้าเบา ๆ จนรู้สึกตึงหน้าอกสบาย"),
        Move("cd-knee", "นอนกอดเข่า 30 วินาที", "นอนหงายกอดเข่าชิดอกเบา ๆ คลายหลังส่วนล่างและหายใจลึก"),
    )
val postureMoves =
    listOf(
        strength[3].copy(id = "pr-retraction", title = "นอนหงายบีบสะบักล็อกศอก 3 เซต"),
        strength[4].copy(id = "pr-bridge-march", title = "สะพานโค้งยกเข่าสลับข้าง 3 เซต"),
        Move("pr-trap", "เอียงคอยืดบ่าเบา ๆ 2 รอบ", "เอียงคอช้า ๆ สลับซ้าย-ขวาโดยไม่ยกบ่าตาม"),
    )
val restMoves =
    listOf(
        Move("rest-stretch", "พักจากโต๊ะและคลายคอไหล่", "ลุกเดินยืดเส้น 2–3 นาที ลดอาการล้าจากท่านั่ง"),
        Move("rest-chest", "ยืดอกสบาย ๆ", "ประสานมือด้านหลังหรือเปิดแขนเบา ๆ คลายไหล่ห่อ"),
        Move("rest-sleep", "เตรียมเวลานอนให้พอ", "ลดแสงจอก่อนนอนเพื่อให้กล้ามเนื้อฟื้นตัวเต็มที่"),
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

fun phase(
    elapsed: Long,
    rounds: Int,
    work: Int = 45,
    recovery: Int = 15,
    moveNames: List<String> = intervals,
): Phase {
    require(work > 0 && recovery > 0 && rounds > 0)
    val names = moveNames.ifEmpty { intervals }
    val cycle = work + recovery
    val seconds = elapsed.coerceAtLeast(0) / 1000
    val round = (seconds / cycle).coerceAtMost(rounds.toLong()).toInt()
    if (round == rounds) return Phase("ครบแล้วค่ะ", 0, rounds, true)
    val within = seconds % cycle
    return if (within >= work) Phase("พัก", cycle - within, round, false)
    else Phase(names[round % names.size], work - within, round, false)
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
