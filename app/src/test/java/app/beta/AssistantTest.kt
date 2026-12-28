package app.beta

import java.time.*
import org.junit.Assert.*
import org.junit.Test

class AssistantTest {
    val now = LocalDateTime.parse("2024-02-29T17:30")

    fun say(s: String, b: Obj = blankBook) = propose(parseThai(s, b, now), b, now).next

    @Test
    fun water() {
        val b = say("ดื่มน้ำไป 2 ขวด ขวดละ 600 มล.")
        assertEquals(1200L, b.day("2024-02-29").number("waterMl"))
        val c = say("จริง ๆ ขวดละ 500", b)
        assertEquals(1000L, c.day("2024-02-29").number("waterMl"))
        for (s in
            listOf(
                "ถ้าดื่ม 2 ขวดจะได้เท่าไร",
                "ไม่ได้ดื่มน้ำ 200 มล.",
                "แม่ดื่มน้ำ 200 มล.",
                "จะดื่มน้ำ 200 มล.",
            )) {
            assertTrue(parseThai(s, c, now) is IntentItem.Reply)
        }
    }

    @Test
    fun payment() {
        val b = say("พรุ่งนี้เก้าโมงเตือนจ่ายค่าเน็ต 599 บาท")
        assertEquals("2024-03-01", b.agenda().single().text("date"))
        assertTrue(b.rows("financeEntries").isEmpty())
        assertEquals(
            59900L,
            say("จ่ายค่าเน็ตแล้ว 599 บาท", b).rows("financeEntries").single().number("amount"),
        )
    }

    @Test
    fun move() {
        val b = propose(IntentItem.Event("ฝึก", now), blankBook, now).next
        val c =
            propose(IntentItem.Event("นัด", now.plusDays(1).withHour(8).withMinute(0)), b, now).next
        val result = say("คืนนี้เลิกงานช้า เลื่อนฝึกไปพรุ่งนี้", c)
        assertEquals("08:30", result.agenda().last().text("startTime"))
        assertEquals(c.agenda().last(), result.agenda().first())
    }

    @Test
    fun slots() {
        for ((time, index) in
            listOf("05:30", "08:30", "16:31", "19:01", "22:00").withIndex().map {
                it.value to it.index
            }) {
            val z = ZoneId.of("Asia/Bangkok")
            val c = Clock.fixed(LocalDateTime.parse("2024-02-29T$time").atZone(z).toInstant(), z)
            assertEquals(index, slot(c))
            assertEquals((index + 4) % 5, slot(Clock.offset(c, Duration.ofSeconds(-1))))
            assertEquals(index, slot(Clock.offset(c, Duration.ofSeconds(1))))
        }
        val midnight = Clock.fixed(Instant.parse("2024-03-01T00:00:00Z"), ZoneOffset.UTC)
        assertEquals(4, slot(midnight))
        assertEquals(4, slot(Clock.offset(midnight, Duration.ofSeconds(-1))))
        assertEquals(0, slot(midnight.withZone(ZoneId.of("Asia/Bangkok"))))
    }
}
