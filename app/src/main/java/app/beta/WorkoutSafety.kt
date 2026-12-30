package app.beta

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject

enum class SymptomSeverity {
    NONE,
    DOMS,
    STOP_TODAY,
    URGENT,
}

data class SymptomOption(
    val id: String,
    val label: String,
    val severity: SymptomSeverity,
    val tagKey: String? = null, // optional mapping to days.<date>.symptoms.<key>
)

val workoutSymptomOptions: List<SymptomOption> =
    listOf(
        // Normal post-workout soreness (DOMS)
        SymptomOption(
            id = "doms",
            label = "ปวดเมื่อยตึงๆ ที่กล้ามเนื้อ 24–48 ชม. หลังฝึก (DOMS)",
            severity = SymptomSeverity.DOMS,
        ),
        // Stop today & rest
        SymptomOption("sharp_joint", "เจ็บแปลบที่ข้อ", SymptomSeverity.STOP_TODAY),
        SymptomOption("swelling", "บวม", SymptomSeverity.STOP_TODAY),
        SymptomOption("numbness", "ชา", SymptomSeverity.STOP_TODAY),
        SymptomOption("radiating_leg", "ปวดร้าวลงขา", SymptomSeverity.STOP_TODAY),
        SymptomOption("rib_pain", "เจ็บซี่โครง", SymptomSeverity.STOP_TODAY, tagKey = "rib"),
        SymptomOption("migraine", "ปวดหัวไมเกรน", SymptomSeverity.STOP_TODAY, tagKey = "migraine"),
        SymptomOption("knee_wound", "เจ็บหรือแผลที่เข่า", SymptomSeverity.STOP_TODAY, tagKey = "knee"),
        // Urgent medical attention
        SymptomOption("chest_tightness", "เจ็บแน่นหน้าอก", SymptomSeverity.URGENT),
        SymptomOption("dizziness", "หน้ามืด", SymptomSeverity.URGENT),
        SymptomOption("short_breath", "หายใจไม่ทัน", SymptomSeverity.URGENT),
    )

data class SymptomEvaluation(
    val severity: SymptomSeverity,
    val title: String,
    val message: String,
    val shouldStopToday: Boolean,
    val showWorriedMascot: Boolean,
)

fun evaluateSymptoms(selectedIds: Set<String>): SymptomEvaluation {
    val chosen = workoutSymptomOptions.filter { it.id in selectedIds }
    val worst = chosen.maxByOrNull { it.severity.ordinal }?.severity ?: SymptomSeverity.NONE
    return when (worst) {
        SymptomSeverity.URGENT ->
            SymptomEvaluation(
                severity = SymptomSeverity.URGENT,
                title = "อาการเร่งด่วน",
                message = "หยุดทันทีและรีบไปพบแพทย์",
                shouldStopToday = true,
                showWorriedMascot = true,
            )
        SymptomSeverity.STOP_TODAY ->
            SymptomEvaluation(
                severity = SymptomSeverity.STOP_TODAY,
                title = "ควรหยุดฝึกวันนี้",
                message =
                    "หยุดฝึกวันนี้ทันที ระบบจะเปลี่ยนวันนี้เป็นวันพัก แนะนำให้ปรึกษาแพทย์หรือนักกายภาพบำบัด",
                shouldStopToday = true,
                showWorriedMascot = true,
            )
        SymptomSeverity.DOMS ->
            SymptomEvaluation(
                severity = SymptomSeverity.DOMS,
                title = "อาการปวดเมื่อยหลังฝึก (DOMS)",
                message = "เป็นเรื่องปกติ มักดีขึ้นเองในไม่กี่วัน ฝึกต่อได้ หรือเลือกระดับเบา",
                shouldStopToday = false,
                showWorriedMascot = false,
            )
        SymptomSeverity.NONE ->
            SymptomEvaluation(
                severity = SymptomSeverity.NONE,
                title = "ไม่มีอาการผิดปกติ",
                message = "พร้อมฝึกตามแผนวันนี้ได้",
                shouldStopToday = false,
                showWorriedMascot = false,
            )
    }
}

fun activeSymptomTags(symptomsObj: Obj): Set<String> =
    listOf("knee", "rib", "migraine")
        .filter { key -> symptomsObj.text(key) !in listOf("", "none") }
        .toSet()

