package app.beta

import android.content.Context
import java.time.LocalDate
import kotlin.math.ceil
import kotlin.math.floor
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

const val TRAINING_PROGRAM_ASSET = "training/training_program.json"

enum class TrainingLevel(val label: String) {
    REGRESSION("เบา"),
    NORMAL("ปานกลาง"),
    PROGRESSION("หนัก");

    companion object {
        fun fromLabel(label: String?): TrainingLevel =
            when (label) {
                "เบา" -> REGRESSION
                "หนัก" -> PROGRESSION
                else -> NORMAL
            }
    }
}

data class SpotReductionNote(
    val title: String,
    val summary: String,
    val details: List<String>,
)

data class DeloadRule(
    val title: String,
    val everyWeeksMin: Int,
    val everyWeeksMax: Int,
    val durationDays: Int,
    val setReductionPercentMin: Int,
    val setReductionPercentMax: Int,
    val effortNote: String,
    val rules: List<String>,
)

data class WarmupInfo(
    val description: String,
    val minutesMin: Int,
    val minutesMax: Int,
)

data class CardioCircuit(
    val workSeconds: Int,
    val restSeconds: Int,
    val roundsMin: Int,
    val roundsMax: Int,
    val moveIds: List<String>,
)

data class DaySchedule(
    val weekday: Int, // 0=Sunday .. 6=Saturday (matches weekday(LocalDate) in Backup.kt)
    val dayNameTh: String,
    val type: String, // strength / cardio / rest
    val label: String,
    val groupTitle: String,
    val warmup: WarmupInfo,
    val mainIds: List<String>,
    val cardioCircuit: CardioCircuit?,
    val cooldownIds: List<String>,
    val dailyIds: List<String>,
)

data class TempoPhase(
    val phase: String,
    val secondsMin: Int,
    val secondsMax: Int,
)

data class SideSets(
    val side: String,
    val setsMin: Int,
    val setsMax: Int,
)

data class AsymmetricSides(
    val note: String,
    val sides: List<SideSets>,
)

data class ExerciseVolume(
    val countType: String,
    val setsMin: Int,
    val setsMax: Int,
    val amountMin: Int,
    val amountMax: Int,
    val restSecMin: Int?,
    val restSecMax: Int?,
    val tempo: List<TempoPhase>,
    val speed: String?,
    val finisher: String?,
    val frequency: String,
    val safetyNote: String?,
    val asymmetricSides: AsymmetricSides?,
)

data class ExerciseVariation(
    val description: String,
    val setsMin: Int?,
    val setsMax: Int?,
    val amountMin: Int?,
    val amountMax: Int?,
    val restSecMin: Int?,
    val restSecMax: Int?,
    val tempo: List<TempoPhase>?,
    val equipment: List<String>?,
)

data class ExerciseVariations(
    val regression: ExerciseVariation?,
    val progression: ExerciseVariation?,
    val noEquipment: ExerciseVariation?,
)

data class ExerciseVideo(
    val title: String,
    val url: String,
)

data class ExerciseCaution(
    val tag: String, // "knee" / "rib" / "migraine"
    val label: String,
    val message: String,
    val onlyVariant: String? = null, // e.g. "progression"
)

data class Exercise(
    val id: String,
    val order: Int,
    val category: String,
    val nameTh: String,
    val nameEn: String,
    val legacyIds: List<String>,
    val primaryMuscles: List<String>,
    val secondaryMuscles: List<String>,
    val equipment: List<String>,
    val steps: List<String>,
    val feelTarget: String,
    val commonMistakes: List<String>,
    val volume: ExerciseVolume,
    val variations: ExerciseVariations,
    val videos: List<ExerciseVideo>,
    val searchKeywords: List<String>,
    val cautions: List<ExerciseCaution> = emptyList(),
) {
    val allMuscles: List<String>
        get() = (primaryMuscles + secondaryMuscles).distinct()

    fun requiresEquipment(name: String): Boolean =
        equipment.any { it.contains(name, ignoreCase = true) }

    fun toMove(resolved: ResolvedVolume): Move =
        Move(
            id = id,
            title = "$nameTh • ${resolved.formatTarget()}",
            help = steps.joinToString(" "),
            rest = resolved.restSecMax ?: 0,
            muscles = primaryMuscles.joinToString(" • "),
            tempo = formatTempo(resolved.tempo),
            cue = feelTarget,
            mistakes = commonMistakes.joinToString(" • "),
            progression =
                listOfNotNull(
                        variations.regression?.description,
                        variations.progression?.description,
                    )
                    .joinToString(" • "),
        )
}

