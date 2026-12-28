package app.beta

import org.junit.Assert.*
import org.junit.Test

class FoodVisionTest {
    @Test
    fun parsesThai711NutritionFactsLabel() {
        val ocr =
            """
            ข้อมูลโภชนาการ
            หนึ่งหน่วยบริโภค : 1 ซอง (90 กรัม)
            จำนวนหน่วยบริโภคต่อซอง : 1
            คุณค่าทางโภชนาการต่อหนึ่งหน่วยบริโภค
            พลังงานทั้งหมด 110 กิโลแคลอรี
            ไขมันทั้งหมด 1.5 ก.
            โปรตีน 22 ก.
            คาร์โบไฮเดรตทั้งหมด 2 ก.
            โซเดียม 360 มก.
            """.trimIndent()
        val parsed = parseNutritionLabel(ocr)
        assertNotNull(parsed)
        assertEquals(110, parsed!!.kcal)
        assertEquals(22, parsed.protein)
        assertEquals(360, parsed.sodium)
        assertEquals(1.0, parsed.servings, 0.001)
        assertEquals("label-ocr", parsed.source)
    }

    @Test
    fun parsesMultiServingThaiDigitsLabel() {
        val ocr =
            """
            จำนวนหน่วยบริโภคต่อกล่อง : ๒
            พลังงานทั้งหมด ๒๕๐ กิโลแคลอรี
            โปรตีน ๑๒ กรัม
            โซเดียม ๑,๒๕๐ มก.
            """.trimIndent()
        val parsed = parseNutritionLabel(ocr)
        assertNotNull(parsed)
        assertEquals(250, parsed!!.kcal)
        assertEquals(12, parsed.protein)
        assertEquals(1250, parsed.sodium)
        assertEquals(2.0, parsed.servings, 0.001)
    }

    @Test
    fun parsesGeminiStructuredJsonAndFencedJson() {
        val fenced =
            """
            ```json
            {"name":"อกไก่นุ่ม 7-11 พริกไทยดำ","kcal":110,"protein":22,"sodium":360,"servings":1,"note":"ฉลากระบุต่อ 1 ซอง"}
            ```
            """.trimIndent()
        val parsed = parseFoodJson(fenced, source = "gemini-label")
        assertNotNull(parsed)
        assertEquals("อกไก่นุ่ม 7-11 พริกไทยดำ", parsed!!.name)
        assertEquals(110, parsed.kcal)
        assertEquals(22, parsed.protein)
        assertEquals(360, parsed.sodium)
        assertEquals(1.0, parsed.servings, 0.001)
        assertEquals("gemini-label", parsed.source)
    }

    @Test
    fun rejectsMalformedOrOutOfRangeValues() {
        assertNull(parseFoodJson("ไม่ใช่ json เลย"))
        assertNull(parseNutritionLabel("ไม่มีตัวเลขโภชนาการ"))
        val partial = parseFoodJson("""{"name":"ข้าวไข่เจียว","kcal":480,"protein":null,"sodium":999999}""")
        assertNotNull(partial)
        assertEquals(480, partial!!.kcal)
        assertNull(partial.protein)
        assertNull(partial.sodium)
    }
}
