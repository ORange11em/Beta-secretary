package app.beta

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.*
import java.net.URI
import java.time.*
import kotlinx.coroutines.*
import kotlinx.serialization.json.*

enum class Feature(val label: String) {
    CHAT("ถาม AI"),
    FOOD("วิเคราะห์อาหาร"),
    REVIEW("ทบทวนสัปดาห์"),
    SEARCH("ค้นคู่มือเบต้า"),
}

fun endpoint(value: String): URI =
    URI(value).also {
        require(
            it.scheme == "https" &&
                !it.host.isNullOrBlank() &&
                it.rawUserInfo == null &&
                it.rawFragment == null &&
                it.rawQuery == null
        )
    }

fun interface AssistantAdapter {
    suspend fun request(uri: URI, query: Obj): String
}

suspend fun ask(
    adapter: AssistantAdapter,
    settings: Prefs,
    feature: Feature,
    message: String,
    jpeg: String? = null,
): String {
    val uri = endpoint(settings.getValue("server"))
    check(settings["consent-" + feature.name] == uri.toString())
    require(message.length <= 3000 && (message.isNotBlank() || jpeg != null))
    require(
        jpeg == null ||
            (feature == Feature.FOOD && jpeg.startsWith("/9j/") && jpeg.length <= 500000)
    )
    return adapter.request(
        uri,
        buildJsonObject {
            put("feature", feature.name)
            put("text", message)
            if (jpeg != null) put("jpeg", jpeg)
        },
    )
}

@Composable
fun ServiceSettings(d: Desk, prefs: Prefs) {
    val context = LocalContext.current
    val store = remember { DeviceStore(context.applicationContext) }
    val scope = rememberCoroutineScope()
    var device by remember { mutableStateOf(store.current()) }
    var url by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf("") }
    val pushStatus by Push.state.collectAsStateWithLifecycle()
    val live by Push.running.collectAsStateWithLifecycle()
    val last by Push.last.collectAsStateWithLifecycle()
    val permission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
            if (allowed && device != null) Push.start(context)
            else result = "ไม่ได้เปิด Push เพราะไม่มีสิทธิ์แจ้งเตือน"
        }
    val paired = device
    GeminiVisionSettings(context)
    Title("AI และ Push")
    Text("AI ในเครื่องตอบคำถามสั้น ๆ ได้โดยไม่ใช้อินเทอร์เน็ต การเตือนในเครื่องทำงานแยกจาก Push")
    if (paired == null) {
        Entry("ที่อยู่เซิร์ฟเวอร์ HTTPS", url) { url = it }
        app.beta.ui.components.BetaTextField(
            label = "รหัสจับคู่ครั้งเดียว",
            value = code,
            onValueChange = { code = it.take(128) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
        )
        Text("เชื่อมเฉพาะเซิร์ฟเวอร์ที่ไว้ใจได้ การจับคู่ส่งรหัสอย่างเดียว")
        if (!busy)
            Action("จับคู่เซิร์ฟเวอร์") {
                val address = url
                val input = code
                code = ""
                busy = true
                scope.launch {
                    try {
                        val linked = store.pair(address, input)
                        Feature.entries.forEach { d.setting("consent-" + it.name, "") }
                        d.setting("server", linked.url)
                        device = linked
                        result = "จับคู่แล้ว เลือกบริการที่ต้องการเปิด"
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        result = "จับคู่ไม่ได้ ตรวจ URL เครือข่าย ใบรับรอง และรหัสใหม่"
                    } finally {
                        busy = false
                    }
                }
            }
    } else {
        Text(paired.url)
        Tag("อุปกรณ์ " + paired.id)
        Text("เลือกเปิดเป็นรายบริการ ระบบจะถามก่อนส่งทุกครั้ง")
        Feature.entries.forEach { feature ->
            val key = "consent-" + feature.name
            val on = prefs[key] == paired.url
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(feature.label, Modifier.weight(1f))
                Switch(
                    on,
                    { d.setting(key, if (it) paired.url else "") },
                    Modifier.semantics { contentDescription = feature.label },
                )
            }
        }
        Tag("Push • " + pushStatus)
        Text(
            "เปิดไว้เพื่อรับข้อความแม้สลับแอป มีการแจ้งเตือนค้างและใช้แบตเตอรี่เพิ่ม ปิดได้ทุกเมื่อ ถ้าระบบหยุดบริการให้เปิดอีกครั้ง"
        )
        Action(if (live) "ปิด Push" else "เปิดรับ Push") {
            result = ""
            if (live) Push.stop(context)
            else if (Build.VERSION.SDK_INT >= 33 && !Push.allowed(context))
                permission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            else Push.start(context)
        }
        if (live && !busy)
            Link("ส่ง Push ทดสอบมายังเครื่องนี้") {
                busy = true
                scope.launch {
                    try {
                        val id =
                            withContext(Dispatchers.IO) {
                                post(endpoint(paired.url), "test", store.token(paired)).number("id")
                            }
                        result = "เซิร์ฟเวอร์รับแล้ว • รอข้อความหมายเลข $id"
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        result = "ส่งคำขอไม่ได้"
                    } finally {
                        busy = false
                    }
                }
            }
        if (live && last != null) Text("เครื่องได้รับล่าสุด • หมายเลข " + last?.id)
        var confirm by remember { mutableStateOf(false) }
        if (!busy) Link("ยกเลิกการจับคู่") { confirm = true }
        if (confirm)
            AlertDialog(
                onDismissRequest = { confirm = false },
                title = { Text("ยกเลิกการจับคู่และปิด Push หรือไม่") },
                confirmButton = {
                    Link("ยืนยัน") {
                        confirm = false
                        busy = true
                        Push.stop(context)
                        Push.last.value = null
                        scope.launch {
                            try {
                                val revoked = store.unlink(paired)
                                Feature.entries.forEach { d.setting("consent-" + it.name, "") }
                                d.setting("server", "")
                                context
                                    .getSystemService(android.app.NotificationManager::class.java)
                                    .cancel("beta-" + paired.id, 83)
                                device = null
                                result =
                                    if (revoked) "ยกเลิกการจับคู่แล้ว"
                                    else
                                        "ลบการจับคู่ในเครื่องแล้ว โปรดเพิกถอนอุปกรณ์ " +
                                            paired.id +
                                            " ที่เซิร์ฟเวอร์ด้วย"
                            } catch (e: CancellationException) {
                                throw e
                            } catch (_: Exception) {
                                device = store.current()
                                result = "ตรวจการยกเลิกที่เซิร์ฟเวอร์อีกครั้ง"
                            } finally {
                                busy = false
                            }
                        }
                    }
                },
                dismissButton = { Link("กลับ") { confirm = false } },
            )
    }
    if (busy) LinearProgressIndicator()
    if (result.isNotEmpty()) Text(result)
}