data class ResolvedVolume(
    val variantLabel: String,
    val countType: String,
    val setsMin: Int,
    val setsMax: Int,
    val amountMin: Int,
    val amountMax: Int,
    val restSecMin: Int?,
    val restSecMax: Int?,
    val tempo: List<TempoPhase>,
    val equipment: List<String>,
    val note: String?,
) {
    fun formatTarget(): String {
        val setsText = formatRange(setsMin, setsMax)
        val amtText = formatRange(amountMin, amountMax)
        val unit =
            when (countType) {
                "ครั้ง" -> "ครั้ง"
                "ครั้งต่อข้าง" -> "ครั้ง/ข้าง"
                "คู่ซ้ายขวา" -> "คู่"
                "ทำเป็นวินาที" -> "วิ"
                "ค้างเป็นวินาที" -> "วิ"
                "ทำต่อเนื่องเป็นนาที" -> "นาที"
                else -> countType
            }
        return "$setsText × $amtText $unit"
    }

    /** Number of checkable pills for this exercise on a session screen. */
    val interactiveSetCount: Int
        get() =
            when (countType) {
                "ทำเป็นวินาที" -> 1
                else -> setsMax.coerceAtLeast(1)
            }
}

data class DurationEstimate(
    val minMinutes: Int,
    val maxMinutes: Int,
) {
    fun format(): String =
        if (minMinutes == maxMinutes) "$minMinutes นาที" else "$minMinutes–$maxMinutes นาที"
}

