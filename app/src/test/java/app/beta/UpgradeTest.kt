package app.beta

import java.time.*
import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test

class UpgradeTest {
    val now = LocalDateTime.parse("2026-03-02T08:30")

    fun command(s: String, b: Obj = blankBook) = parseThai(s, b, now)

    fun obj(s: String) = Json.parseToJsonElement(s).jsonObject

    @Test
    fun weekAndExerciseIds() {
        assertEquals(
            listOf("strength", "cardio", "strength", "cardio", "strength", "cardio", "rest"),
            (0L..6L).map { routine(now.toLocalDate().plusDays(it), empty) },
        )
        assertEquals("rest", routine(now.toLocalDate(), obj("""{"overrideProgramId":"rest"}""")))
        val ids = setIds("strength", 3)
        assertEquals(21, ids.toSet().size)
        assertTrue("ex-bridge-s3" in ids)
        assertFalse("ex-bridge-s4" in ids)
    }

    @Test
    fun pauseAndRecover() {
        assertEquals(45L, phase(-10, 5).left)
        assertEquals(1L, phase(44999, 5).left)
        assertEquals("พัก", phase(45000, 5).name)
        assertEquals(1, phase(60000, 5).rounds)
        assertFalse(phase(299999, 5).finished)
        assertTrue(phase(300000, 5).finished)
        assertEquals(5, phase(Long.MAX_VALUE, 5).rounds)
    }

    @Test
    fun menuMath() {
        val n =
            obj(
                """{"noodle":"small","lunchStyle":"dry","sodiumSaver":{"sauce":true},"lunchAddons":{"twoEggs":true},"dinnerSet":"setB","extraItems":[{"qty":2,"kcal":100,"sodium":20}],"scannedMeals":[{"kcal":20,"protein":10}]}"""
            )
        assertEquals(Nutrients(1100, 77, 1310), totals(n))
        assertNull(totals(empty))
        assertEquals(Nutrients(), totals(obj("""{"extraItems":[{"kcal":0}]}""")))
        assertThrows(Exception::class.java) {
            validate(
                blankBook.editDay(
                    "2024-02-29",
                    obj("""{"nutrition":{"extraItems":[{"qty":-2}]}}"""),
                )
            )
        }
    }

    @Test
    fun conflictResolution() {
        fun book(a: Int, b: Int) =
            blankBook
                .editDay("2026-02-01", buildJsonObject { put("waterMl", a) })
                .editDay("2026-02-02", buildJsonObject { put("waterMl", b) })
        val base = book(100, 200)
        val other = book(300, 400)
        val merged = merge(base, other, choices = mapOf("days/2026-02-02" to true))
        assertEquals(2, merged.conflicts.size)
        assertEquals(book(100, 400), merged.data)
        assertEquals(merged.data, merge(merged.data, other).data)
        assertEquals(other, merge(base, other, replace = true).data)
    }

    @Test
    fun amounts() {
        assertEquals(
            listOf("123.45", "2090.00"),
            decimalAmounts("๑๒๓.๔๕ 123.45 2,090.00 21.345 9999"),
        )
    }

    @Test
    fun editTransaction() {
        val row =
            obj(
                """{"date":"2026-03-02","time":"11:30","amount":12345,"type":"expense","category":"อาหาร","reference":"example"}"""
            )
        val created = transaction(blankBook, null, row).next
        val old = created.rows("financeEntries").single()
        val edit = transaction(created, old, buildJsonObject { put("amount", 501) })
        val saved = edit.next.rows("financeEntries").single()
        assertEquals("5.01", money(saved.number("amount")))
        assertEquals(old.text("id"), saved.text("id"))
        assertEquals("example", saved.text("reference"))
        assertTrue(transaction(created, null, row).summary.contains("คล้าย"))
        assertEquals(edit.next, decodeBook(exportBook(edit.next)))
    }

    @Test
    fun reportsAndPlans() {
        val food = command("กินแล้ว ข้าวต้ม 250 kcal") as IntentItem.Meal
        assertEquals(250, food.calories)
        assertEquals("ข้าวต้ม", food.title)
        val b = propose(food, blankBook, now).next
        assertTrue((command("อาหารวันนี้", b) as IntentItem.Reply).message.contains("250"))
        assertEquals(IntentItem.Steps(3000), command("เดินแล้ว ๓๐๐๐ ก้าว"))
        for (s in
            listOf(
                "จะเดิน 3000 ก้าว",
                "พ่อกินแล้ว ข้าวต้ม",
                "ไม่ได้กินแล้ว",
                "ถ้าดื่ม 3 ขวด ขวดละ 500 จะได้เท่าไร",
                "ดื่มน้ำไป 2 ขวด",
                "จ่ายแล้วหรือยัง",
                "สรุปสัปดาห์",
            )) assertTrue(command(s) is IntentItem.Reply)
        val configured = blankBook.change("bottleMl" to JsonPrimitive(350))
        assertEquals(IntentItem.Drink(2, 350), command("ดื่มน้ำไป 2 ขวด", configured))
    }

    @Test
    fun overnight() {
        val event = propose(IntentItem.Event("เวร", now.withHour(23), length = 180), blankBook, now)
        val second =
            propose(IntentItem.Event("เตือน", now.plusDays(1).withHour(1)), event.next, now)
        assertTrue(second.summary.contains("ชน"))
    }
}
