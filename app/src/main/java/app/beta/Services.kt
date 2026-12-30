package app.beta

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.*
import app.beta.ui.components.BetaCard
import app.beta.ui.components.BetaDialog
import app.beta.ui.components.BetaOutlinedButton
import app.beta.ui.components.BetaPrimaryButton
import app.beta.ui.components.BetaSkeletonBox
import app.beta.ui.components.BetaTextField
import app.beta.ui.motion.BetaMotionSpec
import app.beta.ui.motion.BetaTransitions
import app.beta.ui.motion.betaErrorShake
import app.beta.ui.motion.betaSmoothContentSize
import app.beta.ui.motion.betaStaggeredItem
import app.beta.ui.theme.BetaRadius
import app.beta.ui.theme.BetaSpacing
import app.beta.ui.theme.BetaThemeTokens
import app.beta.ui.theme.BetaTouchTarget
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
    val t = telemetry
    val sem = BetaThemeTokens.semantic
    val reduceMotion = BetaThemeTokens.reduceMotion
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val store = remember { DeviceStore(context.applicationContext) }
    val scope = rememberCoroutineScope()
    var device by remember { mutableStateOf(store.current()) }
    var url by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf("") }
    var errorSeq by remember { mutableIntStateOf(0) }
    var expanded by rememberSaveable { mutableStateOf(true) }
    val pushStatus by Push.state.collectAsStateWithLifecycle()
    val live by Push.running.collectAsStateWithLifecycle()
    val last by Push.last.collectAsStateWithLifecycle()
    val permission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
            if (allowed && device != null) Push.start(context)
            else {
                result = "ไม่ได้เปิด Push เพราะไม่มีสิทธิ์แจ้งเตือน"
                errorSeq += 1
            }
        }
    val paired = device

    GeminiVisionSettings(context)

    val chevronAngleState =
        animateFloatAsState(
            targetValue = if (expanded) 180f else 0f,
            animationSpec = BetaMotionSpec.tactileSpring(reduceMotion),
            label = "serviceChevron",
        )

    BetaCard(
        modifier = Modifier.betaStaggeredItem(4, "profile-services").betaSmoothContentSize(),
        accentBorder = if (paired != null) sem.success.copy(alpha = 0.45f) else null,
    ) {
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .heightIn(min = BetaTouchTarget.min)
                    .clip(RoundedCornerShape(BetaRadius.md))
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        expanded = !expanded
                    },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BetaSpacing.sm),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(BetaSpacing.xxs),
            ) {
                LiveBadge(
                    label = if (paired != null) "SERVER • เชื่อมแล้ว" else "SERVER • โหมดในเครื่อง",
                    active = paired != null,
                    color = if (paired != null) sem.success else t.accent,
                )
                Title("AI และ Push")
            }
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowDown,
                contentDescription = if (expanded) "ซ่อนตั้งค่า AI และ Push" else "แสดงตั้งค่า AI และ Push",
                tint = t.muted,
                modifier = Modifier.size(24.dp).graphicsLayer { rotationZ = chevronAngleState.value },
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = BetaTransitions.panelEnter(reduceMotion),
            exit = BetaTransitions.panelExit(reduceMotion),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(BetaSpacing.sm)) {
                Text(
                    "AI ในเครื่องตอบคำถามสั้น ๆ ได้โดยไม่ใช้อินเทอร์เน็ต การเตือนในเครื่องทำงานแยกจาก Push",
                    color = t.muted,
                    style = MaterialTheme.typography.bodySmall,
                )
                if (paired == null) {
                    BetaTextField(
                        label = "ที่อยู่เซิร์ฟเวอร์ HTTPS",
                        value = url,
                        onValueChange = { url = it },
                        singleLine = true,
                    )
                    BetaTextField(
                        label = "รหัสจับคู่ครั้งเดียว",
                        value = code,
                        onValueChange = { code = it.take(128) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                    )
                    Text(
                        "เชื่อมเฉพาะเซิร์ฟเวอร์ที่ไว้ใจได้ การจับคู่ส่งรหัสอย่างเดียว",
                        color = t.muted,
                        style = MaterialTheme.typography.bodySmall,
                    )
                    if (!busy) {
                        BetaPrimaryButton(
                            label = "จับคู่เซิร์ฟเวอร์",
                            onClick = {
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
                                        errorSeq += 1
                                    } finally {
                                        busy = false
                                    }
                                }
                            },
                        )
                    }
                } else {
                    Column(
                        modifier =
                            Modifier.fillMaxWidth()
                                .clip(RoundedCornerShape(BetaRadius.md))
                                .background(t.surfaceRaised)
                                .border(1.dp, t.borderSubtle, RoundedCornerShape(BetaRadius.md))
                                .padding(BetaSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(BetaSpacing.xxs),
                    ) {
                        Text(paired.url, color = t.ink, style = MaterialTheme.typography.titleSmall)
                        Tag("อุปกรณ์ " + paired.id)
                    }
                    Text(
                        "เลือกเปิดเป็นรายบริการ ระบบจะถามก่อนส่งทุกครั้ง",
                        color = t.muted,
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Feature.entries.forEach { feature ->
                        val key = "consent-" + feature.name
                        val on = prefs[key] == paired.url
                        Row(
                            modifier =
                                Modifier.fillMaxWidth()
                                    .heightIn(min = BetaTouchTarget.min)
                                    .clip(RoundedCornerShape(BetaRadius.md))
                                    .background(t.surfaceRaised)
                                    .border(1.dp, t.borderSubtle, RoundedCornerShape(BetaRadius.md))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        d.setting(key, if (!on) paired.url else "")
                                    }
                                    .padding(horizontal = BetaSpacing.md, vertical = BetaSpacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                feature.label,
                                modifier = Modifier.weight(1f),
                                color = t.ink,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Switch(
                                checked = on,
                                onCheckedChange = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    d.setting(key, if (it) paired.url else "")
                                },
                                modifier = Modifier.semantics { contentDescription = feature.label },
                            )
                        }
                    }
                    HorizontalDivider(color = t.borderSubtle)
                    LiveBadge(
                        label = "Push • " + pushStatus,
                        active = live,
                        color = if (live) sem.success else t.muted,
                    )
                    Text(
                        "เปิดไว้เพื่อรับข้อความแม้สลับแอป มีการแจ้งเตือนค้างและใช้แบตเตอรี่เพิ่ม ปิดได้ทุกเมื่อ ถ้าระบบหยุดบริการให้เปิดอีกครั้ง",
                        color = t.muted,
                        style = MaterialTheme.typography.bodySmall,
                    )
                    BetaPrimaryButton(
                        label = if (live) "ปิด Push" else "เปิดรับ Push",
                        onClick = {
                            result = ""
                            if (live) Push.stop(context)
                            else if (Build.VERSION.SDK_INT >= 33 && !Push.allowed(context))
                                permission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                            else Push.start(context)
                        },
                    )
                    if (live && !busy) {
                        BetaOutlinedButton(
                            label = "ส่ง Push ทดสอบมายังเครื่องนี้",
                            onClick = {
                                busy = true
                                scope.launch {
                                    try {
                                        val id =
                                            withContext(Dispatchers.IO) {
                                                post(endpoint(paired.url), "test", store.token(paired))
                                                    .number("id")
                                            }
                                        result = "เซิร์ฟเวอร์รับแล้ว • รอข้อความหมายเลข $id"
                                    } catch (e: CancellationException) {
                                        throw e
                                    } catch (_: Exception) {
                                        result = "ส่งคำขอไม่ได้"
                                        errorSeq += 1
                                    } finally {
                                        busy = false
                                    }
                                }
                            },
                        )
                    }
                    if (live && last != null) {
                        Text(
                            "เครื่องได้รับล่าสุด • หมายเลข " + last?.id,
                            color = sem.success,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    var confirm by remember { mutableStateOf(false) }
                    if (!busy) {
                        BetaOutlinedButton(
                            label = "ยกเลิกการจับคู่",
                            onClick = { confirm = true },
                        )
                    }
                    if (confirm) {
                        BetaDialog(
                            onDismissRequest = { confirm = false },
                            title = "ยกเลิกการจับคู่และปิด Push หรือไม่",
                            confirmLabel = "ยืนยัน",
                            onConfirm = {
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
                                        errorSeq += 1
                                    } finally {
                                        busy = false
                                    }
                                }
                            },
                            dismissLabel = "กลับ",
                            onDismiss = { confirm = false },
                        ) {
                            Text(
                                "สิทธิ์การใช้งานบริการ AI จากเซิร์ฟเวอร์และการรับ Push บนเครื่องนี้จะถูกปิดทันที",
                                color = t.muted,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
                if (busy) {
                    Column(verticalArrangement = Arrangement.spacedBy(BetaSpacing.xs)) {
                        BetaSkeletonBox(modifier = Modifier.fillMaxWidth().height(16.dp))
                        Text(
                            "กำลังเชื่อมต่อเซิร์ฟเวอร์...",
                            color = t.muted,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                if (result.isNotEmpty()) {
                    val isError =
                        result.contains("ไม่ได้") || result.contains("ไม่มีสิทธิ์") || result.contains("ตรวจ")
                    Box(
                        modifier =
                            Modifier.fillMaxWidth()
                                .betaErrorShake(errorSeq)
                                .clip(RoundedCornerShape(BetaRadius.md))
                                .background(if (isError) sem.errorContainer else sem.successContainer)
                                .border(
                                    1.dp,
                                    (if (isError) sem.error else sem.success).copy(alpha = 0.4f),
                                    RoundedCornerShape(BetaRadius.md),
                                )
                                .padding(horizontal = BetaSpacing.sm, vertical = BetaSpacing.xs)
                    ) {
                        Text(
                            result,
                            color = if (isError) sem.error else sem.success,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
    }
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
    val sem = BetaThemeTokens.semantic
    val reduceMotion = BetaThemeTokens.reduceMotion
    val haptic = LocalHapticFeedback.current
    val store = remember(context) { GeminiStore(context.applicationContext) }
    var saved by remember { mutableStateOf(store.hasKey()) }
    var model by remember { mutableStateOf(store.model()) }
    var apiKey by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var errorSeq by remember { mutableIntStateOf(0) }
    var expanded by rememberSaveable { mutableStateOf(true) }
    val chevronAngleState =
        animateFloatAsState(
            targetValue = if (expanded) 180f else 0f,
            animationSpec = BetaMotionSpec.tactileSpring(reduceMotion),
            label = "geminiChevron",
        )

    BetaCard(
        modifier = Modifier.betaStaggeredItem(3, "profile-gemini").betaSmoothContentSize(),
        accentBorder = if (saved) sem.success.copy(alpha = 0.55f) else null,
    ) {
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .heightIn(min = BetaTouchTarget.min)
                    .clip(RoundedCornerShape(BetaRadius.md))
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        expanded = !expanded
                    },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BetaSpacing.sm),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(BetaSpacing.xxs),
            ) {
                LiveBadge(
                    label = if (saved) "GEMINI VISION • พร้อมใช้" else "GEMINI VISION • ยังไม่ตั้งค่า",
                    active = saved,
                    color = if (saved) sem.success else t.accent,
                )
                Title("สแกนอาหารและฉลาก 7-11 (Gemini)")
            }
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowDown,
                contentDescription = if (expanded) "ซ่อนตั้งค่า Gemini Vision" else "แสดงตั้งค่า Gemini Vision",
                tint = t.muted,
                modifier = Modifier.size(24.dp).graphicsLayer { rotationZ = chevronAngleState.value },
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = BetaTransitions.panelEnter(reduceMotion),
            exit = BetaTransitions.panelExit(reduceMotion),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(BetaSpacing.sm)) {
                Text(
                    "เก็บคีย์เข้ารหัสด้วย Android Keystore เฉพาะในเครื่อง ไม่รวมในไฟล์สำรองข้อมูล และส่งภาพเฉพาะตอนคุณกดสแกน",
                    color = t.muted,
                    style = MaterialTheme.typography.bodySmall,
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
                BetaTextField(
                    label =
                        if (saved) "ใส่ Gemini API Key ใหม่เพื่อเปลี่ยน"
                        else "Gemini API Key (Google AI Studio)",
                    value = apiKey,
                    onValueChange = { apiKey = it.take(256) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                )
                BetaPrimaryButton(
                    label = "บันทึก Gemini Key",
                    onClick = {
                        val input = apiKey
                        runCatching { store.save(input, model) }
                            .onSuccess {
                                apiKey = ""
                                saved = true
                                message = "บันทึกคีย์เข้ารหัสในเครื่องแล้ว พร้อมสแกนอาหารได้เลย"
                            }
                            .onFailure {
                                message =
                                    "ตรวจรูปแบบ API Key อีกครั้ง (ความยาวอย่างน้อย 16 ตัวและไม่มีช่องว่าง)"
                                errorSeq += 1
                            }
                    },
                )
                if (saved) {
                    BetaOutlinedButton(
                        label = "ลบ Gemini Key ออกจากเครื่อง",
                        onClick = {
                            store.clear()
                            saved = false
                            message = "ลบคีย์ออกจากเครื่องแล้ว"
                        },
                    )
                }
                if (message.isNotEmpty()) {
                    val isError = message.contains("ตรวจรูปแบบ")
                    Box(
                        modifier =
                            Modifier.fillMaxWidth()
                                .betaErrorShake(errorSeq)
                                .clip(RoundedCornerShape(BetaRadius.md))
                                .background(if (isError) sem.errorContainer else sem.successContainer)
                                .border(
                                    1.dp,
                                    (if (isError) sem.error else sem.success).copy(alpha = 0.4f),
                                    RoundedCornerShape(BetaRadius.md),
                                )
                                .padding(horizontal = BetaSpacing.sm, vertical = BetaSpacing.xs)
                    ) {
                        Text(
                            message,
                            color = if (isError) sem.error else sem.success,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
    }
}
