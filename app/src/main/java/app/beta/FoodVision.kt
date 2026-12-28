package app.beta

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.core.content.FileProvider
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.File
import java.net.URI
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.net.ssl.HttpsURLConnection
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*

enum class ScanMode(val label: String) {
    FOOD("ถ่ายอาหาร (AI)"),
    LABEL("ฉลาก 7-11"),
}

data class ScannedFood(
    val name: String,
    val kcal: Int?,
    val protein: Int?,
    val sodium: Int?,
    val servings: Double = 1.0,
    val note: String = "",
    val source: String = "",
)

fun createCameraUri(context: Context): Pair<File, Uri> {
    val dir = File(context.cacheDir, "camera").apply { mkdirs() }
    // Clean stale captures older than 1 hour
    val cutoff = System.currentTimeMillis() - 3_600_000L
    dir.listFiles()?.forEach { if (it.lastModified() < cutoff) it.delete() }
    val file = File(dir, "meal-${System.currentTimeMillis()}.jpg")
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    return file to uri
}

class GeminiStore(context: Context) {
    private val prefs = context.getSharedPreferences("beta_gemini", Context.MODE_PRIVATE)
    private val alias = "beta_gemini_v1"

    private fun secretKey(create: Boolean): SecretKey {
        val vault = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (vault.getKey(alias, null) as? SecretKey)?.let { return it }
        check(create)
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
            .apply {
                init(
                    KeyGenParameterSpec.Builder(
                            alias,
                            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
                        )
                        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                        .build()
                )
            }
            .generateKey()
    }

    fun hasKey(): Boolean = !prefs.getString("key", null).isNullOrBlank()

    fun model(): String = prefs.getString("model", null).orEmpty().ifBlank { DEFAULT_GEMINI_MODEL }

    fun save(apiKey: String, model: String = DEFAULT_GEMINI_MODEL) {
        val cleanKey = apiKey.trim()
        require(cleanKey.length in 16..256 && cleanKey.none { it.isWhitespace() })
        val cleanModel = model.trim().ifBlank { DEFAULT_GEMINI_MODEL }
        require(Regex("[A-Za-z0-9._-]{3,64}").matches(cleanModel))
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey(true))
        cipher.updateAAD("beta-gemini".encodeToByteArray())
        val encrypted = cipher.iv + cipher.doFinal(cleanKey.encodeToByteArray())
        check(
            prefs
                .edit()
                .putString("key", Base64.encodeToString(encrypted, Base64.NO_WRAP))
                .putString("model", cleanModel)
                .commit()
        )
    }

    fun readKey(): String? {
        val encoded = prefs.getString("key", null) ?: return null
        return runCatching {
            val raw = Base64.decode(encoded, Base64.NO_WRAP)
            require(raw.size > 28)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, secretKey(false), GCMParameterSpec(128, raw, 0, 12))
            cipher.updateAAD("beta-gemini".encodeToByteArray())
            cipher.doFinal(raw, 12, raw.size - 12).decodeToString(throwOnInvalidSequence = true)
        }.getOrNull()
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    companion object {
        const val DEFAULT_GEMINI_MODEL = "gemini-2.5-flash"
    }
}

