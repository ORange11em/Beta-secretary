package app.beta

import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.animation.*
import androidx.compose.animation.core.*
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
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.*
import app.beta.ui.components.BetaCard
import app.beta.ui.components.BetaCatPawProgressRow
import app.beta.ui.components.BetaChip
import app.beta.ui.components.BetaDieCutSticker
import app.beta.ui.components.BetaEmptyState
import app.beta.ui.components.BetaOutlinedButton
import app.beta.ui.components.BetaPrimaryButton
import app.beta.ui.components.BetaSkeletonBox
import app.beta.ui.components.BetaTextField
import app.beta.ui.motion.BetaAnimatedCheckmark
import app.beta.ui.motion.BetaBreathingAura
import app.beta.ui.motion.BetaMiniConfettiBurst
import app.beta.ui.motion.BetaMotionDuration
import app.beta.ui.motion.BetaMotionEasing
import app.beta.ui.motion.BetaMotionSpec
import app.beta.ui.motion.BetaStrikethroughText
import app.beta.ui.motion.BetaTransitions
import app.beta.ui.motion.betaAnimateItem
import app.beta.ui.motion.betaErrorShake
import app.beta.ui.motion.betaSmoothContentSize
import app.beta.ui.motion.betaStaggeredItem
import app.beta.ui.motion.pressScale
import app.beta.ui.theme.BetaRadius
import app.beta.ui.theme.BetaSpacing
import app.beta.ui.theme.BetaThemeTokens
import app.beta.ui.theme.BetaTouchTarget
import app.beta.ui.theme.stitchedBorder
import java.time.*
import java.util.Locale
import kotlinx.coroutines.*
import kotlinx.serialization.json.*

