package app.beta

import java.time.*
import kotlinx.serialization.json.*

// Build once per Room revision. Lists are read-only and never updated in place.
class ReadModel(val snapshot: Snapshot) {
    private val b = snapshot.book

    data class Meeting(val row: Obj, val start: LocalDateTime, val end: LocalDateTime)

    val meetings =
        b.rows("appointments")
            .asSequence()
            .filter { it.text("done") != "true" }
            .map { Meeting(it, it.start(), it.end()) }
            .sortedBy { it.start }
            .toList()
    val days = mutableMapOf<LocalDate, MutableList<Obj>>()
    val collisions = mutableSetOf<String>()
    val messages = b.rows("betaMessages").asReversed()
    val money = b.rows("financeEntries").sortedByDescending { it.text("date") + it.text("time") }
    val categories = money.map { it.text("category") }.distinct()

    init {
        var active: Meeting? = null
        for (item in meetings) {
            val start = item.start.toLocalDate()
            days.getOrPut(start) { mutableListOf() }.add(item.row)
            if (item.end > start.plusDays(1).atStartOfDay())
                days.getOrPut(start.plusDays(1)) { mutableListOf() }.add(item.row)
            if (active != null && item.start < active.end) {
                collisions.add(active.row.text("id"))
                collisions.add(item.row.text("id"))
            }
            if (active == null || active.end < item.end) active = item
        }
    }

    fun next(now: LocalDateTime) =
        meetings.asSequence().filter { it.end > now }.take(4).map { it.row }.toList()

    fun near(now: LocalDateTime) = meetings.firstOrNull { it.start > now }?.row

    fun chat(date: LocalDate) =
        listOf(date, date.plusDays(1)).flatMap { day ->
            val key = day.toString()
            days[day].orEmpty().filter { it.text("date") == key }
        }
}

data class MoneyFilter(
    val date: LocalDate,
    val period: String,
    val category: String,
    val from: String,
    val until: String,
    val search: String,
) {
    val valid =
        from.isNotBlank() &&
            until.isNotBlank() &&
            runCatching { dateKey(from) <= dateKey(until) }.getOrDefault(false)

    fun select(rows: List<Obj>): Balance {
        val month = YearMonth.from(date).toString()
        val today = date.toString()
        var plus = 0L
        var minus = 0L
        val matches =
            rows.filter { e ->
                val whenPaid = e.text("date")
                val ok =
                    when (period) {
                        "เลือกช่วง" -> valid && whenPaid in from..until
                        "วันนี้" -> whenPaid == today
                        "เดือนนี้" -> whenPaid.startsWith(month)
                        else -> true
                    } &&
                        (category == "ทุกหมวด" || category == e.text("category")) &&
                        (search.isBlank() ||
                            listOf("note", "sender", "recipient", "reference", "category").any {
                                e.text(it).contains(search, true)
                            })
                if (ok) {
                    if (e.text("type") == "income") plus += e.number("amount")
                    else minus += e.number("amount")
                }
                ok
            }
        return Balance(matches, plus, minus)
    }
}

data class Balance(val rows: List<Obj>, val plus: Long, val minus: Long)
