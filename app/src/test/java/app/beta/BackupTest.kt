package app.beta

import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test

class BackupTest {
    private val bytes = javaClass.getResourceAsStream("/legacy.json")!!.readBytes()
    private val book = decodeBook(bytes)

    @Test
    fun roundTrip() {
        val restored = merge(blankBook, decodeBook(exportBook(book))).data
        assertEquals(book, restored)
        val again = merge(restored, book)
        assertTrue(again.duplicates > 0)
        assertEquals(book, again.data)
        assertEquals(1200L, again.data.day("2024-02-29").number("waterMl"))
        assertEquals("123.45", money(again.data.rows("financeEntries").single().number("amount")))
        assertEquals(book, merge(book, Obj(book - "financeEntries"), replace = true).data)
    }

    @Test
    fun conflicts() {
        val rows = book.rows("financeEntries")
        val other =
            book.withRows(
                "financeEntries",
                listOf(rows.first().change("amount" to JsonPrimitive(100))),
            )
        assertEquals(1, merge(book, other).conflicts.size)
        assertEquals(book, merge(book, other).data)
        assertEquals(other, merge(book, other, true).data)
        assertEquals(book, merge(blankBook, book.withRows("financeEntries", rows + rows)).data)
        assertThrows(Exception::class.java) {
            merge(blankBook, book.withRows("financeEntries", rows + other.rows("financeEntries")))
        }
    }

    @Test
    fun malformed() {
        val json = bytes.decodeToString()
        listOf(
                json.dropLast(4),
                json.replace("2024-02-29", "2023-02-29"),
                json.replace("12345", "-1"),
                json.replace("12345", "1.5"),
                json.replace("12345", "99999999999999999999999"),
                json.replace("extraField", "apiKey"),
                """{"days":{},"days":{},"version":1}""",
                """{"format":"beta-secretary","schemaVersion":2,"data":$json}""",
                "[".repeat(60) + "]".repeat(60),
            )
            .forEach { s -> assertThrows(Exception::class.java) { decodeBook(s.toByteArray()) } }
    }

    @Test
    fun password() {
        val encrypted = exportBook(book, "fixture only")
        assertThrows(Exception::class.java) { decodeBook(encrypted, "wrong") }
        assertEquals(book, decodeBook(encrypted, "fixture only"))
    }

    @Test
    fun privacyAndBounds() {
        val withPrivate =
            book.change(
                "betaPhotos" to JsonArray(emptyList()),
                "betaMessages" to JsonArray(emptyList()),
            )
        assertEquals(book, portable(withPrivate))
        assertTrue("betaMessages" !in portable(withPrivate, photos = true))
        assertTrue("betaPhotos" !in portable(withPrivate, chat = true))
        val roundTrip = decodeBook(exportBook(portable(withPrivate, true, true)))
        assertEquals(withPrivate, roundTrip)
        assertThrows(Exception::class.java) { ByteArray(LIMIT + 65).inputStream().bounded() }
        val json = bytes.decodeToString()
        for (bad in
            listOf(
                json.replace("1200", "-1"),
                json.replace("false", "42"),
                json.replace("14:15:16", "24:15:16"),
                json.replace("1709200000000", "-42"),
            )) {
            assertThrows(Exception::class.java) { decodeBook(bad.toByteArray()) }
        }
        val tampered = exportBook(book, "fixture only")
        tampered[tampered.lastIndex] = (tampered.last().toInt() xor 1).toByte()
        assertThrows(Exception::class.java) { decodeBook(tampered, "fixture only") }
    }

    @Test
    fun calendar() {
        assertEquals(480L, duration("23:00", "07:00"))
        assertEquals(0, weekday(dateKey("2024-03-03")))
        assertEquals("1/3/2567", thaiDate(dateKey("2024-02-29").plusDays(1)))
    }
}
