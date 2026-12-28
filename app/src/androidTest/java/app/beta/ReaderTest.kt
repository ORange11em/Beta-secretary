package app.beta

import android.graphics.*
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*

class ReaderTest {
    @Test
    fun syntheticReceipt() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val bitmap = Bitmap.createBitmap(720, 220, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        val pen =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = ctx.resources.getFont(R.font.thai)
                textSize = 52f
                color = Color.BLACK
            }
        canvas.drawText("ยอดรวม 123.45 บาท", 40f, 85f, pen)
        canvas.drawText("ชำระเงินแล้ว", 40f, 165f, pen)
        val thai = ThaiReader.read(ctx, bitmap)
        assertTrue("synthetic Thai: $thai", thai.any { it in 'ก'..'ฮ' })
        val amounts = runBlocking { LocalNumbers(ctx).amounts(bitmap) }
        assertTrue("synthetic amounts: $amounts", "123.45" in amounts)
    }
}
