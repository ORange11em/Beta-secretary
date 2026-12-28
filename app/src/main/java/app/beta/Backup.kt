package app.beta

import java.io.*
import java.security.SecureRandom
import java.time.*
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.*
import kotlinx.serialization.json.*

typealias Obj = JsonObject

val empty = Obj(emptyMap())
val blankBook = buildJsonObject {
    put("version", 1)
    put("days", empty)
}

fun Obj.text(k: String) = (get(k) as? JsonPrimitive)?.contentOrNull.orEmpty()

fun Obj.number(k: String) = text(k).toLongOrNull() ?: 0L

fun Obj.obj(k: String) = get(k) as? Obj ?: empty

fun Obj.rows(k: String) = (get(k) as? JsonArray)?.map { it.jsonObject }.orEmpty()

fun Obj.change(vararg fields: Pair<String, JsonElement>) = Obj(this + fields)

fun Obj.withRows(k: String, rows: List<Obj>) = change(k to JsonArray(rows))

fun Obj.day(date: String) = obj("days").obj(date)

fun Obj.editDay(date: String, day: Obj) = change("days" to obj("days").change(date to day))

fun money(n: Long) = java.math.BigDecimal.valueOf(n, 2).toPlainString()

fun dateKey(s: String): LocalDate {
    require(s.matches(Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}")))
    return LocalDate.parse(s).also { require(it.year > 0) }
}

fun timeKey(s: String): LocalTime {
    require(s.matches(Regex("[0-9]{2}:[0-9]{2}(:[0-9]{2})?")))
    return LocalTime.parse(s)
}

fun duration(start: String, end: String) =
    Math.floorMod(Duration.between(timeKey(start), timeKey(end)).toMinutes(), 1440L)

fun thaiDate(d: LocalDate) = "${d.dayOfMonth}/${d.monthValue}/${d.year+543}"

fun weekday(d: LocalDate) = d.dayOfWeek.value % 7

private val arrayKeys =
    setOf("bodyLogs", "financeEntries", "appointments", "alarms", "betaPhotos", "betaMessages")
private val secret =
    Regex(
        "password|passwd|secret|token|api.?key|credential|authorization|cookie|private.?key|login|chatHistory|progress.?photos|wardrobe.?outfits",
        RegexOption.IGNORE_CASE,
    )

private fun safe(value: JsonElement) {
    when (value) {
        is Obj ->
            value.forEach { (k, v) ->
                require(!secret.containsMatchIn(k)) { "พบข้อมูลส่วนตัวที่ไม่รองรับ โปรดนำออกก่อน" }
                safe(v)
            }
        is JsonArray -> value.forEach(::safe)
        is JsonPrimitive ->
            require(
                value.isString ||
                    value is JsonNull ||
                    value.booleanOrNull != null ||
                    value.doubleOrNull?.isFinite() == true
            )
    }
}

private fun Obj.integer(k: String, range: LongRange) {
    val value = getValue(k).jsonPrimitive
    require(!value.isString && value.long in range) { "จำนวนไม่ถูกต้องใน $k" }
}

private fun Obj.string(k: String) = getValue(k).jsonPrimitive.also { require(it.isString) }.content

private fun Obj.optional(k: String, check: (JsonElement) -> Unit) {
    get(k)?.takeUnless { it is JsonNull }?.let(check)
}

fun validate(book: Obj) {
    safe(book)
    book.integer("version", 1L..1L)
    book.getValue("days").jsonObject.forEach { (date, item) ->
        dateKey(date)
        val d = item.jsonObject
        listOf("steps", "waterMl").forEach { k -> d.optional(k) { d.integer(k, 0L..10000000L) } }
        for (k in listOf("sleep", "nutrition", "workout", "symptoms", "glowUp", "healthNotes")) d
            .optional(k) { it.jsonObject }
        d.optional("mood") { d.string("mood") }
        for (k in listOf("preWorkoutWater", "postureDesk", "postureSleep")) d.optional(k) {
            require(!it.jsonPrimitive.isString && it.jsonPrimitive.booleanOrNull != null)
        }
        d.obj("workout").optional("restUntil") {
            d.obj("workout").integer("restUntil", 0L..253402300799999L)
        }
        d.optional("lastDrink") { value ->
            value.jsonObject.run {
                integer("count", 1L..99L)
                integer("ml", 1L..9999L)
                integer("total", 1L..10000000L)
                require(number("total") >= number("count") * number("ml"))
            }
        }
        d.obj("workout").optional("checks") { it.jsonObject }
        d.obj("workout").optional("cardioRounds") {
            d.obj("workout").integer("cardioRounds", 0L..1000000L)
        }
        d.obj("workout").run {
            optional("circuitStartedAt") { integer("circuitStartedAt", 0L..253402300799999L) }
            optional("circuitElapsed") { integer("circuitElapsed", 0L..420000L) }
            optional("circuitTarget") { integer("circuitTarget", 1L..7L) }
        }
        d.obj("nutrition").run {
            for (k in listOf("extraKcal", "extraProtein", "extraSodium")) optional(k) {
                require(it.jsonPrimitive.double in 0.0..1000000.0)
            }
            for (k in listOf("extraItems", "scannedMeals")) optional(k) {
                it.jsonArray.forEach { meal ->
                    for (field in listOf("kcal", "protein", "sodium", "qty")) meal.jsonObject
                        .optional(field) { v ->
                            if (v.jsonPrimitive.content.isNotEmpty())
                                require(v.jsonPrimitive.double in 0.0..1000000.0)
                        }
                }
            }
        }
        totals(d.obj("nutrition"))
        d.obj("sleep").run {
            optional("bedStartedAt") { integer("bedStartedAt", 0L..253402300799999L) }
            optional("alarmLogs") { it.jsonArray }
            optional("durationMins") { integer("durationMins", 0L..1000000L) }
            for (k in listOf("bedTime", "wakeTime")) optional(k) {
                if (string(k) != "") timeKey(text(k))
            }
        }
    }
    book.optional("bottleMl") { book.integer("bottleMl", 0L..1000000L) }
    book.optional("weeklyNotes") { book.string("weeklyNotes") }
    book.optional("activeSleepSession") { value ->
        value.jsonObject.run {
            optional("dateKey") { dateKey(string("dateKey")) }
            optional("startedAt") { integer("startedAt", 0L..253402300799999L) }
            optional("bedTime") { if (string("bedTime").isNotBlank()) timeKey(text("bedTime")) }
        }
    }
    book.optional("coachLog") { v ->
        for (k in listOf("messages", "entries")) v.jsonObject.optional(k) { it.jsonObject }
    }
    var total = 0L
    for (k in arrayKeys) book[k]?.jsonArray?.forEach { element ->
        val row = element.jsonObject
        with(row) {
            require(string("id").isNotBlank() && text("id").length <= 256)
            if (k != "alarms") dateKey(string("date"))
            when (k) {
                "betaPhotos" -> {
                    require(string("role") in setOf("food", "progress"))
                    val jpeg = string("jpeg")
                    require(jpeg.length in 8..500000 && jpeg.startsWith("/9j/"))
                    require(java.util.Base64.getDecoder().decode(jpeg).size > 3)
                }
                "betaMessages" -> {
                    require(string("message").length <= 4096 && string("reply").length <= 8192)
                }
                "financeEntries" -> {
                    integer("amount", 1L..9007199254740991L)
                    total = Math.addExact(total, number("amount"))
                    require(
                        string("type") in listOf("expense", "income") &&
                            string("category").isNotBlank()
                    )
                    timeKey(string("time"))
                    optional("createdAt") { integer("createdAt", 0L..253402300799999L) }
                    for (field in listOf("note", "sender", "recipient", "reference")) optional(
                        field
                    ) {
                        string(field)
                    }
                }
                "alarms" -> {
                    timeKey(string("time"))
                    getValue("days").jsonArray.forEach {
                        require(!it.jsonPrimitive.isString && it.jsonPrimitive.int in 0..6)
                    }
                    require(
                        !getValue("enabled").jsonPrimitive.isString &&
                            getValue("enabled").jsonPrimitive.booleanOrNull != null
                    )
                    optional("once") { integer("once", 0L..253402300799999L) }
                    optional("snoozeMins") { integer("snoozeMins", 1L..1440L) }
                }
                "appointments" -> {
                    timeKey(string("startTime"))
                    if (text("endTime").isNotEmpty()) timeKey(string("endTime"))
                    require(string("title").isNotBlank())
                    optional("remindBeforeMins") { integer("remindBeforeMins", 0L..525600L) }
                }
                "bodyLogs" ->
                    for (field in
                        listOf("weightKg", "waistMinCm", "waistNavelCm", "hipCm")) optional(field) {
                        require(
                            !it.jsonPrimitive.isString && it.jsonPrimitive.double in 0.0..10000.0
                        )
                    }
            }
        }
    }
}

const val LIMIT = 4 * 1024 * 1024

fun InputStream.bounded(): ByteArray {
    val out = ByteArrayOutputStream()
    val buf = ByteArray(8192)
    while (true) {
        val n = read(buf)
        if (n < 0) return out.toByteArray()
        require(out.size() + n <= LIMIT + 64) { "ไฟล์ใหญ่เกิน 4 MiB" }
        out.write(buf, 0, n)
    }
}

private fun crypt(bytes: ByteArray, password: CharArray, encrypt: Boolean): ByteArray {
    val header =
        if (encrypt) "BETA1".toByteArray() + ByteArray(28).also(SecureRandom()::nextBytes)
        else bytes.copyOfRange(0, 33)
    val spec = PBEKeySpec(password, header.copyOfRange(5, 21), 600000, 256)
    val key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    spec.clearPassword()
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(
        if (encrypt) Cipher.ENCRYPT_MODE else Cipher.DECRYPT_MODE,
        SecretKeySpec(key, "AES"),
        GCMParameterSpec(128, header.copyOfRange(21, 33)),
    )
    key.fill(0)
    cipher.updateAAD(header)
    return if (encrypt) header + cipher.doFinal(bytes)
    else cipher.doFinal(bytes, 33, bytes.size - 33)
}

fun portable(data: Obj, photos: Boolean = false, chat: Boolean = false): Obj {
    val excluded = mutableSetOf<String>()
    if (!photos) excluded += "betaPhotos"
    if (!chat) excluded += "betaMessages"
    return Obj(data - excluded)
}

fun exportBook(data: Obj, pass: String = "", clock: Clock = Clock.systemDefaultZone()): ByteArray {
    validate(data)
    val raw =
        buildJsonObject {
                put("format", "beta-secretary")
                put("schemaVersion", 1)
                put("appVersion", BuildConfig.VERSION_NAME)
                put("exportedAt", clock.instant().toString())
                put("timeZone", clock.zone.id)
                put("data", data)
                put("included", JsonArray(data.keys.map(::JsonPrimitive)))
                put(
                    "excluded",
                    JsonArray(
                        listOf(
                                "betaPhotos",
                                "betaMessages",
                                "credentials",
                                "deviceSettings",
                                "drafts",
                            )
                            .filterNot { it in data }
                            .map(::JsonPrimitive)
                    ),
                )
            }
            .toString()
            .encodeToByteArray()
    require(raw.size <= LIMIT)
    require(pass.isEmpty() || pass.length >= 10) { "รหัสผ่านอย่างน้อย 10 ตัว" }
    return if (pass.isEmpty()) raw else crypt(raw, pass.toCharArray(), true)
}

// Bound nesting before the parser allocates a tree. Reject duplicate keys, even escaped ones.
private fun preflight(s: String) {
    val stack = mutableListOf<MutableSet<String>?>()
    var i = 0
    while (i < s.length) {
        when (s[i]) {
            '{' -> stack.add(mutableSetOf())
            '[' -> stack.add(null)
            '}',
            ']' -> stack.removeAt(stack.lastIndex)
            '"' -> {
                val start = i++
                while (i < s.length && s[i] != '"') {
                    if (s[i] == '\\') i++
                    i++
                }
                var next = i + 1
                while (next < s.length && s[next].isWhitespace()) next++
                if (s.getOrNull(next) == ':')
                    require(
                        stack.last()!!.add(Json.decodeFromString<String>(s.substring(start, i + 1)))
                    )
            }
        }
        require(stack.size <= 40) { "ข้อมูลซ้อนเกิน 40 ชั้น" }
        i++
    }
    require(stack.isEmpty())
}

fun decodeBook(bytes: ByteArray, pass: String = ""): Obj {
    require(bytes.size <= LIMIT + 64) { "ไฟล์ใหญ่เกิน 4 MiB" }
    val encrypted = bytes.take(5).toByteArray().decodeToString() == "BETA1"
    val raw = if (encrypted) crypt(bytes, pass.toCharArray(), false) else bytes
    require(raw.size <= LIMIT)
    val s = raw.decodeToString(throwOnInvalidSequence = true).removePrefix("\uFEFF")
    preflight(s)
    val root = Json.parseToJsonElement(s).jsonObject
    val data =
        if ("format" in root || "schemaVersion" in root) {
            require(
                root.text("format") == "beta-secretary" && root["schemaVersion"] == JsonPrimitive(1)
            ) {
                "ไม่รองรับรุ่นไฟล์นี้"
            }
            Instant.parse(root.string("exportedAt"))
            require(root.string("appVersion").isNotBlank() && root.string("timeZone").isNotBlank())
            listOf("included", "excluded").forEach { k ->
                require(root.getValue(k).jsonArray.all { it.jsonPrimitive.isString })
            }
            root.getValue("data").jsonObject
        } else root
    validate(data)
    return data
}

data class Preview(val data: Obj, val duplicates: Int, val conflicts: List<String>)

fun merge(
    base: Obj,
    incoming: Obj,
    preferFile: Boolean = false,
    replace: Boolean = false,
    choices: Map<String, Boolean> = emptyMap(),
): Preview {
    var duplicates = 0
    val conflicts = mutableListOf<String>()
    fun resolve(path: String, old: JsonElement?, value: JsonElement): JsonElement {
        if (old == null) return value
        if (old == value) duplicates++ else conflicts += path
        return if (replace || (choices[path] ?: preferFile)) value else old
    }
    fun combineMap(old: Obj, other: Obj, path: String): Obj {
        val result = if (replace) mutableMapOf() else old.toMutableMap()
        for ((key, value) in other) result[key] = resolve("$path/$key", old[key], value)
        return Obj(result)
    }
    val out = base.toMutableMap()
    for ((key, value) in incoming) {
        out[key] =
            when {
                key == "version" -> value
                key == "days" -> combineMap(base.obj(key), value.jsonObject, key)
                key in arrayKeys -> {
                    val original = base.rows(key).associateBy { it.text("id") }
                    val rows = if (replace) linkedMapOf() else original.toMutableMap()
                    val seen = mutableMapOf<String, Obj>()
                    for (row in incoming.rows(key)) {
                        val id = row.text("id")
                        val prior = seen.put(id, row)
                        if (prior != null) {
                            require(prior == row) { "ID ซ้ำและต่างกันในไฟล์เดียวกัน" }
                            duplicates++
                        } else rows[id] = resolve("$key/$id", original[id], row).jsonObject
                    }
                    JsonArray(rows.values.toList())
                }
                key == "coachLog" && value is Obj && !replace ->
                    Obj(
                        base.obj(key) +
                            value.mapValues { (k, v) ->
                                if (v is Obj && k in listOf("entries", "messages"))
                                    combineMap(base.obj(key).obj(k), v, k)
                                else resolve("$key/$k", base.obj(key)[k], v)
                            }
                    )
                else -> resolve(key, base[key], value)
            }
    }
    return Preview(Obj(out).also(::validate), duplicates, conflicts)
}

class ImportFailure(reason: String) : Exception(reason)

fun importReason(e: Exception) =
    when {
        e is java.security.GeneralSecurityException -> "รหัสผ่านไม่ตรงหรือไฟล์เข้ารหัสเสียหาย"
        e is java.time.DateTimeException -> "วันที่หรือเวลาไม่ถูกต้อง ตรวจปี ค.ศ. และรูปแบบเวลา"
        e is java.nio.charset.CharacterCodingException ||
            e is kotlinx.serialization.SerializationException ->
            "ไฟล์ JSON ไม่สมบูรณ์หรืออักขระไม่ถูกต้อง"
        e is IOException -> "เปิดไฟล์ไม่ได้ ตรวจสิทธิ์และตำแหน่งไฟล์"
        e.message in
            setOf(
                "ไม่รองรับรุ่นไฟล์นี้",
                "ข้อมูลซ้อนเกิน 40 ชั้น",
                "พบข้อมูลส่วนตัวที่ไม่รองรับ โปรดนำออกก่อน",
                "ไฟล์ใหญ่เกิน 4 MiB",
                "ID ซ้ำและต่างกันในไฟล์เดียวกัน",
            ) -> e.message.orEmpty()
        e is ArithmeticException -> "ยอดรวมเกินขีดจำกัด"
        else -> "รูปแบบข้อมูลผิด ตรวจหมวด วันที่ จำนวน และขนาดไฟล์ 4 MiB"
    }