suspend fun analyzeFoodWithGemini(
    apiKey: String,
    model: String,
    jpegBase64: String,
    mode: ScanMode,
): ScannedFood =
    withContext(Dispatchers.IO) {
        require(jpegBase64.startsWith("/9j/") && jpegBase64.length <= 650_000)
        val cleanModel = model.trim().ifBlank { GeminiStore.DEFAULT_GEMINI_MODEL }
        require(Regex("[A-Za-z0-9._-]{3,64}").matches(cleanModel))
        val prompt =
            when (mode) {
                ScanMode.LABEL ->
                    "อ่านฉลากโภชนาการไทย (เช่น 7-Eleven ตารางข้อมูลโภชนาการ หรือฉลากหวานมันเค็ม GDA หน้าซอง) จากภาพนี้ " +
                        "ดึงชื่อสินค้า (ภาษาไทย), พลังงานต่อ 1 หน่วยบริโภค (kcal), โปรตีน (กรัม), โซเดียม (มิลลิกรัม), " +
                        "และจำนวนหน่วยบริโภคต่อซอง (servings เช่น 1 หรือ 2) หากฉลากระบุค่าต่อทั้งซองแล้วให้ servings เป็น 1 " +
                        "ตอบเป็น JSON เท่านั้น"
                ScanMode.FOOD ->
                    "ประเมินอาหารในภาพนี้เป็นภาษาไทย ระบุชื่อเมนูหลัก (name), พลังงานโดยประมาณ (kcal), " +
                        "โปรตีนเป็นกรัม (protein), โซเดียมเป็นมิลลิกรัม (sodium), จำนวนหน่วย (servings = 1), " +
                        "และหมายเหตุสั้น ๆ (note) ตอบเป็น JSON เท่านั้น"
            }
        val body = buildJsonObject {
            put(
                "contents",
                buildJsonArray {
                    add(
                        buildJsonObject {
                            put(
                                "parts",
                                buildJsonArray {
                                    add(buildJsonObject { put("text", prompt) })
                                    add(
                                        buildJsonObject {
                                            put(
                                                "inline_data",
                                                buildJsonObject {
                                                    put("mime_type", "image/jpeg")
                                                    put("data", jpegBase64)
                                                },
                                            )
                                        }
                                    )
                                },
                            )
                        }
                    )
                },
            )
            put(
                "generationConfig",
                buildJsonObject {
                    put("temperature", 0.1)
                    put("responseMimeType", "application/json")
                    put(
                        "responseSchema",
                        buildJsonObject {
                            put("type", "OBJECT")
                            put(
                                "properties",
                                buildJsonObject {
                                    put("name", buildJsonObject { put("type", "STRING") })
                                    put("kcal", buildJsonObject { put("type", "NUMBER") })
                                    put("protein", buildJsonObject { put("type", "NUMBER") })
                                    put("sodium", buildJsonObject { put("type", "NUMBER") })
                                    put("servings", buildJsonObject { put("type", "NUMBER") })
                                    put("note", buildJsonObject { put("type", "STRING") })
                                },
                            )
                            put(
                                "required",
                                buildJsonArray {
                                    add("name")
                                    add("kcal")
                                    add("protein")
                                    add("sodium")
                                },
                            )
                        },
                    )
                },
            )
        }

        val url =
            URI("https://generativelanguage.googleapis.com/v1beta/models/$cleanModel:generateContent")
                .toURL()
        val conn =
            (url.openConnection() as HttpsURLConnection).apply {
                instanceFollowRedirects = false
                useCaches = false
                connectTimeout = 12_000
                readTimeout = 35_000
                requestMethod = "POST"
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("x-goog-api-key", apiKey.trim())
                setRequestProperty("Cache-Control", "no-store")
            }
        try {
            val bytes = body.toString().encodeToByteArray()
            conn.setFixedLengthStreamingMode(bytes.size)
            conn.outputStream.use { it.write(bytes) }
            if (conn.responseCode != 200) throw GatewayError(conn.responseCode)
            val raw =
                conn.inputStream
                    .use { it.readSmall(65_536) }
                    .decodeToString(throwOnInvalidSequence = true)
            val root = Json.parseToJsonElement(raw).jsonObject
            val text =
                root["candidates"]
                    ?.jsonArray
                    ?.firstOrNull()
                    ?.jsonObject
                    ?.get("content")
                    ?.jsonObject
                    ?.get("parts")
                    ?.jsonArray
                    ?.firstOrNull()
                    ?.jsonObject
                    ?.get("text")
                    ?.jsonPrimitive
                    ?.content
                    .orEmpty()
            parseFoodJson(text, source = if (mode == ScanMode.LABEL) "gemini-label" else "gemini")
                ?: error("อ่านผล JSON จาก Gemini ไม่สำเร็จ")
        } finally {
            conn.disconnect()
        }
    }

fun parseFoodJson(raw: String, source: String = "gemini"): ScannedFood? {
    val stripped =
        raw.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
    val start = stripped.indexOf('{')
    val end = stripped.lastIndexOf('}')
    if (start < 0 || end <= start) return null
    val obj = runCatching { Json.parseToJsonElement(stripped.substring(start, end + 1)).jsonObject }.getOrNull()
        ?: return null

    fun num(vararg keys: String): Double? =
        keys.firstNotNullOfOrNull { k ->
            val el = obj[k] ?: return@firstNotNullOfOrNull null
            if (el is JsonNull) null
            else el.jsonPrimitive.content.replace(",", "").trim().toDoubleOrNull()
        }

    val name =
        listOf("name", "title", "food", "menu")
            .firstNotNullOfOrNull { obj.text(it).takeIf { s -> s.isNotBlank() } }
            .orEmpty()
            .take(120)
    val kcal = num("kcal", "calories", "energy")?.roundToInt()?.takeIf { it in 0..10_000 }
    val protein = num("protein", "proteinG", "protein_g")?.roundToInt()?.takeIf { it in 0..500 }
    val sodium = num("sodium", "sodiumMg", "sodium_mg")?.roundToInt()?.takeIf { it in 0..30_000 }
    val servings =
        (num("servings", "qty", "quantity") ?: 1.0).takeIf { it in 0.1..20.0 } ?: 1.0
    val note = obj.text("note").take(200)
    if (name.isBlank() && kcal == null && protein == null && sodium == null) return null
    return ScannedFood(
        name = name.ifBlank { "อาหารที่สแกน" },
        kcal = kcal,
        protein = protein,
        sodium = sodium,
        servings = servings,
        note = note,
        source = source,
    )
}

