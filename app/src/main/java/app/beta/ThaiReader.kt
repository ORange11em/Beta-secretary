package app.beta

import android.content.Context
import android.graphics.Bitmap
import com.googlecode.tesseract.android.TessBaseAPI
import java.io.File

object ThaiReader {
    @Synchronized
    fun read(context: Context, image: Bitmap): String {
        val base = File(context.noBackupFilesDir, "receipt")
        val dir = File(base, "tessdata")
        check(dir.isDirectory || dir.mkdirs())
        val model = File(dir, "tha.traineddata")
        if (!model.exists()) {
            val pending = File(dir, "tha.tmp")
            context.assets.open("tha.traineddata").use { input ->
                pending.outputStream().use { input.copyTo(it) }
            }
            check(pending.renameTo(model))
        }
        val engine = TessBaseAPI()
        return try {
            check(engine.init(base.absolutePath + File.separator, "tha"))
            engine.pageSegMode = TessBaseAPI.PageSegMode.PSM_SINGLE_BLOCK
            engine.setImage(image)
            engine.getUTF8Text().orEmpty().trim().take(1200)
        } finally {
            engine.end()
        }
    }
}

fun decimalAmounts(raw: String) =
    Regex("""(?<![\d.,])(?:\d{1,3}(?:,\d{3})+|\d+)\.\d{2}(?!\d)""")
        .findAll(raw.map { if (it in '๐'..'๙') '0' + (it - '๐') else it }.joinToString(""))
        .map { it.value.replace(",", "") }
        .distinct()
        .take(12)
        .toList()