data class TrainingProgram(
    val version: Int,
    val programTitle: String,
    val sourceNotice: String,
    val spotReductionNote: SpotReductionNote,
    val categoryDescriptions: Map<String, String>,
    val deload: DeloadRule,
    val weeklySchedule: List<DaySchedule>,
    val exercises: List<Exercise>,
) {
    private val exerciseById: Map<String, Exercise> = exercises.associateBy { it.id }

    fun exercise(id: String): Exercise? = exerciseById[id]

    fun scheduleFor(date: LocalDate, overrideType: String? = null): DaySchedule {
        if (!overrideType.isNullOrBlank()) {
            weeklySchedule.firstOrNull { it.type == overrideType }?.let { return it }
        }
        val dayIdx = weekday(date)
        return weeklySchedule.firstOrNull { it.weekday == dayIdx } ?: weeklySchedule.first()
    }

    fun groupStrength(): List<Exercise> = exercises.filter { it.category == "เวท" }

    fun groupCardio(): List<Exercise> = exercises.filter { it.category == "คาร์ดิโอ" }

    fun groupDailyAndStretch(): List<Exercise> =
        exercises.filter { it.category == "ระหว่างวัน" || it.category == "ยืดเหยียด" }

    fun resolveVolume(
        exercise: Exercise,
        level: TrainingLevel,
        noEquipment: Boolean,
        deloadActive: Boolean = false,
    ): ResolvedVolume {
        val base = exercise.volume
        val needsFallback = noEquipment && exercise.equipment.any { it in OPTIONAL_EQUIPMENT }
        val chosenVariant: Pair<String, ExerciseVariation>? =
            when {
                needsFallback && exercise.variations.noEquipment != null ->
                    "ไม่มีอุปกรณ์" to exercise.variations.noEquipment
                level == TrainingLevel.REGRESSION && exercise.variations.regression != null ->
                    "แบบง่าย" to exercise.variations.regression
                level == TrainingLevel.PROGRESSION && exercise.variations.progression != null ->
                    "แบบยาก" to exercise.variations.progression
                else -> null
            }

        val variant = chosenVariant?.second
        val baseSetsMin = variant?.setsMin ?: base.setsMin
        val baseSetsMax = variant?.setsMax ?: base.setsMax
        val (setsMin, setsMax) =
            if (deloadActive && exercise.category == "เวท") {
                2 to 2
            } else if (deloadActive && exercise.category == "คาร์ดิโอ") {
                3 to 3
            } else {
                baseSetsMin to baseSetsMax
            }
        val label =
            when {
                deloadActive && exercise.category in setOf("เวท", "คาร์ดิโอ") -> "สัปดาห์พัก"
                else -> chosenVariant?.first ?: "ปกติ"
            }
        return ResolvedVolume(
            variantLabel = label,
            countType = base.countType,
            setsMin = setsMin,
            setsMax = setsMax,
            amountMin = variant?.amountMin ?: base.amountMin,
            amountMax = variant?.amountMax ?: base.amountMax,
            restSecMin = variant?.restSecMin ?: base.restSecMin,
            restSecMax = variant?.restSecMax ?: base.restSecMax,
            tempo = variant?.tempo ?: base.tempo,
            equipment = variant?.equipment ?: exercise.equipment,
            note = variant?.description,
        )
    }

    /**
     * Computes an estimated workout duration range from warmup minutes, sets, reps/seconds,
     * tempo phases, and rest periods in this JSON. Never uses hardcoded schedule times.
     */
    fun estimateDuration(
        schedule: DaySchedule,
        level: TrainingLevel,
        noEquipment: Boolean,
        deloadActive: Boolean = false,
    ): DurationEstimate {
        var minSec = schedule.warmup.minutesMin * 60
        var maxSec = schedule.warmup.minutesMax * 60

        val circuit = schedule.cardioCircuit
        if (schedule.type == "cardio" && circuit != null) {
            val movesCount = circuit.moveIds.size.coerceAtLeast(1)
            val cycleSec = circuit.workSeconds + circuit.restSeconds
            val (rMin, rMax) =
                if (deloadActive) {
                    3 to 3
                } else {
                    when (level) {
                        TrainingLevel.REGRESSION -> 3 to maxOf(3, circuit.roundsMin - 1)
                        TrainingLevel.NORMAL -> circuit.roundsMin to circuit.roundsMax
                        TrainingLevel.PROGRESSION -> circuit.roundsMax to (circuit.roundsMax + 1)
                    }
                }
            minSec += rMin * movesCount * cycleSec
            maxSec += rMax * movesCount * cycleSec
        } else {
            schedule.mainIds.forEach { id ->
                val ex = exercise(id) ?: return@forEach
                val v = resolveVolume(ex, level, noEquipment, deloadActive)
                val (exMin, exMax) = estimateExerciseSeconds(v, ex.volume.asymmetricSides)
                minSec += exMin
                maxSec += exMax
            }
        }

        schedule.cooldownIds.forEach { id ->
            val ex = exercise(id) ?: return@forEach
            val v = resolveVolume(ex, level, noEquipment, deloadActive)
            val (exMin, exMax) = estimateExerciseSeconds(v, ex.volume.asymmetricSides)
            minSec += exMin
            maxSec += exMax
        }

        val minMin = floor(minSec / 60.0).toInt().coerceAtLeast(1)
        val maxMin = ceil(maxSec / 60.0).toInt().coerceAtLeast(minMin)
        return DurationEstimate(minMin, maxMin)
    }

    /** Session check IDs for a day schedule (matching legacy `<id>-s<n>` convention). */
    fun sessionCheckIds(
        schedule: DaySchedule,
        level: TrainingLevel,
        noEquipment: Boolean,
        deloadActive: Boolean = false,
    ): List<String> {
        val ids = mutableListOf<String>()
        schedule.mainIds.forEach { id ->
            val ex = exercise(id) ?: return@forEach
            val v = resolveVolume(ex, level, noEquipment, deloadActive)
            val count = v.interactiveSetCount
            if (count <= 1) ids += ex.id else (1..count).forEach { ids += "${ex.id}-s$it" }
        }
        schedule.cooldownIds.forEach { id ->
            val ex = exercise(id) ?: return@forEach
            val v = resolveVolume(ex, level, noEquipment, deloadActive)
            val count = v.interactiveSetCount
            if (count <= 1) ids += ex.id else (1..count).forEach { ids += "${ex.id}-s$it" }
        }
        return ids
    }

    fun resolveCheckTitle(checkId: String): String {
        val baseId = checkId.substringBefore("-s")
        val setSuffix =
            Regex("-s(\\d+)$").find(checkId)?.groupValues?.get(1)?.let { " (เซต $it)" }.orEmpty()
        exerciseById[baseId]?.let { return it.nameTh + setSuffix }
        exercises.firstOrNull { baseId in it.legacyIds }?.let { return it.nameTh + setSuffix }
        legacyExerciseTitles[baseId]?.let { return it + setSuffix }
        return checkId
    }

    companion object {
        val OPTIONAL_EQUIPMENT = setOf("ยางยืด", "วงกบประตู")
    }
}