fun LazyListScope.care(d: Desk, b: Obj, prefs: Prefs, now: LocalDateTime, go: Go) {
    val ordered = prefs["order"]?.split(",")?.filter { it in modules } ?: modules
    val hidden = prefs["hidden"].orEmpty().split(",").filter { it in modules }
    val todayKey = now.toLocalDate().toString()
    val todayDay = b.day(todayKey)

    item("resume") {
        BetaCard(modifier = Modifier.betaStaggeredItem(0, "care-resume")) {
            LiveBadge("WELLNESS • " + thaiDate(now.toLocalDate()), active = true)
            Title(prefs["goal"].orEmpty().ifBlank { "วันนี้อยากดูแลตัวเองแบบไหน" })
            prefs["latest"]
                ?.takeIf { it in modules && it !in hidden }
                ?.let { key -> Action("ทำต่อ • " + titles[key]) { go(key) } }
        }
    }

    itemsIndexed(ordered, key = { _, it -> it }) { idx, key ->
        val t = telemetry
        val sem = BetaThemeTokens.semantic
        val reduceMotion = BetaThemeTokens.reduceMotion
        val isHidden = key in hidden
        val cardAlphaState =
            animateFloatAsState(
                targetValue = if (isHidden) 0.55f else 1f,
                animationSpec = BetaMotionSpec.enterTween(reduceMotion, BetaMotionDuration.short),
                label = "careAlpha",
            )
        val badgeText =
            when (key) {
                "water" ->
                    todayDay.text("waterMl").takeIf { it.isNotBlank() }?.let { "$it มล." } ?: "ยังไม่บันทึก"
                "workout" -> {
                    val w = todayDay.obj("workout")
                    val tp = TrainingProgramStore.get(LocalContext.current)
                    val sched = tp.scheduleFor(now.toLocalDate(), w.text("overrideProgramId"))
                    val lvl = TrainingLevel.fromLabel(prefs["level"] ?: "ปานกลาง")
                    val noEq = prefs["noEquipment"] == "true"
                    val ids = tp.sessionCheckIds(sched, lvl, noEq)
                    val done = ids.count { w.obj("checks").text(it) == "true" }
                    "${sched.label} • $done/${ids.size}"
                }
                "food" ->
                    totals(todayDay.obj("nutrition"))?.let { "${it.kcal} kcal • โปรตีน ${it.protein} ก." }
                        ?: "ยังไม่บันทึกมื้อ"
                "checkin" -> todayDay.text("mood").ifBlank { "เช็กอารมณ์วันนี้" }
                "sleep" ->
                    if (b.obj("activeSleepSession").number("startedAt") > 0) "กำลังจับเวลานอน"
                    else
                        todayDay.obj("sleep").text("durationMins").takeIf { it.isNotBlank() }
                            ?.let { "นอน $it นาที" } ?: "ยังไม่บันทึก"
                "health" ->
                    todayDay.text("steps").takeIf { it.isNotBlank() }?.let { "$it ก้าว" } ?: "ก้าวเดิน • ท่าทาง"
                "progress" ->
                    b.rows("bodyLogs").maxByOrNull { it.text("date") }?.text("weightKg")
                        ?.takeIf { it.isNotBlank() }?.let { "ล่าสุด $it กก." } ?: "สัดส่วน • สัปดาห์"
                else -> ""
            }
        BetaCard(
            modifier =
                betaAnimateItem()
                    .betaStaggeredItem(1 + idx, "care-mod-$key")
                    .graphicsLayer { alpha = cardAlphaState.value },
            padding = PaddingValues(horizontal = BetaSpacing.md, vertical = BetaSpacing.sm),
            onClick = if (isHidden) null else ({ go(key) }),
            onClickLabel = "เปิดหน้า${titles.getValue(key)}",
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(BetaSpacing.xs),
            ) {
                Box(
                    Modifier.width(4.dp)
                        .height(34.dp)
                        .clip(RoundedCornerShape(BetaRadius.pill))
                        .background(if (isHidden) t.border else t.accent)
                )
                Column(
                    Modifier.weight(1f).padding(start = BetaSpacing.xs),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        titles.getValue(key),
                        color = t.ink,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    if (badgeText.isNotBlank()) {
                        Text(
                            badgeText,
                            color = if (isHidden) t.muted else sem.accentText,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                if (key != ordered.first()) {
                    Link("ขึ้นบน") {
                        d.setting("order", (listOf(key) + (ordered - key)).joinToString(","))
                    }
                }
                Link(if (isHidden) "เปิด" else "ซ่อน") {
                    d.setting(
                        "hidden",
                        (if (isHidden) hidden - key else hidden + key).joinToString(","),
                    )
                }
            }
        }
    }

    item("history") { SectionHeader("7 วันที่ผ่านมา") }

    val weekDays = (0..6).map { now.toLocalDate().minusDays(it.toLong()) }
    itemsIndexed(weekDays, key = { _, it -> "day" + it }) { idx, date ->
        val t = telemetry
        val sem = BetaThemeTokens.semantic
        val day = b.day(date.toString())
        val hasData = !day.isEmpty()
        BetaCard(
            modifier = betaAnimateItem().betaStaggeredItem(idx, "care-day-$date"),
            padding = PaddingValues(horizontal = BetaSpacing.md, vertical = BetaSpacing.sm),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(BetaSpacing.sm),
            ) {
                Box(
                    Modifier.size(8.dp)
                        .clip(CircleShape)
                        .background(if (hasData) sem.success else t.border)
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Tag(thaiDate(date))
                    Text(
                        if (!hasData) "ยังไม่ได้บันทึก" else daySummary(day),
                        color = if (hasData) t.ink else t.muted,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}

fun daySummary(day: Obj) =
    listOf("waterMl" to "มล.", "steps" to "ก้าว", "mood" to "")
        .mapNotNull { (k, unit) -> day.text(k).takeIf { it.isNotBlank() }?.plus(" $unit") }
        .plus(
            day.obj("sleep").text("durationMins").takeIf { it.isNotBlank() }?.let { "นอน $it นาที" }
        )
        .filterNotNull()
        .joinToString(" • ")
        .ifBlank { "มีบันทึกกิจกรรม" }

fun LazyListScope.module(
    page: String,
    d: Desk,
    b: Obj,
    prefs: Prefs,
    now: LocalDateTime,
    go: Go,
    slot: Int = 0,
) {
    val key = now.toLocalDate().toString()
    val day = b.day(key)
    if (page !in setOf("workout", "food"))
        item("summary") { Tag(thaiDate(now.toLocalDate()) + " • " + daySummary(day)) }
    item(page) {
        Stack {
            fun save(msg: String, vararg fields: Pair<String, JsonElement>) =
                d.edit(b, msg, b.editDay(key, day.change(*fields)))
            when (page) {
                "water" -> {
                    val t = telemetry
                    val sem = BetaThemeTokens.semantic
                    val reduceMotion = BetaThemeTokens.reduceMotion
                    val qty = day.number("waterMl")
                    val bottleSaved = b.text("bottleMl").toIntOrNull()?.takeIf { it in 1..9999 }
                    val fillState =
                        animateFloatAsState(
                            targetValue = (qty % 1000).toFloat() / 1000f,
                            animationSpec = BetaMotionSpec.smoothSpring(reduceMotion),
                            label = "water",
                        )
                    var prevLiters by remember { mutableLongStateOf(qty / 1000L) }
                    var burst by remember { mutableIntStateOf(0) }
                    LaunchedEffect(qty) {
                        val liters = qty / 1000L
                        if (liters > prevLiters) burst += 1
                        prevLiters = liters
                    }

                    Box(Modifier.fillMaxWidth().betaStaggeredItem(0, "water-hero")) {
                        BetaCard(
                            modifier =
                                Modifier.stitchedBorder(
                                    inset = 6.dp,
                                    color =
                                        if (qty >= 2000L) sem.success.copy(alpha = 0.55f)
                                        else sem.stitchedBorder,
                                ),
                            containerColor = sem.babyBlueContainer,
                            accentBorder = if (qty >= 2000L) sem.success.copy(alpha = 0.55f) else null,
                        ) {
                            LiveBadge(
                                label = if (qty >= 2000L) "HYDRATION • ครบ 2 ลิตรแล้ว" else "HYDRATION TRACKER",
                                active = qty > 0L,
                                color = if (qty >= 2000L) sem.success else sem.babyBlueAccent,
                            )
                            TelemetryStat(
                                label = "น้ำดื่มวันนี้",
                                value = if ("waterMl" in day && day["waterMl"] != JsonNull) "$qty" else "0",
                                unit = "มล.",
                                valueColor = if (qty >= 2000L) sem.success else t.ink,
                                large = true,
                            )
                            Text(
                                "ครบ ${qty / 1000} ลิตร • ส่วนที่เพิ่ม ${qty % 1000} มล.",
                                color = t.muted,
                                style = MaterialTheme.typography.bodySmall,
                            )
                            LinearProgressIndicator(
                                progress = { fillState.value },
                                modifier =
                                    Modifier.fillMaxWidth()
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(BetaRadius.pill)),
                                color = if (qty >= 2000L) sem.success else sem.babyBlueAccent,
                                trackColor = t.ink.copy(alpha = 0.12f),
                            )
                            BetaCatPawProgressRow(
                                waterMl = qty,
                                waterGoalMl = 2000L,
                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            )
                        }
                        BetaMiniConfettiBurst(trigger = burst, modifier = Modifier.matchParentSize())
                    }

                    BetaCard(modifier = Modifier.betaStaggeredItem(1, "water-input")) {
                        var ml by draft(d, "drink", "250")
                        Tag("เพิ่มด่วน")
                        val quickPresets =
                            listOfNotNull("250", "500", bottleSaved?.toString()).distinct()
                        Choices(quickPresets.map { "+$it มล." }, "+$ml มล.") { chosen ->
                            ml = chosen.removePrefix("+").removeSuffix(" มล.")
                        }
                        BetaTextField(
                            label = "ปริมาณ (มล.)",
                            value = ml,
                            onValueChange = { ml = it },
                            singleLine = true,
                            keyboardOptions =
                                androidx.compose.foundation.text.KeyboardOptions(
                                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                                ),
                        )
                        val drinkId = rememberSaveable(ml, key) { opId() }
                        Action("เพิ่มน้ำดื่ม") {
                            if (ml.isNotBlank())
                                d.send("ดื่มน้ำ $ml มล.", LocalDateTime.now(), false, drinkId)
                        }
                    }

                    BetaCard(modifier = Modifier.betaStaggeredItem(2, "water-bottle")) {
                        Tag("ขวดประจำ")
                        var size by
                            rememberSaveable(b.text("bottleMl")) { mutableStateOf(b.text("bottleMl")) }
                        BetaTextField(
                            label = "ขนาดขวดที่ใช้ประจำ (มล.)",
                            value = size,
                            onValueChange = { size = it },
                            singleLine = true,
                            keyboardOptions =
                                androidx.compose.foundation.text.KeyboardOptions(
                                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                                ),
                        )
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Link("จำขนาดขวด") {
                                d.proposeEdit { book ->
                                    val bottleVal = size.toInt().also { require(it in 1..9999) }
                                    Proposal(
                                        "ขวดละ $bottleVal มล.",
                                        book.change("bottleMl" to JsonPrimitive(bottleVal)),
                                    )
                                }
                            }
                            Link("แก้จำนวนขวดผ่านแชต") { go("chat") }
                        }
                    }
                }
                "workout" -> Workout(d, b, key, prefs, slot, go)
                "food" -> Food(d, b, key, prefs, slot, go)
                "health" -> {
                    val t = telemetry
                    val sem = BetaThemeTokens.semantic
                    val haptic = LocalHapticFeedback.current
                    var steps by rememberSaveable(key) { mutableStateOf(day.text("steps")) }
                    var symptoms by
                        rememberSaveable(key) {
                            mutableStateOf(day.obj("healthNotes").text("general"))
                        }

                    BetaCard(modifier = Modifier.betaStaggeredItem(0, "health-steps")) {
                        LiveBadge("DAILY HEALTH", active = steps.isNotBlank())
                        TelemetryStat(
                            label = "ก้าวเดินวันนี้",
                            value = day.text("steps").ifBlank { "0" },
                            unit = "ก้าว",
                            large = true,
                        )
                        BetaTextField(
                            label = "ก้าวเดิน",
                            value = steps,
                            onValueChange = { steps = it },
                            singleLine = true,
                            keyboardOptions =
                                androidx.compose.foundation.text.KeyboardOptions(
                                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                                ),
                        )
                        Entry("อาการก่อนฝึกและบันทึกสุขภาพ", symptoms) { symptoms = it }
                        Action("บันทึกสุขภาพ") {
                            if (steps.isNotEmpty() && steps.toLongOrNull() !in 0L..10000000L)
                                d.status.value = "ตรวจจำนวนก้าว"
                            else
                                save(
                                    "บันทึกสุขภาพแล้ว",
                                    "steps" to JsonPrimitive(steps.toLongOrNull()),
                                    "healthNotes" to
                                        day.obj("healthNotes")
                                            .change("general" to JsonPrimitive(symptoms)),
                                )
                        }
                    }

                    BetaCard(modifier = Modifier.betaStaggeredItem(1, "health-posture")) {
                        SectionHeader("ท่าทางและการพัก")
                        for ((field, label) in
                            listOf("postureDesk" to "ท่านั่ง", "postureSleep" to "ท่านอน")) {
                            val checked = day.text(field) == "true"
                            val rowSrc =
                                remember(field) {
                                    androidx.compose.foundation.interaction.MutableInteractionSource()
                                }
                            val rowShape = RoundedCornerShape(BetaRadius.sm)
                            Row(
                                modifier =
                                    Modifier.fillMaxWidth()
                                        .heightIn(min = BetaTouchTarget.min)
                                        .pressScale(rowSrc, 0.96f)
                                        .clip(rowShape)
                                        .background(if (checked) sem.successContainer else t.surfaceRaised)
                                        .border(
                                            1.dp,
                                            if (checked) sem.success.copy(alpha = 0.55f) else t.borderSubtle,
                                            rowShape,
                                        )
                                        .clickable(interactionSource = rowSrc, indication = null) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            save(
                                                "อัปเดตท่าทางแล้ว",
                                                field to JsonPrimitive(!checked),
                                            )
                                        }
                                        .padding(horizontal = BetaSpacing.sm, vertical = BetaSpacing.xs),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(BetaSpacing.sm),
                            ) {
                                Box(
                                    modifier =
                                        Modifier.size(26.dp)
                                            .clip(CircleShape)
                                            .background(if (checked) sem.success else t.surface)
                                            .border(
                                                1.5.dp,
                                                if (checked) sem.success else t.border,
                                                CircleShape,
                                            ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    BetaAnimatedCheckmark(
                                        checked = checked,
                                        size = 16.dp,
                                        color = sem.onSuccess,
                                        strokeWidth = 2.2.dp,
                                    )
                                }
                                Text(
                                    label,
                                    color = t.ink,
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        BetaOutlinedButton(
                            label = "เตือนเปลี่ยนท่าใน 30 นาที",
                            onClick = {
                                d.proposeEdit { book ->
                                    propose(
                                        IntentItem.Event(
                                            "เปลี่ยนท่า",
                                            LocalDateTime.now().plusMinutes(30).withNano(0),
                                            length = 1,
                                        ),
                                        book,
                                        now,
                                    )
                                }
                            },
                        )
                    }
                }
                "sleep" -> {
                    val t = telemetry
                    val sem = BetaThemeTokens.semantic
                    val sleep = day.obj("sleep")
                    val active = b.obj("activeSleepSession")
                    val startedAt = active.number("startedAt")
                    val isSleeping = startedAt > 0L
                    var bed by rememberSaveable(key) { mutableStateOf(sleep.text("bedTime")) }
                    var wake by rememberSaveable(key) { mutableStateOf(sleep.text("wakeTime")) }
                    var quality by rememberSaveable(key) { mutableStateOf(sleep.text("quality")) }

                    var elapsedMins by remember(startedAt) { mutableLongStateOf(0L) }
                    LaunchedEffect(startedAt) {
                        while (startedAt > 0L) {
                            elapsedMins = ((System.currentTimeMillis() - startedAt) / 60_000L).coerceAtLeast(0L)
                            delay(15_000L)
                        }
                    }

                    BetaCard(
                        modifier = Modifier.betaStaggeredItem(0, "sleep-session"),
                        accentBorder = if (isSleeping) t.accent.copy(alpha = 0.6f) else null,
                    ) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BetaSpacing.xs)) {
                                LiveBadge(
                                    label = if (isSleeping) "SLEEPING • กำลังจับเวลา" else "SLEEP TRACKER",
                                    active = isSleeping,
                                    color = if (isSleeping) t.accent else sem.success,
                                )
                                if (isSleeping) {
                                    TelemetryStat(
                                        label = "ระยะเวลาที่นอนไปแล้ว",
                                        value = "${elapsedMins / 60} ชม. ${elapsedMins % 60} น.",
                                        large = true,
                                    )
                                    val bedStart = active.text("bedTime").take(5)
                                    if (bedStart.isNotBlank()) {
                                        Text(
                                            "เริ่มนอนเวลา $bedStart",
                                            color = t.muted,
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                    }
                                } else {
                                    val savedMins = sleep.number("durationMins")
                                    TelemetryStat(
                                        label = "การนอนล่าสุด",
                                        value =
                                            if (savedMins > 0L) "${savedMins / 60} ชม. ${savedMins % 60} น."
                                            else "ยังไม่มีบันทึก",
                                        large = savedMins > 0L,
                                    )
                                }
                            }
                            if (isSleeping) {
                                BetaBreathingAura(
                                    thinking = false,
                                    modifier = Modifier.size(56.dp),
                                    accentColor = t.accent,
                                ) {
                                    Box(
                                        Modifier.size(22.dp)
                                            .clip(CircleShape)
                                            .background(t.accentSoft),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Box(Modifier.size(10.dp).clip(CircleShape).background(t.accent))
                                    }
                                }
                            }
                        }

                        if (isSleeping) {
                            Action("ตื่นแล้ว") {
                                val started =
                                    Instant.ofEpochMilli(startedAt)
                                        .atZone(ZoneId.systemDefault())
                                val date = started.toLocalDate().toString()
                                val stored = b.day(date)
                                val end = ZonedDateTime.now()
                                val update =
                                    stored
                                        .obj("sleep")
                                        .change(
                                            "bedTime" to
                                                JsonPrimitive(
                                                    started.toLocalTime().withNano(0).toString()
                                                ),
                                            "wakeTime" to
                                                JsonPrimitive(end.toLocalTime().withNano(0).toString()),
                                            "durationMins" to
                                                JsonPrimitive(
                                                    Duration.between(started, end).toMinutes()
                                                ),
                                        )
                                d.edit(
                                    b,
                                    "บันทึกคืน $date แล้ว",
                                    b.change("activeSleepSession" to JsonNull)
                                        .editDay(date, stored.change("sleep" to update)),
                                )
                            }
                        } else {
                            Action("เริ่มนอน") {
                                d.edit(
                                    b,
                                    "เริ่มจับเวลาแล้ว",
                                    b.change(
                                        "activeSleepSession" to
                                            buildJsonObject {
                                                put("startedAt", System.currentTimeMillis())
                                                put("active", true)
                                                put("dateKey", key)
                                                put("bedTime", now.toLocalTime().toString())
                                            }
                                    ),
                                )
                            }
                        }
                    }

                    BetaCard(modifier = Modifier.betaStaggeredItem(1, "sleep-manual")) {
                        SectionHeader("บันทึกช่วงนอนเอง")
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(BetaSpacing.xs),
                        ) {
                            Box(Modifier.weight(1f)) { Entry("เข้านอน HH:mm", bed) { bed = it } }
                            Box(Modifier.weight(1f)) { Entry("ตื่น HH:mm", wake) { wake = it } }
                        }
                        Tag("คุณภาพการนอนด่วน")
                        Choices(listOf("หลับสนิท", "ดี", "ตื่นกลางดึก", "ง่วง"), quality) {
                            quality = it
                        }
                        Entry("คุณภาพการนอน", quality) { quality = it }
                        Action("บันทึกช่วงนอน") {
                            val mins = runCatching { duration(bed, wake) }.getOrNull()
                            if (mins == null) d.status.value = "ตรวจเวลาอีกครั้ง"
                            else
                                save(
                                    "นอน $mins นาที",
                                    "sleep" to
                                        sleep.change(
                                            "bedTime" to JsonPrimitive(bed),
                                            "wakeTime" to JsonPrimitive(wake),
                                            "durationMins" to JsonPrimitive(mins),
                                            "quality" to JsonPrimitive(quality),
                                        ),
                                )
                        }
                        Link("ตั้งปลุก") { go("plan") }
                    }
                }
                "checkin" -> {
                    val t = telemetry
                    val sem = BetaThemeTokens.semantic
                    val reduceMotion = BetaThemeTokens.reduceMotion
                    val haptic = LocalHapticFeedback.current
                    val glow = day.obj("glowUp")
                    val goals = remember { listOf("ดูแลผิว", "ยืดตัว", "พักสายตา", "เตรียมเสื้อผ้า") }
                    val doneCount = goals.count { glow.text(it) == "true" }
                    val progressState =
                        animateFloatAsState(
                            targetValue = doneCount.toFloat() / goals.size.toFloat(),
                            animationSpec = BetaMotionSpec.smoothSpring(reduceMotion),
                            label = "checkinProgress",
                        )
                    var confettiTrigger by remember { mutableIntStateOf(0) }

                    BetaCard(modifier = Modifier.betaStaggeredItem(0, "checkin-mood")) {
                        LiveBadge(
                            label = day.text("mood").ifBlank { "MOOD CHECK-IN" },
                            active = day.text("mood").isNotBlank(),
                        )
                        Tag("ความรู้สึกตอนนี้")
                        Choices(listOf("สดใส", "สงบ", "เหนื่อย", "อยากพัก"), day.text("mood")) {
                            save("บันทึกอารมณ์แล้ว", "mood" to JsonPrimitive(it))
                        }
                    }

                    Box(Modifier.fillMaxWidth().betaStaggeredItem(1, "checkin-habits")) {
                        BetaCard(
                            accentBorder =
                                if (doneCount == goals.size) sem.success.copy(alpha = 0.6f) else null
                        ) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Title("ดูแลตัวเอง")
                                Text(
                                    "$doneCount / ${goals.size}",
                                    color = if (doneCount == goals.size) sem.success else t.muted,
                                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                )
                            }
                            LinearProgressIndicator(
                                progress = { progressState.value },
                                modifier =
                                    Modifier.fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(BetaRadius.pill)),
                                color = if (doneCount == goals.size) sem.success else t.accent,
                                trackColor = t.surfaceRaised,
                            )
                            goals.forEach { goal ->
                                val isDone = glow.text(goal) == "true"
                                val rowSrc =
                                    remember(goal) {
                                        androidx.compose.foundation.interaction.MutableInteractionSource()
                                    }
                                val rowShape = RoundedCornerShape(BetaRadius.sm)
                                Row(
                                    modifier =
                                        Modifier.fillMaxWidth()
                                            .heightIn(min = BetaTouchTarget.min)
                                            .pressScale(rowSrc, 0.96f)
                                            .clip(rowShape)
                                            .background(if (isDone) sem.successContainer else t.surfaceRaised)
                                            .border(
                                                1.dp,
                                                if (isDone) sem.success.copy(alpha = 0.55f) else t.borderSubtle,
                                                rowShape,
                                            )
                                            .clickable(
                                                interactionSource = rowSrc,
                                                indication = null,
                                            ) {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                if (!isDone && doneCount + 1 == goals.size) {
                                                    confettiTrigger += 1
                                                }
                                                save(
                                                    "อัปเดตแล้ว",
                                                    "glowUp" to
                                                        glow.change(goal to JsonPrimitive(!isDone)),
                                                )
                                            }
                                            .padding(horizontal = BetaSpacing.sm, vertical = BetaSpacing.xs),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(BetaSpacing.sm),
                                ) {
                                    Box(
                                        modifier =
                                            Modifier.size(26.dp)
                                                .clip(CircleShape)
                                                .background(if (isDone) sem.success else t.surface)
                                                .border(
                                                    1.5.dp,
                                                    if (isDone) sem.success else t.border,
                                                    CircleShape,
                                                ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        BetaAnimatedCheckmark(
                                            checked = isDone,
                                            size = 16.dp,
                                            color = sem.onSuccess,
                                            strokeWidth = 2.2.dp,
                                        )
                                    }
                                    BetaStrikethroughText(
                                        text = goal,
                                        struck = isDone,
                                        color = t.ink,
                                        struckColor = t.muted,
                                        style = MaterialTheme.typography.titleSmall,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                        BetaMiniConfettiBurst(
                            trigger = confettiTrigger,
                            modifier = Modifier.matchParentSize(),
                        )
                    }
                }
                "progress" -> Progress(d, b, key, now)
            }
        }
    }
    if (page == "progress") {
        val bodyLogs = b.rows("bodyLogs").sortedByDescending { it.text("date") }
        item("body-header") {
            SectionHeader("ประวัติสัดส่วน (${bodyLogs.size})")
        }
        if (bodyLogs.isEmpty()) {
            item("body-empty") {
                BetaEmptyState(
                    title = "ยังไม่มีประวัติสัดส่วน",
                    subtitle = "กรอกน้ำหนักหรือสัดส่วนด้านบนเพื่อเริ่มติดตามแนวโน้มรายสัปดาห์",
                    illustration = {
                        BetaDieCutSticker(
                            resId = chibiIds.getValue("beta_progress_0"),
                            contentDescription = "เบต้าสติกเกอร์หน้าความคืบหน้า",
                            size = 100.dp,
                        )
                    },
                )
            }
        } else {
            itemsIndexed(
                bodyLogs,
                key = { _, it -> "body" + it.text("id") },
            ) { idx, row ->
                val t = telemetry
                val reduceMotion = BetaThemeTokens.reduceMotion
                val isSeed = row.text("id").startsWith("seed-")
                val weight = row.text("weightKg").ifBlank { "—" }
                val waist = row.text("waistMinCm").ifBlank { row.text("waistNavelCm").ifBlank { "—" } }
                val hip = row.text("hipCm").ifBlank { "—" }
                BetaCard(
                    modifier =
                        Modifier.animateItem(
                                placementSpec = BetaMotionSpec.offsetSpring(reduceMotion)
                            )
                            .betaStaggeredItem(idx, "body-" + row.text("id")),
                    padding = PaddingValues(BetaSpacing.md),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Tag(row.text("date") + (if (isSeed) " • ค่าเริ่มต้นเดิม" else ""))
                        if (isSeed) {
                            Text(
                                "ข้อมูลอ้างอิง",
                                color = t.muted,
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(BetaSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TelemetryStat(
                            label = "น้ำหนัก",
                            value = weight,
                            unit = "กก.",
                            modifier = Modifier.weight(1f),
                        )
                        Box(Modifier.width(1.dp).height(30.dp).background(t.borderSubtle))
                        TelemetryStat(
                            label = "เอว",
                            value = waist,
                            unit = "ซม.",
                            modifier = Modifier.weight(1f),
                        )
                        Box(Modifier.width(1.dp).height(30.dp).background(t.borderSubtle))
                        TelemetryStat(
                            label = "สะโพก",
                            value = hip,
                            unit = "ซม.",
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Text(
                        "น้ำหนัก $weight กก.  •  สะโพก $hip ซม.",
                        color = t.muted,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}

@Composable
fun Progress(d: Desk, b: Obj, key: String, now: LocalDateTime) {
    val t = telemetry
    val sem = BetaThemeTokens.semantic
    val log =
        b.rows("bodyLogs").find { it.text("date") == key && !it.text("id").startsWith("seed-") }
            ?: empty
    val names =
        listOf(
            "weightKg" to "น้ำหนัก (กก.)",
            "waistMinCm" to "เอวแคบสุด (ซม.)",
            "waistNavelCm" to "เอวระดับสะดือ (ซม.)",
            "hipCm" to "สะโพก (ซม.)",
        )
    val fields =
        names.map { (field, label) ->
            val value = rememberSaveable(key) { mutableStateOf(log.text(field)) }
            Triple(field, label, value)
        }

    // 1. Body Measurements Card
    BetaCard(modifier = Modifier.betaStaggeredItem(0, "progress-metrics-$key")) {
        LiveBadge(
            label = if (log.isNotEmpty()) "BODY METRICS • บันทึกแล้ว" else "BODY METRICS • $key",
            active = log.isNotEmpty(),
            color = if (log.isNotEmpty()) sem.success else t.accent,
        )
        Title("บันทึกสัดส่วน")
        fields.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(BetaSpacing.xs),
            ) {
                pair.forEach { (_, label, state) ->
                    BetaTextField(
                        label = label,
                        value = state.value,
                        onValueChange = { state.value = it },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        keyboardOptions =
                            androidx.compose.foundation.text.KeyboardOptions(
                                keyboardType =
                                    androidx.compose.ui.text.input.KeyboardType.Decimal
                            ),
                    )
                }
            }
        }
        BetaPrimaryButton(
            label = "ตรวจสัดส่วน",
            onClick = {
                d.proposeEdit { book ->
                    val row =
                        Obj(
                                log +
                                    fields.associate { (k, _, v) ->
                                        k to
                                            if (v.value.isBlank()) JsonNull
                                            else JsonPrimitive(v.value.toDouble())
                                    }
                            )
                            .change(
                                "date" to JsonPrimitive(key),
                                "id" to JsonPrimitive(log.text("id").ifEmpty { opId() }),
                            )
                    Proposal("สัดส่วน • $key", book.upsert("bodyLogs", row))
                }
            },
        )
    }

    // 2. Progress Photos Card
    BetaCard(modifier = Modifier.betaStaggeredItem(1, "progress-gallery-$key")) {
        LiveBadge(label = "PROGRESS PHOTOS", active = false)
        Gallery(d, b, "progress", key)
    }

    // 3. Weekly Review & 7-Day Trend Card
    val recent = (0..6).map { b.day(now.toLocalDate().minusDays(it.toLong()).toString()) }
    val prev = (7..13).map { b.day(now.toLocalDate().minusDays(it.toLong()).toString()) }
    val recentCount = recent.count { it.isNotEmpty() }
    val delta = recentCount - prev.count { it.isNotEmpty() }
    val trendTone =
        when {
            delta > 0 -> sem.success
            delta < 0 -> t.amber
            else -> t.muted
        }
    val trendBg =
        when {
            delta > 0 -> sem.successContainer
            delta < 0 -> sem.warningContainer
            else -> t.surfaceRaised
        }
    val report = remember(b, now.toLocalDate()) { weekReport(b, now.toLocalDate()) }
    var notes by rememberSaveable { mutableStateOf(b.text("weeklyNotes")) }

    BetaCard(
        modifier = Modifier.betaStaggeredItem(2, "progress-review-$key").betaSmoothContentSize(),
        accentBorder = if (delta > 0) sem.success.copy(alpha = 0.45f) else null,
    ) {
        LiveBadge(
            label = "WEEKLY REVIEW • $recentCount/7 วัน",
            active = recentCount > 0,
            color = if (recentCount >= 4) sem.success else t.accent,
        )
        Title("ทบทวนสัปดาห์")
        Text(
            text = report,
            color = t.ink,
            style = MaterialTheme.typography.bodyMedium,
        )
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(BetaRadius.md))
                    .background(trendBg)
                    .border(1.dp, trendTone.copy(alpha = 0.35f), RoundedCornerShape(BetaRadius.md))
                    .padding(horizontal = BetaSpacing.sm, vertical = BetaSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text =
                    "บันทึก $recentCount วัน • เทียบ 7 วันก่อน " +
                        if (delta == 0) "เท่าเดิม"
                        else if (delta > 0) "เพิ่ม $delta วัน" else "ลด ${-delta} วัน",
                color = if (delta == 0) t.ink else trendTone,
                style = MaterialTheme.typography.labelMedium,
            )
        }
        ServiceButton(d, Feature.REVIEW, report)
        BetaTextField(
            label = "อยากจำอะไรไว้บ้าง",
            value = notes,
            onValueChange = { notes = it },
            minLines = 2,
            maxLines = 4,
        )
        BetaOutlinedButton(
            label = "บันทึกสัปดาห์",
            onClick = {
                d.edit(b, "บันทึกแล้ว", b.change("weeklyNotes" to JsonPrimitive(notes)))
            },
        )
    }
}

@Composable
private fun Food(d: Desk, b: Obj, key: String, prefs: Prefs, slot: Int, go: Go) {
    val t = telemetry
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val geminiStore = remember(ctx) { GeminiStore(ctx.applicationContext) }
    val deviceStore = remember(ctx) { DeviceStore(ctx.applicationContext) }

    val day = b.day(key)
    val n = day.obj("nutrition")
    var food by draft(d, "food")
    var calories by draft(d, "kcal")
    var protein by draft(d, "protein")
    var sodium by draft(d, "sodium")
    var window by draft(d, "window-" + key, n.text("window"))
    var servings by rememberSaveable { mutableStateOf("1") }

    var scanMode by rememberSaveable { mutableStateOf(ScanMode.FOOD.name) }
    val activeMode = ScanMode.valueOf(scanMode)
    var scanning by remember { mutableStateOf(false) }
    var scanNotice by remember { mutableStateOf("") }
    var scanError by remember { mutableStateOf("") }
    var scannedResult by remember { mutableStateOf<ScannedFood?>(null) }
    var scannedJpeg by remember { mutableStateOf<String?>(null) }
    var needsKeyPrompt by remember { mutableStateOf(false) }
    var pendingPhotoUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var pendingPhotoFile by remember { mutableStateOf<java.io.File?>(null) }

    fun applyScan(result: ScannedFood, jpeg: String) {
        scannedResult = result
        scannedJpeg = jpeg
        food = result.name
        result.kcal?.let { calories = it.toString() }
        result.protein?.let { protein = it.toString() }
        result.sodium?.let { sodium = it.toString() }
        servings =
            if (result.servings == result.servings.toLong().toDouble())
                result.servings.toLong().toString()
            else result.servings.toString()
        scanError = ""
        needsKeyPrompt = false
        scanNotice =
            when (result.source) {
                "gemini" -> "เติมค่าจาก Gemini Vision แล้ว • ตรวจและกดบันทึกมื้อได้เลย"
                "gemini-label" -> "อ่านฉลาก 7-11 ด้วย Gemini Vision แล้ว • ตรวจตัวเลขก่อนบันทึก"
                "label-ocr" -> "อ่านฉลาก 7-11 ออฟไลน์ในเครื่องแล้ว • ตรวจตัวเลขเทียบฉลาก"
                else -> "เติมค่าจาก AI แล้ว • ตรวจและกดบันทึกมื้อได้เลย"
            }
    }

    fun processUri(uri: android.net.Uri) {
        scope.launch {
            scanning = true
            scanError = ""
            scanNotice = ""
            needsKeyPrompt = false
            try {
                val img = withContext(Dispatchers.IO) { decodePicture(ctx, uri) }
                val jpeg = withContext(Dispatchers.Default) { packJpeg(img) }
                scannedJpeg = jpeg

                val apiKey = withContext(Dispatchers.IO) { geminiStore.readKey() }
                val modelName = geminiStore.model()

                if (activeMode == ScanMode.LABEL) {
                    val aiResult =
                        if (!apiKey.isNullOrBlank()) {
                            runCatching {
                                analyzeFoodWithGemini(apiKey, modelName, jpeg, ScanMode.LABEL)
                            }.getOrNull()
                        } else null
                    val finalResult = aiResult ?: readLabelOffline(ctx, img)
                    if (finalResult != null) {
                        applyScan(finalResult, jpeg)
                    } else {
                        scanError =
                            "ยังอ่านตัวเลขจากฉลากไม่ได้ ลองถ่ายใกล้ ๆ ให้ชัดขึ้น หรือใส่ Gemini Key ในโปรไฟล์เพื่ออ่านฉลากที่ยับ/สะท้อนแสง"
                        needsKeyPrompt = apiKey.isNullOrBlank()
                    }
                } else {
                    if (!apiKey.isNullOrBlank()) {
                        val res = analyzeFoodWithGemini(apiKey, modelName, jpeg, ScanMode.FOOD)
                        applyScan(res, jpeg)
                    } else {
                        val paired = deviceStore.current()
                        val hasGatewayFood =
                            paired != null && prefs["consent-" + Feature.FOOD.name] == paired.url
                        if (hasGatewayFood) {
                            val reply =
                                ask(
                                    AssistantAdapter { u, q ->
                                        val payload =
                                            buildJsonObject {
                                                q.forEach { (k, v) -> put(k, v) }
                                                put("external", true)
                                            }
                                        post(u, "ask", deviceStore.token(paired!!), payload)
                                            .text("answer")
                                    },
                                    prefs,
                                    Feature.FOOD,
                                    "",
                                    jpeg,
                                )
                            val parsed = parseFoodJson(reply, source = "gateway")
                            if (parsed != null) applyScan(parsed, jpeg)
                            else scanNotice = reply
                        } else {
                            needsKeyPrompt = true
                            scanError =
                                "ยังไม่ได้ตั้งค่า Gemini API Key สำหรับวิเคราะห์ภาพอาหาร (ยังใช้โหมดฉลาก 7-11 ออฟไลน์ได้ทันที)"
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: GatewayError) {
                scanError =
                    when (e.status) {
                        400, 401, 403 -> "Gemini API Key ไม่ถูกต้องหรือถูกจำกัดสิทธิ์ ลองตรวจในหน้าโปรไฟล์"
                        429 -> "ใช้งานเกินโควตาชั่วคราว รอสักครู่แล้วลองใหม่ หรือสลับเป็นฉลาก 7-11 ออฟไลน์"
                        else -> "เชื่อมต่อ Vision AI ไม่ได้ (HTTP ${e.status})"
                    }
            } catch (_: Exception) {
                scanError = "วิเคราะห์ภาพไม่สำเร็จ ลองถ่ายใหม่ในที่สว่างหรือกรอกตัวเลขเองได้ค่ะ"
            } finally {
                pendingPhotoFile?.delete()
                pendingPhotoFile = null
                scanning = false
            }
        }
    }

    val takePhoto =
        rememberLauncherForActivityResult(TakePicture()) { ok ->
            val uri = pendingPhotoUri
            if (ok && uri != null) processUri(uri)
            else {
                pendingPhotoFile?.delete()
                pendingPhotoFile = null
            }
        }

    val pickPhoto =
        rememberLauncherForActivityResult(OpenDocument()) { uri ->
            if (uri != null) processUri(uri)
        }

    val total = remember(n) { totals(n) }

    // Style B Beta Food Hero Card + Daily Macro Telemetry
    BetaHeroCard(
        page = "food",
        slot = slot,
        badge = "NUTRITION • TELEMETRY",
        title = "บันทึกมื้ออาหารวันนี้",
        subtitle =
            if (total == null) "ถ่ายอาหาร ฉลาก 7-11 หรือเลือกชุดเมนูได้เลย"
            else "ประมาณจากรายการที่บันทึกวันนี้",
        actionLabel = "คุยกับเบต้า",
        onAction = { go("chat") },
        onPortraitClick = { go("chat") },
        accentColor = if ((total?.sodium ?: 0) > 2000) t.amber else t.accent,
        modifier = Modifier.betaStaggeredItem(0, "food-hero-$key"),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TelemetryStat(
                label = "ENERGY",
                value = "${total?.kcal ?: 0}",
                unit = "kcal",
                modifier = Modifier.weight(1f),
            )
            Box(Modifier.width(1.dp).height(34.dp).background(t.border))
            TelemetryStat(
                label = "PROTEIN",
                value = "${total?.protein ?: 0}",
                unit = "ก.",
                valueColor = if ((total?.protein ?: 0) >= 60) t.lime else t.ink,
                modifier = Modifier.weight(1f),
            )
            Box(Modifier.width(1.dp).height(34.dp).background(t.border))
            TelemetryStat(
                label = "SODIUM",
                value = "${total?.sodium ?: 0}",
                unit = "มก.",
                valueColor = if ((total?.sodium ?: 0) > 2000) t.amber else t.ink,
                modifier = Modifier.weight(1f),
            )
        }
    }

    // Live Camera + 7-Eleven Label + Gemini Vision Scanner Card
    FoodScannerCard(
        mode = activeMode,
        hasGeminiKey = geminiStore.hasKey(),
        scanning = scanning,
        scannedResult = scannedResult,
        scannedJpeg = scannedJpeg,
        scanNotice = scanNotice,
        scanError = scanError,
        needsKeyPrompt = needsKeyPrompt,
        onModeChange = { scanMode = it.name },
        onTakePhoto = {
            runCatching {
                val (file, uri) = createCameraUri(ctx)
                pendingPhotoFile = file
                pendingPhotoUri = uri
                takePhoto.launch(uri)
            }.onFailure {
                scanError = "เปิดกล้องไม่สำเร็จ ลองเลือกจากคลังภาพแทนค่ะ"
            }
        },
        onPickPhoto = { pickPhoto.launch(arrayOf("image/*")) },
        onOpenGeminiSettings = { go("profile") },
        onClearScan = {
            scannedResult = null
            scannedJpeg = null
            scanNotice = ""
            scanError = ""
        },
        modifier = Modifier.betaStaggeredItem(1, "food-scanner-$key"),
    )

    // Classic Meal Sets (Noodles + Dinner Sets)
    MealSets(n) { next ->
        d.edit(b, "อัปเดตมื้อแล้ว", b.editDay(key, day.change("nutrition" to next)))
    }

    // Auto-filled Meal Form Card
    TelemetryCard(
        modifier = Modifier.betaStaggeredItem(2, "food-form-$key"),
        accentBorder = if (scannedResult != null) t.lime.copy(alpha = 0.65f) else null,
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SectionHeader(if (scannedResult != null) "ฟอร์มมื้อที่สแกน • ตรวจแก้ก่อนบันทึก" else "เพิ่มมื้ออาหาร")
        }
        Entry("ชื่อมื้อหรือรายการอาหาร", food) { food = it }
        if (food.isNotBlank()) ServiceButton(d, Feature.FOOD, food)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) { Entry("พลังงาน (kcal)", calories) { calories = it } }
            Box(Modifier.weight(1f)) { Entry("โปรตีน (กรัม)", protein) { protein = it } }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) { Entry("โซเดียม (มก.)", sodium) { sodium = it } }
            Box(Modifier.weight(1f)) { Entry("จำนวนหน่วย", servings) { servings = it } }
        }
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(Modifier.weight(1f)) { Entry("ช่วงเวลากิน", window) { window = it } }
            Link("เก็บช่วงเวลา") {
                d.edit(
                    b,
                    "บันทึกช่วงเวลาแล้ว",
                    b.editDay(key, day.change("nutrition" to n.change("window" to JsonPrimitive(window)))),
                )
            }
        }
        val isFromScan = scannedResult != null
        Action(if (isFromScan) "บันทึกมื้อที่สแกน" else "บันทึกมื้อ") {
            val jpegToAttach = scannedJpeg
            d.proposeEdit("food") { book ->
                require(food.isNotBlank())
                fun nutrient(s: String) =
                    if (s.isBlank()) JsonNull
                    else JsonPrimitive(s.toDouble().also { require(it in 0.0..100000.0) })
                val qtyVal = servings.toDouble().also { require(it in 0.01..100.0) }
                val item = buildJsonObject {
                    put("id", opId())
                    put("name", food)
                    put("qty", qtyVal)
                    put("kcal", nutrient(calories))
                    put("protein", nutrient(protein))
                    put("sodium", nutrient(sodium))
                    put("time", LocalTime.now().withNano(0).toString())
                    if (isFromScan) put("source", scannedResult?.source ?: "scan")
                }
                val targetGroup = if (isFromScan) "scannedMeals" else "extraItems"
                val nextNutrition =
                    n.change("window" to JsonPrimitive(window)).upsert(targetGroup, item)
                var nextBook = book.editDay(key, day.change("nutrition" to nextNutrition))
                if (isFromScan && jpegToAttach != null) {
                    val photoRow = buildJsonObject {
                        put("id", opId())
                        put("role", "food")
                        put("date", key)
                        put("jpeg", jpegToAttach)
                    }
                    nextBook = nextBook.upsert("betaPhotos", photoRow)
                }
                Proposal(
                    food + " × " + servings + " • " + calories.ifBlank { "—" } + " kcal ต่อหน่วย",
                    nextBook,
                )
            }
            scannedResult = null
            scannedJpeg = null
            scanNotice = ""
        }
    }

    // Recorded meals list (extraItems + scannedMeals)
    val allMeals =
        listOf("scannedMeals", "extraItems").flatMap { group ->
            n.rows(group).mapIndexed { index, meal -> Triple(group, index, meal) }
        }
    if (allMeals.isNotEmpty()) {
        SectionHeader("รายการมื้อวันนี้ • ${allMeals.size} รายการ")
        allMeals.forEachIndexed { mealIdx, (group, index, meal) ->
            val label =
                meal
                    .text("name")
                    .ifEmpty { meal.text("label").ifEmpty { meal.text("title") } }
                    .ifBlank { "มื้ออาหาร" }
            val qtyStr = meal.text("qty").ifBlank { "1" }
            val kcalStr = meal.text("kcal").ifBlank { "—" }
            val proteinStr = meal.text("protein").ifBlank { "—" }
            val sodiumStr = meal.text("sodium").ifBlank { "—" }
            TelemetryCard(
                modifier = Modifier.betaStaggeredItem(3 + mealIdx, "food-meal-$group-$index"),
                padding = PaddingValues(14.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                label,
                                color = t.ink,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 2,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (group == "scannedMeals") {
                                Text(
                                    "SCAN",
                                    color = t.onLime,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier =
                                        Modifier.clip(RoundedCornerShape(5.dp))
                                            .background(t.lime)
                                            .padding(horizontal = 5.dp, vertical = 1.dp),
                                )
                            }
                        }
                        Text(
                            "× $qtyStr • $kcalStr kcal • โปรตีน $proteinStr ก. • โซเดียม $sodiumStr มก.",
                            color = t.muted,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Link("ลบ $label") {
                        d.proposeEdit { book ->
                            val remaining = n.rows(group).toMutableList().apply { removeAt(index) }
                            Proposal(
                                "ลบ $label",
                                book.editDay(key, day.change("nutrition" to n.withRows(group, remaining))),
                            )
                        }
                    }
                }
            }
        }
    }

    // Saved meal photo gallery
    TelemetryCard(
        modifier = Modifier.betaStaggeredItem(4, "food-gallery-$key"),
        padding = PaddingValues(14.dp),
    ) {
        Gallery(d, b, "food", key)
    }
}

@Composable
internal fun FoodScannerCard(
    mode: ScanMode,
    hasGeminiKey: Boolean,
    scanning: Boolean,
    scannedResult: ScannedFood?,
    scannedJpeg: String?,
    scanNotice: String,
    scanError: String,
    needsKeyPrompt: Boolean,
    onModeChange: (ScanMode) -> Unit,
    onTakePhoto: () -> Unit,
    onPickPhoto: () -> Unit,
    onOpenGeminiSettings: () -> Unit,
    onClearScan: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val t = telemetry
    val sem = BetaThemeTokens.semantic
    val reduceMotion = BetaThemeTokens.reduceMotion

    TelemetryCard(
        modifier = modifier.betaSmoothContentSize(),
        accentBorder =
            when {
                scannedResult != null -> t.lime.copy(alpha = 0.7f)
                scanning -> t.accent
                scanError.isNotBlank() -> sem.error.copy(alpha = 0.6f)
                else -> null
            },
        padding = PaddingValues(14.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LiveBadge(
                label =
                    when {
                        mode == ScanMode.LABEL && !hasGeminiKey -> "7-11 OCR • ออฟไลน์"
                        hasGeminiKey -> "GEMINI VISION • READY"
                        else -> "AI FOOD SCANNER"
                    },
                active = hasGeminiKey || mode == ScanMode.LABEL,
                color = if (hasGeminiKey || mode == ScanMode.LABEL) t.lime else t.accent,
            )
            if (!hasGeminiKey) {
                Link("ตั้งค่า Key", onOpenGeminiSettings)
            }
        }

        TelemetrySegmented(
            labels = ScanMode.entries.map { it.label },
            selected = mode.label,
        ) { chosen ->
            onModeChange(ScanMode.entries.first { it.label == chosen })
        }

        Text(
            when (mode) {
                ScanMode.FOOD ->
                    "ถ่ายภาพจานอาหารให้ Gemini Vision คำนวณแคลอรี โปรตีน และโซเดียม เติมลงฟอร์มอัตโนมัติ"
                ScanMode.LABEL ->
                    if (hasGeminiKey)
                        "ถ่ายตารางข้อมูลโภชนาการหรือฉลาก 7-11 (ใช้ Gemini Vision และสำรองด้วย OCR ออฟไลน์ในเครื่อง)"
                    else
                        "ถ่ายตารางข้อมูลโภชนาการหลังซอง 7-11 อ่านพลังงาน โปรตีน โซเดียม ออฟไลน์ในเครื่องทันที"
            },
            color = t.muted,
            style = MaterialTheme.typography.bodySmall,
        )

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(BetaSpacing.sm)) {
            Box(Modifier.weight(1f)) {
                BetaPrimaryButton(
                    label = "เปิดกล้องถ่ายสด",
                    onClick = onTakePhoto,
                    enabled = !scanning,
                )
            }
            Box(Modifier.weight(1f)) {
                BetaOutlinedButton(
                    label = "เลือกรูป",
                    onClick = onPickPhoto,
                    enabled = !scanning,
                )
            }
        }

        AnimatedVisibility(
            visible = scanning,
            enter = BetaTransitions.panelEnter(reduceMotion),
            exit = BetaTransitions.panelExit(reduceMotion),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(BetaSpacing.xs)) {
                BetaSkeletonBox(modifier = Modifier.fillMaxWidth(), height = 84.dp, radius = BetaRadius.sm)
                BetaSkeletonBox(modifier = Modifier.fillMaxWidth(0.65f), height = 16.dp)
                Text(
                    if (mode == ScanMode.LABEL && !hasGeminiKey) "กำลังอ่านฉลาก 7-11 ในเครื่อง..."
                    else "กำลังวิเคราะห์ภาพด้วย Gemini Vision...",
                    color = t.muted,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        AnimatedVisibility(
            visible = scannedResult != null,
            enter = BetaTransitions.panelEnter(reduceMotion),
            exit = BetaTransitions.panelExit(reduceMotion),
        ) {
            scannedResult?.let { res ->
                Column(
                    modifier =
                        Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(BetaRadius.sm))
                            .background(t.limeSoft)
                            .border(1.dp, t.lime.copy(alpha = 0.5f), RoundedCornerShape(BetaRadius.sm))
                            .padding(BetaSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(BetaSpacing.xs),
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "✓ เติมค่าอัตโนมัติแล้ว • ${res.name}",
                            color = t.ink,
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f),
                        )
                        Link("ล้าง", onClearScan)
                    }
                    if (scannedJpeg != null) Photo(scannedJpeg, res.name)
                    if (scanNotice.isNotBlank()) {
                        Text(scanNotice, color = t.lime, style = MaterialTheme.typography.bodySmall)
                    }
                    if (res.note.isNotBlank()) {
                        Text(res.note, color = t.muted, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = scannedResult == null && scanError.isNotBlank(),
            enter = BetaTransitions.panelEnter(reduceMotion),
            exit = BetaTransitions.panelExit(reduceMotion),
        ) {
            Column(
                modifier =
                    Modifier.fillMaxWidth()
                        .betaErrorShake(scanError)
                        .clip(RoundedCornerShape(BetaRadius.sm))
                        .background(sem.errorContainer)
                        .border(1.dp, sem.error.copy(alpha = 0.55f), RoundedCornerShape(BetaRadius.sm))
                        .padding(BetaSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(BetaSpacing.xs),
            ) {
                Text(scanError, color = t.ink, style = MaterialTheme.typography.bodyMedium)
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(BetaSpacing.xs),
                ) {
                    if (needsKeyPrompt) {
                        Box(Modifier.weight(1f)) {
                            Action("ตั้งค่า Gemini API Key ในโปรไฟล์", onOpenGeminiSettings)
                        }
                    } else {
                        Box(Modifier.weight(1f)) {
                            BetaOutlinedButton("ลองถ่ายใหม่", onClick = onTakePhoto)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Workout(d: Desk, b: Obj, key: String, prefs: Prefs, slot: Int, go: Go) {
    val t = telemetry
    val day = b.day(key)
    val w = day.obj("workout")
    val checks = w.obj("checks")
    val mode = prefs["coach"] ?: "ทั่วไป"
    val level = prefs["level"] ?: if (mode == "Femboy") "ปานกลาง" else "เบา"
    val context = LocalContext.current
    var speaker by remember { mutableStateOf<TextToSpeech?>(null) }
    var ready by remember { mutableStateOf(false) }
    DisposableEffect(context) { onDispose { speaker?.shutdown() } }

    fun toggleVoice() {
        if (speaker != null) {
            speaker?.shutdown()
            speaker = null
            ready = false
        } else
            speaker =
                TextToSpeech(context) { code ->
                    ready =
                        code == TextToSpeech.SUCCESS &&
                            (speaker?.setLanguage(Locale("th", "TH")) ?: -1) >= 0
                    if (ready) {
                        val offline =
                            speaker?.voices?.firstOrNull {
                                it.locale.language == "th" && !it.isNetworkConnectionRequired
                            }
                        ready =
                            offline != null && speaker?.setVoice(offline) == TextToSpeech.SUCCESS
                    }
                    if (!ready) d.status.value = "เครื่องยังไม่มีเสียงไทย"
                }
    }

    val rest = w.number("restUntil")
    val started = remember { rest }
    LaunchedEffect(rest) {
        if (ready && rest > started && rest > System.currentTimeMillis())
            speaker?.speak("พักสักครู่นะคะ", TextToSpeech.QUEUE_FLUSH, null, "rest")
    }

    if (mode == "พัก") {
        BetaHeroCard(
            page = "workout",
            slot = slot,
            badge = "REST MODE",
            title = "วันนี้พักได้เต็มที่ค่ะ",
            subtitle = "กลับมาฝึกเมื่อร่างกายพร้อมนะคะ",
            actionLabel = "คุยกับเบต้า",
            onAction = { go("chat") },
            onPortraitClick = { go("chat") },
            accentColor = t.lime,
            modifier = Modifier.betaStaggeredItem(0, "workout-rest-hero-$key"),
        )
        TelemetryCard(
            modifier = Modifier.betaStaggeredItem(1, "workout-rest-mode-$key"),
            padding = PaddingValues(14.dp),
        ) {
            Text(
                "โหมดโค้ช",
                color = t.muted,
                style = MaterialTheme.typography.labelMedium,
            )
            TelemetrySegmented(listOf("ทั่วไป", "Femboy", "พัก"), mode) { d.setting("coach", it) }
        }
        return
    }

    // Active rest countdown card (pinned near top when resting)
    Countdown(
        end = rest,
        onAdd = {
            val base = maxOf(System.currentTimeMillis(), rest)
            d.edit(
                b,
                "เพิ่มพัก 15 วินาที",
                b.editDay(key, day.change("workout" to w.change("restUntil" to JsonPrimitive(base + 15000L)))),
            )
        },
        onSkip = {
            d.edit(
                b,
                "พร้อมเริ่มเซตถัดไป",
                b.editDay(key, day.change("workout" to w.change("restUntil" to JsonPrimitive(0L)))),
            )
        },
    )

    val symptoms = day.obj("symptoms")
    val hasSymptom = listOf("migraine", "rib").any { symptoms.text(it) !in listOf("none", "") }
    val beforeWater = day.text("preWorkoutWater") == "true"
    var readinessOpen by rememberSaveable { mutableStateOf(hasSymptom) }
    val reduceMotion = BetaThemeTokens.reduceMotion
    val haptic = LocalHapticFeedback.current
    val readinessArrowRotState =
        animateFloatAsState(
            targetValue = if (readinessOpen) 180f else 0f,
            animationSpec = BetaMotionSpec.enterTween(reduceMotion, BetaMotionDuration.short),
            label = "readinessArrow",
        )

    TelemetryCard(
        modifier = Modifier.betaStaggeredItem(0, "workout-settings-$key").betaSmoothContentSize(),
        accentBorder = if (hasSymptom) t.amber.copy(alpha = 0.6f) else null,
        padding = PaddingValues(14.dp),
    ) {
        TelemetrySegmented(listOf("ทั่วไป", "Femboy", "พัก"), mode) { d.setting("coach", it) }
        TelemetrySegmented(listOf("เบา", "ปานกลาง", "หนัก"), level) { d.setting("level", it) }
        if (mode == "Femboy") {
            val noEq = prefs["noEquipment"] == "true"
            Row(
                modifier =
                    Modifier.fillMaxWidth()
                        .heightIn(min = BetaTouchTarget.min)
                        .clip(RoundedCornerShape(BetaRadius.sm))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            d.setting("noEquipment", (!noEq).toString())
                        }
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        "ฝึกแบบไม่มีอุปกรณ์",
                        color = t.ink,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        "สลับท่าที่ต้องใช้ยางยืดหรือวงกบประตูเป็นแบบไม่มีอุปกรณ์อัตโนมัติ",
                        color = t.muted,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Switch(
                    checked = noEq,
                    onCheckedChange = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        d.setting("noEquipment", it.toString())
                    },
                    modifier = Modifier.semantics { contentDescription = "ฝึกแบบไม่มีอุปกรณ์" },
                    colors =
                        SwitchDefaults.colors(
                            checkedThumbColor = t.onLime,
                            checkedTrackColor = t.lime,
                        ),
                )
            }
            val vibrateOn = prefs["workoutVibrate"] != "false"
            Row(
                modifier =
                    Modifier.fillMaxWidth()
                        .heightIn(min = BetaTouchTarget.min)
                        .clip(RoundedCornerShape(BetaRadius.sm))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            d.setting("workoutVibrate", (!vibrateOn).toString())
                        }
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    "สั่นบอกจังหวะและหมดเวลาพัก",
                    color = t.ink,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                Switch(
                    checked = vibrateOn,
                    onCheckedChange = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        d.setting("workoutVibrate", it.toString())
                    },
                    modifier = Modifier.semantics { contentDescription = "สั่นบอกจังหวะ" },
                    colors =
                        SwitchDefaults.colors(
                            checkedThumbColor = t.onLime,
                            checkedTrackColor = t.lime,
                        ),
                )
            }
            val tickOn = prefs["workoutTickSound"] == "true"
            Row(
                modifier =
                    Modifier.fillMaxWidth()
                        .heightIn(min = BetaTouchTarget.min)
                        .clip(RoundedCornerShape(BetaRadius.sm))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            d.setting("workoutTickSound", (!tickOn).toString())
                        }
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        "เสียงติ๊กเบาๆ บอกจังหวะ",
                        color = t.ink,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        "ปิดเป็นค่าเริ่มต้นเพื่อไม่รบกวนในหอพัก",
                        color = t.muted,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Switch(
                    checked = tickOn,
                    onCheckedChange = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        d.setting("workoutTickSound", it.toString())
                    },
                    modifier = Modifier.semantics { contentDescription = "เสียงติ๊กเบาๆ" },
                    colors =
                        SwitchDefaults.colors(
                            checkedThumbColor = t.onAccent,
                            checkedTrackColor = t.accent,
                        ),
                )
            }
        }

        // Collapsible readiness summary bar (>=48dp touch target + rotating chevron)
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .heightIn(min = BetaTouchTarget.min)
                    .clip(RoundedCornerShape(BetaRadius.sm))
                    .background(t.surfaceRaised)
                    .border(1.dp, t.borderSubtle, RoundedCornerShape(BetaRadius.sm))
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        readinessOpen = !readinessOpen
                    }
                    .padding(horizontal = BetaSpacing.sm, vertical = BetaSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    "เช็กก่อนฝึก • น้ำ • เสียงนำ",
                    color = t.ink,
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    buildString {
                        append(if (hasSymptom) "มีอาการควรระวัง" else "อาการปกติ")
                        append(" • ")
                        append(if (beforeWater) "ดื่มน้ำแล้ว" else "ยังไม่เช็กน้ำ")
                        append(" • ")
                        append(if (ready) "เสียงนำเปิด" else "เสียงนำปิด")
                    },
                    color = if (hasSymptom) t.amber else t.muted,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowDown,
                contentDescription = if (readinessOpen) "ย่อเช็กก่อนฝึก" else "ขยายเช็กก่อนฝึก",
                tint = t.muted,
                modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = readinessArrowRotState.value },
            )
        }

        AnimatedVisibility(
            visible = readinessOpen,
            enter = BetaTransitions.panelEnter(reduceMotion),
            exit = BetaTransitions.panelExit(reduceMotion),
        ) {
            Column(
                modifier = Modifier.padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(BetaSpacing.sm),
            ) {
                val note = day.obj("healthNotes").text("general")
                if (note.isNotBlank()) {
                    Text(note, color = t.muted, style = MaterialTheme.typography.bodySmall)
                }
                PreCheck(d, b, key)
                HorizontalDivider(color = t.borderSubtle)
                Row(
                    modifier =
                        Modifier.fillMaxWidth()
                            .heightIn(min = BetaTouchTarget.min)
                            .clip(RoundedCornerShape(BetaRadius.sm))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                d.edit(
                                    b,
                                    "อัปเดตแล้ว",
                                    b.editDay(
                                        key,
                                        day.change("preWorkoutWater" to JsonPrimitive(!beforeWater)),
                                    ),
                                )
                            }
                            .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        if (beforeWater) "✓ ดื่มน้ำก่อนฝึกแล้ว" else "เช็กน้ำก่อนฝึก",
                        color = t.ink,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Switch(
                        checked = beforeWater,
                        onCheckedChange = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            d.edit(
                                b,
                                "อัปเดตแล้ว",
                                b.editDay(key, day.change("preWorkoutWater" to JsonPrimitive(it))),
                            )
                        },
                        modifier = Modifier.semantics { contentDescription = "เช็กน้ำก่อนฝึก" },
                        colors =
                            SwitchDefaults.colors(
                                checkedThumbColor = t.onLime,
                                checkedTrackColor = t.lime,
                            ),
                    )
                }
                Row(
                    modifier =
                        Modifier.fillMaxWidth()
                            .heightIn(min = BetaTouchTarget.min)
                            .clip(RoundedCornerShape(BetaRadius.sm))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                toggleVoice()
                            }
                            .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        if (ready) "ปิดเสียงนำ" else "เปิดเสียงนำภาษาไทยจากเครื่อง",
                        color = t.ink,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                    )
                    Switch(
                        checked = ready,
                        onCheckedChange = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            toggleVoice()
                        },
                        modifier = Modifier.semantics { contentDescription = "เสียงนำภาษาไทย" },
                        colors =
                            SwitchDefaults.colors(
                                checkedThumbColor = t.onAccent,
                                checkedTrackColor = t.accent,
                            ),
                    )
                }
            }
        }
    }

    if (mode == "Femboy") {
        val startDate = prefs["programStartDate"].orEmpty()
        LaunchedEffect(startDate, key) {
            if (startDate.isBlank()) d.setting("programStartDate", key)
        }
        Program(
            d = d,
            b = b,
            key = key,
            level = level,
            noEquipment = prefs["noEquipment"] == "true",
            vibrateEnabled = prefs["workoutVibrate"] != "false",
            tickSoundEnabled = prefs["workoutTickSound"] == "true",
            programStartDate = startDate.ifBlank { key },
            lastDeloadStartDate = prefs["lastDeloadStartDate"].orEmpty(),
            slot = slot,
            onOpenChat = { go("chat") },
        ) { phrase ->
            if (ready) speaker?.speak(phrase, TextToSpeech.QUEUE_FLUSH, null, "interval")
        }
        return
    }

    // General Coach mode in matching Telemetry style
    val generalMoves =
        listOf(
            Move("beta-$mode-0", "ลุกนั่ง", "ใช้เก้าอี้มั่นคง วางเท้าราบแล้วค่อย ๆ ลุก", 60),
            Move("beta-$mode-1", "ดันกำแพง", "วางมือระดับอก ค่อย ๆ งอและเหยียดศอก", 60),
            Move("beta-$mode-2", "ยืดไหล่", "คลายไหล่ ยืดแขนข้ามลำตัวเบา ๆ", 60),
        )
    val setCount = listOf("เบา", "ปานกลาง", "หนัก").indexOf(level) + 1
    BetaHeroCard(
        page = "workout",
        slot = slot,
        badge = "โหมดทั่วไป • $level",
        title = "ฝึกพื้นฐาน $setCount เซตต่อท่า",
        subtitle = "ทำเท่าที่ไหว • หยุดเมื่อรู้สึกเจ็บ",
        actionLabel = "คุยกับเบต้า",
        onAction = { go("chat") },
        onPortraitClick = { go("chat") },
        modifier = Modifier.betaStaggeredItem(1, "workout-gen-hero-$key"),
    )
    SectionHeader("ท่าฝึกพื้นฐาน • $setCount เซตต่อท่า")
    generalMoves.forEachIndexed { i, move ->
        val ids = (0 until setCount).map { j -> "beta-$mode-$i-$j" }
        MoveCard(
            sectorCode = "0${i + 1}",
            move = move,
            setIds = ids,
            checks = checks,
            onToggle = { id ->
                val done = checks.text(id) == "true"
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                val next =
                    w.change(
                        "checks" to checks.change(id to JsonPrimitive(!done)),
                        "restUntil" to
                            JsonPrimitive(if (done) 0L else System.currentTimeMillis() + 60000),
                    )
                d.edit(
                    b,
                    if (done) "แก้เซตแล้ว" else "✓ พักหนึ่งนาที",
                    b.editDay(key, day.change("workout" to next)),
                )
            },
        )
    }
    Action("คาร์ดิโอ • ${w.number("cardioRounds")} รอบ  ＋") {
        d.edit(
            b,
            "จบรอบแล้ว",
            b.editDay(
                key,
                day.change(
                    "workout" to
                        w.change("cardioRounds" to JsonPrimitive(w.number("cardioRounds") + 1))
                ),
            ),
        )
    }
}

@Composable
private fun Countdown(end: Long, onAdd: () -> Unit, onSkip: () -> Unit) {
    val t = telemetry
    val reduceMotion = BetaThemeTokens.reduceMotion
    val haptic = LocalHapticFeedback.current
    var seconds by remember(end) { mutableLongStateOf(0L) }
    LaunchedEffect(end) {
        do {
            seconds = (end - System.currentTimeMillis() + 999) / 1000
            delay(250)
        } while (seconds > 0)
    }
    AnimatedVisibility(
        visible = seconds > 0,
        enter = BetaTransitions.panelEnter(reduceMotion),
        exit = BetaTransitions.panelExit(reduceMotion),
    ) {
        TelemetryCard(accentBorder = t.accent, padding = PaddingValues(14.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                val clamped = seconds.coerceAtLeast(0L)
                TelemetryStat(
                    label = "REST TIMER",
                    value = "${(clamped / 60).toString().padStart(2, '0')}:${(clamped % 60).toString().padStart(2, '0')}",
                    unit = "วินาที",
                    valueColor = t.accent,
                    large = true,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(BetaSpacing.xs)) {
                    val addSrc = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                    val skipSrc = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                    Box(
                        modifier =
                            Modifier.heightIn(min = BetaTouchTarget.min)
                                .pressScale(addSrc, 0.96f)
                                .clip(app.beta.ui.theme.BetaShapeTokens.button)
                                .background(t.surfaceRaised)
                                .border(0.75.dp, t.border, app.beta.ui.theme.BetaShapeTokens.button)
                                .clickable(interactionSource = addSrc, indication = null) {
                                    onAdd()
                                }
                                .padding(horizontal = BetaSpacing.sm, vertical = BetaSpacing.xs),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("+15 วิ", color = t.ink, style = MaterialTheme.typography.labelMedium)
                    }
                    Box(
                        modifier =
                            Modifier.heightIn(min = BetaTouchTarget.min)
                                .pressScale(skipSrc, 0.96f)
                                .clip(app.beta.ui.theme.BetaShapeTokens.button)
                                .background(t.accent)
                                .clickable(interactionSource = skipSrc, indication = null) {
                                    onSkip()
                                }
                                .padding(horizontal = BetaSpacing.md, vertical = BetaSpacing.xs),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("ข้าม", color = t.onAccent, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}