@Composable
fun ServiceButton(d: Desk, feature: Feature, message: String, jpeg: String? = null) {
    val context = LocalContext.current.applicationContext
    val settings by d.screenOptions.collectAsStateWithLifecycle()
    val prefs = settings ?: return
    val server = prefs["server"].orEmpty()
    val paired = remember(server) { DeviceStore(context).current() }
    val on = paired != null && server == paired.url && prefs["consent-" + feature.name] == server
    val t = telemetry
    val reduceMotion = app.beta.ui.theme.BetaThemeTokens.reduceMotion
    key(message, jpeg, server, on) {
        val scope = rememberCoroutineScope()
        var reply by remember { mutableStateOf("") }
        var replySeq by remember { mutableIntStateOf(0) }
        var busy by remember { mutableStateOf(false) }
        var review by remember { mutableStateOf(false) }
        var external by remember { mutableStateOf(jpeg != null) }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(app.beta.ui.theme.BetaSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!busy && jpeg == null && feature in listOf(Feature.CHAT, Feature.FOOD)) {
                app.beta.ui.components.BetaChip(
                    label = if (feature == Feature.FOOD) "ประเมินอาหารในเครื่อง" else "ถาม AI ในเครื่อง",
                    selected = false,
                    onClick = {
                        busy = true
                        scope.launch {
                            try {
                                reply = LocalAI.answer(context, message, feature == Feature.FOOD)
                                replySeq += 1
                            } catch (e: CancellationException) {
                                throw e
                            } catch (_: Exception) {
                                reply = "ยังอ่านโมเดลในเครื่องไม่ได้"
                                replySeq += 1
                            } finally {
                                busy = false
                            }
                        }
                    },
                )
            }
            if (on && !busy) {
                app.beta.ui.components.BetaChip(
                    label = feature.label + " • เซิร์ฟเวอร์",
                    selected = false,
                    onClick = {
                        external = jpeg != null
                        review = true
                    },
                )
            }
        }

        androidx.compose.animation.AnimatedVisibility(
            visible = busy,
            enter = app.beta.ui.motion.BetaTransitions.panelEnter(reduceMotion),
            exit = app.beta.ui.motion.BetaTransitions.panelExit(reduceMotion),
        ) {
            app.beta.ui.components.BetaCard(
                padding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                accentBorder = t.accent.copy(alpha = 0.45f),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    app.beta.ui.motion.BetaTypingDots(color = t.accent)
                    Text(
                        text = "เบต้ากำลังคิดคำตอบ...",
                        color = t.muted,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }

        if (review && paired != null) {
            app.beta.ui.components.BetaDialog(
                onDismissRequest = { review = false },
                title = feature.label,
                confirmLabel = if (external) "ยินยอมให้ส่งต่อครั้งนี้" else "อนุญาตและส่งครั้งนี้",
                onConfirm = {
                    review = false
                    busy = true
                    scope.launch {
                        try {
                            val current = d.options.value.orEmpty()
                            check(current["server"] == paired.url)
                            reply =
                                ask(
                                    HttpsAssistant(DeviceStore(context), paired, external),
                                    current,
                                    feature,
                                    message,
                                    jpeg,
                                )
                            replySeq += 1
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: GatewayError) {
                            reply =
                                when (e.status) {
                                    401 -> "การจับคู่หมดอายุ กรุณาจับคู่ใหม่"
                                    503 ->
                                        "เซิร์ฟเวอร์ยังไม่ได้เปิดโมเดลภายนอก ใช้ข้อความในเครื่องได้ค่ะ"
                                    else -> "บริการไม่พร้อม ลองใหม่อีกครั้งค่ะ"
                                }
                            replySeq += 1
                        } catch (_: Exception) {
                            reply = "ติดต่อบริการไม่ได้ ใช้สมุดในเครื่องต่อได้ค่ะ"
                            replySeq += 1
                        } finally {
                            busy = false
                        }
                    }
                },
                dismissLabel = "ยกเลิก",
                onDismiss = { review = false },
            ) {
                Column(
                    Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(app.beta.ui.theme.BetaSpacing.xs),
                ) {
                    Text(
                        "ส่งเฉพาะข้อมูลต่อไปนี้ไปยัง $server",
                        style = MaterialTheme.typography.bodySmall,
                        color = t.muted,
                    )
                    if (message.isNotBlank()) {
                        Text(message, style = MaterialTheme.typography.bodyMedium, color = t.ink)
                    }
                    if (jpeg != null) Photo(jpeg, "รูปที่จะส่ง")
                    if (feature != Feature.SEARCH && jpeg == null) {
                        Link((if (external) "✓ " else "") + "ใช้โมเดลภายนอกของเซิร์ฟเวอร์") {
                            external = !external
                        }
                    }
                    Text(
                        if (external)
                            "เซิร์ฟเวอร์จะส่งข้อมูลนี้ต่อไปยังผู้ให้บริการโมเดลที่ตั้งค่าไว้ ตรวจว่าคุณยอมรับวิธีใช้ข้อมูลก่อนส่ง"
                        else "ประมวลผลด้วยโมเดลและคู่มือที่อยู่บนเซิร์ฟเวอร์",
                        style = MaterialTheme.typography.bodySmall,
                        color = t.muted,
                    )
                }
            }
        }

        androidx.compose.animation.AnimatedVisibility(
            visible = reply.isNotBlank(),
            enter = app.beta.ui.motion.BetaTransitions.panelEnter(reduceMotion),
            exit = app.beta.ui.motion.BetaTransitions.panelExit(reduceMotion),
        ) {
            app.beta.ui.components.BetaCard(
                accentBorder = t.accent.copy(alpha = 0.45f),
                padding = PaddingValues(app.beta.ui.theme.BetaSpacing.md),
            ) {
                Tag("คำตอบ • ตรวจข้อมูลก่อนใช้ ไม่มีการบันทึกอัตโนมัติ")
                app.beta.ui.motion.BetaStreamingText(
                    text = reply,
                    streamKey = replySeq,
                    color = t.ink,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Link("ล้างคำตอบ") { reply = "" }
            }
        }
    }
}

@Composable
fun PushInbox() {
    val context = LocalContext.current.applicationContext
    val recent by Push.last.collectAsStateWithLifecycle()
    val store = remember { DeviceStore(context) }
    var rows by remember { mutableStateOf(emptyList<PushEvent>()) }
    LaunchedEffect(recent) { rows = withContext(Dispatchers.IO) { store.inbox() } }
    if (rows.isEmpty()) return
    var show by remember { mutableStateOf(false) }
    app.beta.ui.components.BetaChip(
        label = "กล่อง Push • " + rows.first().label,
        selected = true,
        onClick = { show = true },
    )
    if (show) {
        app.beta.ui.components.BetaDialog(
            onDismissRequest = { show = false },
            title = "Push ล่าสุดในเครื่อง",
            confirmLabel = "ปิด",
            onConfirm = { show = false },
            dismissLabel = "ล้างกล่อง Push",
            onDismiss = {
                store.clearInbox()
                rows = emptyList()
                show = false
            },
        ) {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(app.beta.ui.theme.BetaSpacing.xs),
            ) {
                for (row in rows) {
                    Text(
                        "${row.id} • ${row.label}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = telemetry.ink,
                        modifier = Modifier.padding(vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun GeminiVisionSettings(context: android.content.Context) {
    val t = telemetry
    val store = remember(context) { GeminiStore(context.applicationContext) }
    var saved by remember { mutableStateOf(store.hasKey()) }
    var model by remember { mutableStateOf(store.model()) }
    var apiKey by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    TelemetryCard(accentBorder = if (saved) t.lime.copy(alpha = 0.55f) else null) {
        LiveBadge(
            label = if (saved) "GEMINI VISION • พร้อมใช้" else "GEMINI VISION • ยังไม่ตั้งค่า",
            active = saved,
            color = if (saved) t.lime else t.accent,
        )
        Title("สแกนอาหารและฉลาก 7-11 (Gemini)")
        Text(
            "เก็บคีย์เข้ารหัสด้วย Android Keystore เฉพาะในเครื่อง ไม่รวมในไฟล์สำรองข้อมูล และส่งภาพเฉพาะตอนคุณกดสแกน",
            color = t.muted,
            fontSize = 12.sp,
            lineHeight = 18.sp,
        )
        TelemetrySegmented(
            labels = listOf("gemini-2.5-flash", "gemini-2.5-flash-lite"),
            selected = model,
        ) { chosen ->
            model = chosen
            if (saved) {
                store.readKey()?.let { existing ->
                    runCatching { store.save(existing, chosen) }
                        .onSuccess { message = "เปลี่ยนโมเดลเป็น $chosen แล้ว" }
                }
            }
        }
        app.beta.ui.components.BetaTextField(
            label =
                if (saved) "ใส่ Gemini API Key ใหม่เพื่อเปลี่ยน"
                else "Gemini API Key (Google AI Studio)",
            value = apiKey,
            onValueChange = { apiKey = it.take(256) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Action("บันทึก Gemini Key") {
                val input = apiKey
                runCatching { store.save(input, model) }
                    .onSuccess {
                        apiKey = ""
                        saved = true
                        message = "บันทึกคีย์เข้ารหัสในเครื่องแล้ว พร้อมสแกนอาหารได้เลย"
                    }
                    .onFailure {
                        message = "ตรวจรูปแบบ API Key อีกครั้ง (ความยาวอย่างน้อย 16 ตัวและไม่มีช่องว่าง)"
                    }
            }
        }
        if (saved) {
            Link("ลบ Gemini Key ออกจากเครื่อง") {
                store.clear()
                saved = false
                message = "ลบคีย์ออกจากเครื่องแล้ว"
            }
        }
        if (message.isNotEmpty()) {
            Text(message, color = if (saved) t.lime else t.muted, fontSize = 12.sp)
        }
    }
}