private fun estimateExerciseSeconds(
    v: ResolvedVolume,
    asymmetric: AsymmetricSides?,
): Pair<Int, Int> {
    val (setsMin, setsMax) =
        if (asymmetric != null && asymmetric.sides.isNotEmpty()) {
            asymmetric.sides.sumOf { it.setsMin } to asymmetric.sides.sumOf { it.setsMax }
        } else {
            v.setsMin to v.setsMax
        }

    val perSetWorkMin: Int
    val perSetWorkMax: Int
    when (v.countType) {
        "ทำเป็นวินาที",
        "ค้างเป็นวินาที" -> {
            perSetWorkMin = v.amountMin
            perSetWorkMax = v.amountMax
        }
        "ทำต่อเนื่องเป็นนาที" -> {
            perSetWorkMin = v.amountMin * 60
            perSetWorkMax = v.amountMax * 60
        }
        else -> {
            val sideMultiplier =
                if (v.countType == "ครั้งต่อข้าง" || v.countType == "คู่ซ้ายขวา") 2 else 1
            val tempoMin = if (v.tempo.isEmpty()) 3 else v.tempo.sumOf { it.secondsMin }
            val tempoMax = if (v.tempo.isEmpty()) 5 else v.tempo.sumOf { it.secondsMax }
            perSetWorkMin = v.amountMin * tempoMin * sideMultiplier
            perSetWorkMax = v.amountMax * tempoMax * sideMultiplier
        }
    }

    val restMin = v.restSecMin ?: 0
    val restMax = v.restSecMax ?: 0
    val totalMin = setsMin * perSetWorkMin + maxOf(0, setsMin - 1) * restMin
    val totalMax = setsMax * perSetWorkMax + maxOf(0, setsMax - 1) * restMax
    return totalMin to totalMax
}

fun formatRange(min: Int, max: Int, suffix: String = ""): String =
    if (min == max) "$min$suffix" else "$min–$max$suffix"

fun formatTempo(tempo: List<TempoPhase>): String =
    tempo.joinToString(" / ") { "${it.phase} ${formatRange(it.secondsMin, it.secondsMax)} วิ" }

fun formatRest(min: Int?, max: Int?): String =
    when {
        min == null || max == null -> "ตามสบาย"
        else -> "พัก ${formatRange(min, max)} วิ"
    }

/** Legacy titles preserved so old workout history from Beta-secretary and Orange-Fit stays accurate. */
val legacyExerciseTitles: Map<String, String> =
    mapOf(
        "ex-bridge" to "ยกสะโพกกับยางยืด",
        "ex-clamshell" to "เปิดเข่าชิดผนัง",
        "ex-deadbug" to "เดดบั๊ก",
        "ex-retraction" to "นอนหงายบีบสะบักล็อกศอก",
        "ex-bridge-march" to "สะพานโค้งยกเข่าสลับข้าง",
        "ex-angels" to "Supine Floor Angels",
        "ex-birddog" to "Quadruped Bird-Dog",
        "wu-shoulders" to "หมุนไหล่กลับ 15 รอบ",
        "wu-catcow" to "สลับโก่งและแอ่นหลังเบา ๆ 10 รอบ",
        "wu-bridge" to "ยกสะโพกโดยไม่ใช้ยาง 10 ครั้ง",
        "cd-trap" to "ผ่อนบ่าและยืดคอเบา ๆ",
        "cd-chest" to "ยืดอกที่วงกบ",
        "cd-knee" to "นอนกอดเข่า",
        "pr-retraction" to "นอนหงายบีบสะบักล็อกศอก",
        "pr-bridge-march" to "สะพานโค้งยกเข่าสลับข้าง",
        "pr-angels" to "Supine Floor Angels",
        "pr-birddog" to "Quadruped Bird-Dog",
        "pr-trap" to "เอียงคอยืดบ่าเบา ๆ",
        "rest-stretch" to "พักจากโต๊ะและคลายคอไหล่",
        "rest-chest" to "ยืดอกสบาย ๆ",
        "rest-sleep" to "เตรียมเวลานอนให้พอ",
        "c-sidestep" to "ก้าวข้างสลับแตะเท้าต้านยาง",
        "c-buttkicks" to "พับเข่าไปด้านหลังสลับเปิดแขน",
        "c-march" to "เดินเร็วอยู่กับที่บนเสื่อ",
    )