fun matchingCautions(
    exercise: Exercise,
    level: TrainingLevel,
    activeTags: Set<String>,
): List<ExerciseCaution> =
    exercise.cautions.filter { caution ->
        val tagMatches = caution.tag in activeTags
        val variantMatches =
            when (caution.onlyVariant) {
                null -> true
                "progression" -> level == TrainingLevel.PROGRESSION
                "regression" -> level == TrainingLevel.REGRESSION
                else -> true
            }
        tagMatches && variantMatches
    }

data class DeloadStatus(
    val isActive: Boolean,
    val dayOfDeload: Int, // 1..7 when active
    val weeksSinceReset: Int,
    val suggestDeload: Boolean, // >= 4 weeks and < 6 weeks
    val urgentDeload: Boolean, // >= 6 weeks
)

fun computeDeloadStatus(
    today: LocalDate,
    programStartDate: String?,
    lastDeloadStartDate: String?,
): DeloadStatus {
    val start =
        programStartDate?.takeIf { it.isNotBlank() }?.let {
            runCatching { LocalDate.parse(it) }.getOrNull()
        } ?: today
    val lastDeload =
        lastDeloadStartDate?.takeIf { it.isNotBlank() }?.let {
            runCatching { LocalDate.parse(it) }.getOrNull()
        }

    if (lastDeload != null) {
        val daysSinceDeload = ChronoUnit.DAYS.between(lastDeload, today).toInt()
        if (daysSinceDeload in 0..6) {
            return DeloadStatus(
                isActive = true,
                dayOfDeload = daysSinceDeload + 1,
                weeksSinceReset = 0,
                suggestDeload = false,
                urgentDeload = false,
            )
        }
        // After 7 days, deload ends automatically and counter restarts from lastDeload + 7 days
        val resetDate = lastDeload.plusDays(7)
        val weeks = (ChronoUnit.DAYS.between(resetDate, today).coerceAtLeast(0L) / 7L).toInt()
        return DeloadStatus(
            isActive = false,
            dayOfDeload = 0,
            weeksSinceReset = weeks,
            suggestDeload = weeks in 4..5,
            urgentDeload = weeks >= 6,
        )
    }

    val weeks = (ChronoUnit.DAYS.between(start, today).coerceAtLeast(0L) / 7L).toInt()
    return DeloadStatus(
        isActive = false,
        dayOfDeload = 0,
        weeksSinceReset = weeks,
        suggestDeload = weeks in 4..5,
        urgentDeload = weeks >= 6,
    )
}

fun appendSymptomHistory(
    day: Obj,
    dateKey: String,
    selectedIds: Set<String>,
    evaluation: SymptomEvaluation,
    timestampMs: Long = System.currentTimeMillis(),
): Obj {
    val symptomsObj = day.obj("symptoms")
    val existing = (symptomsObj["history"] as? JsonArray)?.toList().orEmpty()
    val labels = workoutSymptomOptions.filter { it.id in selectedIds }.map { it.label }
    val entry = buildJsonObject {
        put("date", JsonPrimitive(dateKey))
        put("severity", JsonPrimitive(evaluation.severity.name))
        put("items", JsonArray(labels.map(::JsonPrimitive)))
        put("summary", JsonPrimitive(evaluation.message))
        put("timestamp", JsonPrimitive(timestampMs))
    }
    var updatedSymptoms = symptomsObj.change("history" to JsonArray(existing + entry))
    workoutSymptomOptions.filter { it.id in selectedIds && it.tagKey != null }.forEach { opt ->
        updatedSymptoms = updatedSymptoms.change(opt.tagKey!! to JsonPrimitive("yes"))
    }
    return day.change("symptoms" to updatedSymptoms)
}

const val SOLEUS_LUNCH_ALARM_ID = "soleus-lunch"
const val SOLEUS_DINNER_ALARM_ID = "soleus-dinner"

fun findSoleusAlarm(book: Obj, id: String, defaultTime: String): Pair<String, Boolean> {
    val row = book.rows("alarms").firstOrNull { it.text("id") == id }
    return if (row != null) {
        row.text("time").ifBlank { defaultTime } to (row.text("enabled") == "true")
    } else {
        defaultTime to false
    }
}

fun upsertSoleusAlarm(book: Obj, id: String, time: String, enabled: Boolean): Obj {
    // Validate HH:mm format via existing Backup.kt timeKey helper
    timeKey(time)
    val existing = book.rows("alarms").filterNot { it.text("id") == id }
    val row = buildJsonObject {
        put("id", JsonPrimitive(id))
        put("time", JsonPrimitive(time))
        put("days", JsonArray((0..6).map(::JsonPrimitive)))
        put("enabled", JsonPrimitive(enabled))
    }
    return book.withRows("alarms", existing + row)
}
