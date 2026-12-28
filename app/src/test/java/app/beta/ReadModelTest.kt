package app.beta

import java.io.File
import java.time.*
import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test

class ReadModelTest {
    val monday = LocalDate.parse("2026-05-04")

    @Test
    fun midnightIsExclusiveAndOverlapMatchesOriginal() {
        var book = blankBook
        for ((hour, mins) in listOf(22 to 120, 23 to 120, 10 to 90, 11 to 30, 17 to 190)) {
            val time = monday.atTime(hour, 0)
            book =
                propose(IntentItem.Event("นัด $hour", time, length = mins.toLong()), book, time)
                    .next
        }
        val model = ReadModel(Snapshot(book, 1))
        assertEquals(5, model.days[monday]!!.size)
        assertEquals("นัด 23", model.days[monday.plusDays(1)]!!.single().text("title"))
        assertEquals(
            book.agenda().filter { book.overlap(it) }.map { it.text("id") }.toSet(),
            model.collisions,
        )
        assertEquals(book.agenda().take(4), model.next(monday.atStartOfDay()))
    }

    @Test
    fun financeUsesExactSatang() {
        val rows =
            (1..500).map { n ->
                buildJsonObject {
                    put("date", monday.toString())
                    put("time", "12:00")
                    put("type", if (n % 2 == 0) "income" else "expense")
                    put("category", "งาน")
                    put("amount", n)
                    put("note", if (n % 2 == 0) "เบต้า" else "อื่น")
                }
            }
        val selected =
            MoneyFilter(monday, "เลือกช่วง", "งาน", monday.toString(), monday.toString(), "เบต้า")
                .select(rows)
        assertEquals(250, selected.rows.size)
        assertEquals(62750L, selected.plus)
        assertEquals(0L, selected.minus)
    }

    @Test
    fun thaiModel() {
        val model =
            Json.parseToJsonElement(File("src/main/assets/thai_intent.json").readText()).jsonObject
        val food = ThaiModel(model.obj("food"))
        assertNull(food.predict("ชาไข่มุก", true))
        assertNull(food.predict("ไข่ต้ม ข้าวสวย", true))
        assertTrue(food.predict("ไข่ต้ม 2 ฟอง", true)!!.contains("78 kcal"))
        assertTrue(
            ThaiModel(model.obj("chat"))
                .predict("ช่วยวางแผนงาน", false)!!
                .contains("เผื่อเวลาเดินทาง")
        )
    }

    @Test
    fun pushDedupeAndValidation() {
        val line = """data: {"id":9,"kind":"reminder"}"""
        assertNull(parseEvent(line, 9))
        assertNull(parseEvent(line, 10))
        assertEquals(PushEvent(9, "reminder"), parseEvent(line, 8))
        assertNull(parseEvent(line.replace("reminder", "command"), 0))
        assertNull(parseEvent(": ping", 0))
        assertThrows(Exception::class.java) { ByteArray(81).inputStream().readSmall(80) }
    }

    @Test
    fun largeAgenda() {
        val rows =
            (0 until 2500).map { i ->
                buildJsonObject {
                    put("id", "demo-$i")
                    put("date", monday.plusDays(i.toLong() / 10).toString())
                    put("startTime", "12:00")
                    put("title", "นัด")
                }
            }
        val b = blankBook.withRows("appointments", rows)
        val index = ReadModel(Snapshot(b, 1))
        assertEquals(250, index.days.size)
        assertEquals(2500, index.collisions.size)
        assertEquals(10, index.days[monday]!!.size)
    }
}
