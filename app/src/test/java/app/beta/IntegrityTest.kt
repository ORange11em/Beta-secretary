package app.beta

import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test

class IntegrityTest {
    private val now = LocalDateTime.parse("2024-12-31T23:30:00")
    private val legacy =
        javaClass.getResourceAsStream("/legacy.json")!!.use { decodeBook(it.bounded()) }

    @Test
    fun movingByCategoryDoesNotShiftUnrelatedEvents() {
        val original =
            propose(IntentItem.Event("ยืดตัว", now, category = "ฝึก"), blankBook, now).next
        val cmd = parseThai("เลื่อนฝึกไปพรุ่งนี้", original, now)
        val result = propose(cmd, original, now)
        assertEquals("2025-01-01", result.next.agenda().single().text("date"))
        assertEquals(
            original.agenda().single().text("id"),
            result.next.agenda().single().text("id"),
        )
        assertTrue(result.summary.contains("2024-12-31"))
        assertEquals(original, decodeBook(exportBook(original)))
    }

    @Test
    fun calendarEscapesInputAndUsesUtc() {
        val event = IntentItem.Event("ทดลอง,ทดสอบ\r\nEND:VEVENT", now)
        val ics = propose(event, blankBook, now).next.ical(ZoneId.of("Asia/Bangkok"))
        assertTrue(ics.contains("DTSTART:20241231T163000Z"))
        assertTrue(ics.contains("DTEND:20241231T170000Z"))
        assertEquals(1, ics.lines().count { it == "END:VEVENT" })
    }

    @Test
    fun explicitZeroNullAndAbsentDoNotCollapse() {
        val input =
            legacy
                .editDay("2024-03-01", buildJsonObject { put("waterMl", JsonNull) })
                .editDay("2024-03-02", buildJsonObject { put("waterMl", 0) })
                .editDay("2024-03-03", empty)
        val new = decodeBook(exportBook(input))
        assertSame(JsonNull, new.day("2024-03-01")["waterMl"])
        assertEquals(JsonPrimitive(0), new.day("2024-03-02")["waterMl"])
        assertFalse(new.day("2024-03-03").containsKey("waterMl"))
        assertEquals(input, merge(new, input).data)
    }

    @Test
    fun partialReplaceKeepsMissingCategories() {
        val replacement = merge(legacy, blankBook, replace = true)
        assertEquals(legacy.rows("financeEntries"), replacement.data.rows("financeEntries"))
        assertEquals(legacy.rows("appointments"), replacement.data.rows("appointments"))
        assertEquals(legacy.obj("coachLog"), replacement.data.obj("coachLog"))
        assertTrue(replacement.data.obj("days").isEmpty())
    }

    @Test
    fun thaiDigitsAndMoneyBoundaries() {
        val cmd = parseThai("จ่ายค่าไฟแล้ว ๕๐๐.๐๕ บาท", blankBook, now)
        assertEquals(50005L, (cmd as IntentItem.Payment).amount)
        assertEquals("0.01", money(satang("0.01")))
        for (bad in listOf("1.001", "0", "-2", "9223372036854775808", "NaN")) {
            assertThrows(Exception::class.java) { satang(bad) }
        }
    }
}