object TrainingProgramStore {
    @Volatile private var cached: TrainingProgram? = null

    fun get(context: Context): TrainingProgram {
        cached?.let { return it }
        synchronized(this) {
            cached?.let { return it }
            val raw =
                context.assets.open(TRAINING_PROGRAM_ASSET).bufferedReader(Charsets.UTF_8).use {
                    it.readText()
                }
            return parseTrainingProgram(raw).also { cached = it }
        }
    }
}

fun parseTrainingProgram(rawJson: String): TrainingProgram {
    val root = Json.parseToJsonElement(rawJson).jsonObject

    val spot = root.getValue("spotReductionNote").jsonObject
    val deloadObj = root.getValue("deload").jsonObject
    val categoriesObj = root.getValue("categoryDescriptions").jsonObject

    return TrainingProgram(
        version = root.reqInt("version"),
        programTitle = root.reqString("programTitle"),
        sourceNotice = root.optString("sourceNotice").orEmpty(),
        spotReductionNote =
            SpotReductionNote(
                title = spot.reqString("title"),
                summary = spot.reqString("summary"),
                details = spot.reqStringList("details"),
            ),
        categoryDescriptions = categoriesObj.mapValues { it.value.jsonPrimitive.content },
        deload =
            DeloadRule(
                title = deloadObj.reqString("title"),
                everyWeeksMin = deloadObj.reqInt("everyWeeksMin"),
                everyWeeksMax = deloadObj.reqInt("everyWeeksMax"),
                durationDays = deloadObj.reqInt("durationDays"),
                setReductionPercentMin = deloadObj.reqInt("setReductionPercentMin"),
                setReductionPercentMax = deloadObj.reqInt("setReductionPercentMax"),
                effortNote = deloadObj.reqString("effortNote"),
                rules = deloadObj.reqStringList("rules"),
            ),
        weeklySchedule =
            root.getValue("weeklySchedule").jsonArray.map { el ->
                val o = el.jsonObject
                val wu = o.getValue("warmup").jsonObject
                val circuit =
                    o.optObj("cardioCircuit")?.let { c ->
                        CardioCircuit(
                            workSeconds = c.reqInt("workSeconds"),
                            restSeconds = c.reqInt("restSeconds"),
                            roundsMin = c.reqInt("roundsMin"),
                            roundsMax = c.reqInt("roundsMax"),
                            moveIds = c.reqStringList("moveIds"),
                        )
                    }
                DaySchedule(
                    weekday = o.reqInt("weekday"),
                    dayNameTh = o.reqString("dayNameTh"),
                    type = o.reqString("type"),
                    label = o.reqString("label"),
                    groupTitle = o.reqString("groupTitle"),
                    warmup =
                        WarmupInfo(
                            description = wu.reqString("description"),
                            minutesMin = wu.reqInt("minutesMin"),
                            minutesMax = wu.reqInt("minutesMax"),
                        ),
                    mainIds = o.reqStringList("mainIds"),
                    cardioCircuit = circuit,
                    cooldownIds = o.reqStringList("cooldownIds"),
                    dailyIds = o.reqStringList("dailyIds"),
                )
            },
        exercises =
            root.getValue("exercises").jsonArray.map { el ->
                val o = el.jsonObject
                val v = o.getValue("volume").jsonObject
                val vars = o.getValue("variations").jsonObject
                Exercise(
                    id = o.reqString("id"),
                    order = o.reqInt("order"),
                    category = o.reqString("category"),
                    nameTh = o.reqString("nameTh"),
                    nameEn = o.reqString("nameEn"),
                    legacyIds = o.optStringList("legacyIds"),
                    primaryMuscles = o.reqStringList("primaryMuscles"),
                    secondaryMuscles = o.reqStringList("secondaryMuscles"),
                    equipment = o.reqStringList("equipment"),
                    steps = o.reqStringList("steps"),
                    feelTarget = o.reqString("feelTarget"),
                    commonMistakes = o.reqStringList("commonMistakes"),
                    volume =
                        ExerciseVolume(
                            countType = v.reqString("countType"),
                            setsMin = v.reqInt("setsMin"),
                            setsMax = v.reqInt("setsMax"),
                            amountMin = v.reqInt("amountMin"),
                            amountMax = v.reqInt("amountMax"),
                            restSecMin = v.optInt("restSecMin"),
                            restSecMax = v.optInt("restSecMax"),
                            tempo = parseTempoList(v.optArray("tempo")),
                            speed = v.optString("speed"),
                            finisher = v.optString("finisher"),
                            frequency = v.reqString("frequency"),
                            safetyNote = v.optString("safetyNote"),
                            asymmetricSides =
                                v.optObj("asymmetricSides")?.let { asym ->
                                    AsymmetricSides(
                                        note = asym.reqString("note"),
                                        sides =
                                            asym.getValue("sides").jsonArray.map { s ->
                                                val so = s.jsonObject
                                                SideSets(
                                                    side = so.reqString("side"),
                                                    setsMin = so.reqInt("setsMin"),
                                                    setsMax = so.reqInt("setsMax"),
                                                )
                                            },
                                    )
                                },
                        ),
                    variations =
                        ExerciseVariations(
                            regression = vars.optObj("regression")?.let(::parseVariation),
                            progression = vars.optObj("progression")?.let(::parseVariation),
                            noEquipment = vars.optObj("noEquipment")?.let(::parseVariation),
                        ),
                    videos =
                        o.optArray("videos")?.map { ve ->
                            val vo = ve.jsonObject
                            ExerciseVideo(title = vo.reqString("title"), url = vo.reqString("url"))
                        }.orEmpty(),
                    searchKeywords = o.reqStringList("searchKeywords"),
                    cautions =
                        o.optArray("cautions")?.map { ce ->
                            val co = ce.jsonObject
                            ExerciseCaution(
                                tag = co.reqString("tag"),
                                label = co.reqString("label"),
                                message = co.reqString("message"),
                                onlyVariant = co.optString("onlyVariant"),
                            )
                        }.orEmpty(),
                )
            },
    )
}

