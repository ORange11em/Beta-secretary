package app.beta

import android.content.Context
import kotlin.math.sqrt
import kotlinx.coroutines.*
import kotlinx.serialization.json.*

class ThaiModel(model: Obj) {
    private val answers = model.getValue("answers").jsonArray.map { it.jsonPrimitive.content }
    private val terms =
        model
            .getValue("terms")
            .jsonArray
            .mapIndexed { i, v -> v.jsonPrimitive.content to i }
            .toMap()
    private val weights =
        model.getValue("weights").jsonArray.map { row ->
            row.jsonArray.map { it.jsonPrimitive.double }.toDoubleArray()
        }
    private val bias = model.getValue("bias").jsonArray.map { it.jsonPrimitive.double }
    private val aliases =
        model.getValue("aliases").jsonArray.map { group ->
            group.jsonArray.map { it.jsonPrimitive.content }
        }

    fun predict(raw: String, food: Boolean): String? {
        val text = raw.take(3000)
        val found = hashSetOf<Int>()
        for (n in 2..4) for (i in 0..text.length - n) terms[text.substring(i, i + n)]?.let {
            found.add(it)
        }
        if (found.isEmpty()) return null
        val norm = sqrt(found.size.toDouble())
        val scores = weights.mapIndexed { i, w -> bias[i] + found.sumOf { w[it] } / norm }
        val order = scores.indices.sortedByDescending { scores[it] }
        val best = order.first()
        if (scores[best] < -0.22 || scores[best] - scores[order[1]] < 0.23) return null
        if (food && aliases.indices.filter { i -> aliases[i].any { it in text } } != listOf(best))
            return null
        return answers[best]
    }
}

object LocalAI {
    private val models = mutableMapOf<Boolean, ThaiModel>()

    suspend fun answer(context: Context, text: String, food: Boolean = false): String =
        withContext(Dispatchers.Default) {
            val classifier =
                synchronized(models) {
                    models.getOrPut(food) {
                        val raw =
                            context.assets.open("thai_intent.json").bufferedReader().use {
                                it.readText()
                            }
                        ThaiModel(
                            Json.parseToJsonElement(raw)
                                .jsonObject
                                .obj(if (food) "food" else "chat")
                        )
                    }
                }
            val result = classifier.predict(text, food)
            when {
                result == null && food ->
                    "ยังระบุเมนูไม่ได้ ลองกรอกชื่ออาหารทีละอย่าง เช่น ไข่ต้ม หรือใส่ค่าจากฉลากนะคะ"
                result == null ->
                    "เบต้ายังไม่แน่ใจค่ะ ลองถามเรื่องจัดเวลา ออกกำลังกาย หรือพักผ่อนนะคะ"
                food -> "ค่าประมาณต่อหน่วย • $result ตรวจปริมาณที่กินจริงก่อนบันทึกค่ะ"
                else -> result
            }
        }
}