private fun normalizeDigits(raw: String): String =
    raw.map { if (it in '๐'..'๙') '0' + (it - '๐') else it }.joinToString("")

fun parseNutritionLabel(thaiText: String, latinText: String = ""): ScannedFood? {
    val combined = normalizeDigits("$thaiText\n$latinText")
    if (combined.isBlank()) return null

    fun firstMatch(patterns: List<Regex>, range: IntRange): Int? {
        for (p in patterns) {
            val m = p.find(combined) ?: continue
            val v = m.groupValues[1].replace(",", "").toDoubleOrNull()?.roundToInt()
            if (v != null && v in range) return v
        }
        return null
    }

    val kcal =
        firstMatch(
            listOf(
                Regex("""พลังงานทั้งหมด\s*[:：]?\s*(\d{1,4}(?:,\d{3})?(?:\.\d+)?)"""),
                Regex("""พลังงาน\s*[:：]?\s*(\d{1,4}(?:,\d{3})?(?:\.\d+)?)\s*(?:กิโลแคลอรี|แคลอรี|แคล|kcal)?"""),
                Regex("""(\d{1,4}(?:,\d{3})?)\s*(?:กิโลแคลอรี|kcal)""", RegexOption.IGNORE_CASE),
                Regex("""Energy\s*[:：]?\s*(\d{1,4}(?:,\d{3})?)""", RegexOption.IGNORE_CASE),
            ),
            0..5000,
        )

    val protein =
        firstMatch(
            listOf(
                Regex("""โปรตีน\s*[:：]?\s*(\d{1,3}(?:\.\d+)?)\s*(?:ก\.|กรัม|g)?"""),
                Regex("""Protein\s*[:：]?\s*(\d{1,3}(?:\.\d+)?)\s*g?""", RegexOption.IGNORE_CASE),
            ),
            0..250,
        )

    val sodium =
        firstMatch(
            listOf(
                Regex("""โซเดียม\s*[:：]?\s*(\d{1,5}(?:,\d{3})?(?:\.\d+)?)\s*(?:มก\.|มิลลิกรัม|mg)?"""),
                Regex("""Sodium\s*[:：]?\s*(\d{1,5}(?:,\d{3})?(?:\.\d+)?)\s*mg?""", RegexOption.IGNORE_CASE),
            ),
            0..20000,
        )

    val servingsMatch =
        listOf(
            Regex("""จำนวนหน่วยบริโภคต่อ\S*\s*[:：]?\s*(?:ประมาณ\s*)?(\d+(?:\.\d+)?)"""),
            Regex("""Servings?\s*per\s*container\s*[:：]?\s*(\d+(?:\.\d+)?)""", RegexOption.IGNORE_CASE),
        ).firstNotNullOfOrNull { it.find(combined)?.groupValues?.getOrNull(1)?.toDoubleOrNull() }
    val servings = servingsMatch?.takeIf { it in 0.5..10.0 } ?: 1.0

    if (kcal == null && protein == null && sodium == null) return null

    val note =
        if (servings > 1.0) "อ่านจากฉลากออฟไลน์ • ฉลากระบุ ${servings.toString().removeSuffix(".0")} หน่วยบริโภคต่อซอง"
        else "อ่านจากฉลากออฟไลน์ • ตรวจตัวเลขเทียบฉลากก่อนบันทึก"

    return ScannedFood(
        name = "อาหารจากฉลาก 7-11",
        kcal = kcal,
        protein = protein,
        sodium = sodium,
        servings = servings,
        note = note,
        source = "label-ocr",
    )
}

suspend fun readLabelOffline(context: Context, image: Bitmap): ScannedFood? =
    withContext(Dispatchers.IO) {
        val thaiText = runCatching { ThaiReader.read(context, image) }.getOrDefault("")
        val latinText =
            runCatching {
                LocalNumbers.init(context)
                suspendCancellableCoroutine { cont ->
                    val scanner = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                    scanner
                        .process(InputImage.fromBitmap(image, 0))
                        .addOnSuccessListener { if (cont.isActive) cont.resume(it.text) }
                        .addOnFailureListener { if (cont.isActive) cont.resumeWithException(it) }
                        .addOnCompleteListener { scanner.close() }
                }
            }.getOrDefault("")
        parseNutritionLabel(thaiText, latinText)
    }