private fun parseVariation(o: JsonObject): ExerciseVariation =
    ExerciseVariation(
        description = o.reqString("description"),
        setsMin = o.optInt("setsMin"),
        setsMax = o.optInt("setsMax"),
        amountMin = o.optInt("amountMin"),
        amountMax = o.optInt("amountMax"),
        restSecMin = o.optInt("restSecMin"),
        restSecMax = o.optInt("restSecMax"),
        tempo = o.optArray("tempo")?.let(::parseTempoList),
        equipment = o.optStringListOrNull("equipment"),
    )

private fun parseTempoList(arr: JsonArray?): List<TempoPhase> =
    arr?.map { el ->
        val o = el.jsonObject
        TempoPhase(
            phase = o.reqString("phase"),
            secondsMin = o.reqInt("secondsMin"),
            secondsMax = o.reqInt("secondsMax"),
        )
    }.orEmpty()

private fun JsonObject.reqString(key: String): String =
    getValue(key).jsonPrimitive.content

private fun JsonObject.optString(key: String): String? =
    (get(key) as? JsonPrimitive)?.takeUnless { it is JsonNull }?.contentOrNull

private fun JsonObject.reqInt(key: String): Int =
    getValue(key).jsonPrimitive.int

private fun JsonObject.optInt(key: String): Int? =
    (get(key) as? JsonPrimitive)?.takeUnless { it is JsonNull }?.int

private fun JsonObject.optObj(key: String): JsonObject? =
    get(key) as? JsonObject

private fun JsonObject.optArray(key: String): JsonArray? =
    get(key) as? JsonArray

private fun JsonObject.reqStringList(key: String): List<String> =
    getValue(key).jsonArray.map { it.jsonPrimitive.content }

private fun JsonObject.optStringList(key: String): List<String> =
    (get(key) as? JsonArray)?.map { it.jsonPrimitive.content }.orEmpty()

private fun JsonObject.optStringListOrNull(key: String): List<String>? =
    (get(key) as? JsonArray)?.map { it.jsonPrimitive.content }
