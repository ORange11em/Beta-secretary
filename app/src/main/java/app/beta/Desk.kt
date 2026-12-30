package app.beta

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.*
import androidx.room.Room
import java.time.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.serialization.json.*

val Context.options by preferencesDataStore("options")

class BetaApp : Application() {
    val repo by lazy {
        Repository(
            Room.databaseBuilder(this, Journal::class.java, "journal.db")
                .addMigrations(Journal.upgrade)
                .build()
        )
    }
}

data class Pending(val proposal: Proposal, val at: Long, val draft: String?)

data class ImportPlan(
    val incoming: Obj,
    val preview: Preview,
    val at: Long,
    val id: String = opId(),
)

class Desk(val app: Application) : AndroidViewModel(app) {
    private val repo = (app as BetaApp).repo
    val state = repo.state.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val options =
        app.options.data
            .map { it.asMap().entries.associate { e -> e.key.name to e.value.toString() } }
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val display =
        state
            .filterNotNull()
            .map { ReadModel(it) }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)
    private val uiKeys =
        setOf(
            "theme",
            "started",
            "name",
            "goal",
            "pins",
            "coach",
            "level",
            "noEquipment",
            "workoutVibrate",
            "workoutTickSound",
            "programStartDate",
            "lastDeloadStartDate",
            "order",
            "hidden",
            "latest",
            "history",
            "quick",
            "reply",
            "server",
        )
    val screenOptions =
        options
            .map { all -> all?.filterKeys { it in uiKeys || it.startsWith("consent-") } }
            .distinctUntilChanged()
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val planDate =
        options
            .map { it?.get("viewDate") }
            .distinctUntilChanged()
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val moneyOptions =
        options
            .map { all ->
                all?.filterKeys {
                        it in setOf("filter", "from", "until", "search", "period", "financeForm")
                    }
                    .orEmpty()
            }
            .distinctUntilChanged()
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())
    var exportRequest: Triple<String, Boolean, Boolean>? = null
    val openInbox = MutableStateFlow(false)
    val addMeeting = MutableStateFlow(false)
    val status = MutableStateFlow("")
    val busy = MutableStateFlow(false)
    val pending = MutableStateFlow<Pending?>(null)
    val plan = MutableStateFlow<ImportPlan?>(null)
    val undo = MutableStateFlow<Long?>(null)
    val alarms = MutableStateFlow("ยังไม่ได้ตรวจการเตือน")
    val book
        get() = state.value?.book ?: blankBook

    // Keep in-flight typing across recreation even before DataStore finishes its disk write.
    private val fields =
        java.util.concurrent.ConcurrentHashMap<
            String,
            androidx.compose.runtime.MutableState<String>,
        >()

    fun field(key: String, initial: String) =
        fields.computeIfAbsent(key) {
            androidx.compose.runtime.mutableStateOf(options.value?.get(it) ?: initial)
        }

    fun setting(key: String, s: String) {
        fields[key]?.value = s
        viewModelScope.launch {
            try {
                app.options.edit { it[stringPreferencesKey(key)] = s }
            } catch (_: java.io.IOException) {
                status.value = "ยังเก็บร่างลงเครื่องไม่ได้ ตรวจพื้นที่ว่าง"
            }
        }
    }

    private fun task(
        failure: String = "ทำรายการไม่ได้ ตรวจข้อมูลและพื้นที่ว่างอีกครั้ง",
        work: suspend () -> Unit,
    ) {
        if (!busy.compareAndSet(false, true)) return
        status.value = ""
        viewModelScope.launch {
            try {
                work()
            } catch (e: CancellationException) {
                throw e
            } catch (e: ImportFailure) {
                status.value = e.message.orEmpty() + " • ยังไม่ได้เปลี่ยนข้อมูล"
            } catch (_: Exception) {
                status.value = failure
            } finally {
                busy.value = false
            }
        }
    }

    private suspend fun saved(after: Snapshot?, draft: String?, message: String) {
        after ?: return
        undo.value = after.revision
        status.value = message
        if (draft != null) {
            setting(draft, "")
            if (draft == "chat") setting("reply", message)
            if (draft == "amount") {
                setting("note", "")
                setting("financeForm", opId())
            }
            if (draft == "food") {
                setting("protein", "")
                setting("kcal", "")
                setting("sodium", "")
            }
        }
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            alarms.value =
                withContext(Dispatchers.IO) {
                    runCatching { Reminders.sync(app) }.getOrDefault("ตั้งเตือนไม่สำเร็จ")
                }
        }
    }

    fun proposeEdit(draft: String? = null, make: (Obj) -> Proposal) {
        val snapshot = state.value ?: return
        task("กรอกข้อมูลให้ครบ ตรวจวันที่ เวลา และจำนวนอีกครั้ง") {
            pending.value =
                Pending(
                    withContext(Dispatchers.Default) { make(snapshot.book) },
                    snapshot.revision,
                    draft,
                )
        }
    }

    fun confirm(p: Pending) {
        task("ยังไม่ได้บันทึก ตรวจข้อมูลอีกครั้งหรือเช็กพื้นที่ว่าง") {
            val after = repo.apply(p.proposal.id, p.at) { p.proposal.next }
            pending.value = null
            val reply = "บันทึกแล้ว • " + p.proposal.summary
            saved(
                after,
                p.draft,
                if (p.draft == "amount" || "บาท" in reply) "บันทึกรายการแล้ว" else reply,
            )
        }
    }

    fun send(
        text: String,
        date: LocalDateTime,
        fromChat: Boolean = true,
        operation: String = opId(),
    ) {
        val snap = state.value ?: return
        task("ตรวจข้อความอีกครั้งนะคะ ยังไม่ได้บันทึก") {
            when (val cmd = withContext(Dispatchers.Default) { parseThai(text, snap.book, date) }) {
                is IntentItem.Reply -> {
                    setting("reply", cmd.message)
                    status.value = cmd.message
                }
                else -> {
                    val initial = withContext(Dispatchers.Default) { propose(cmd, snap.book, date) }
                    val row = buildJsonObject {
                        put("id", operation)
                        put("date", date.toLocalDate().toString())
                        put("message", text)
                        put("reply", initial.summary)
                    }
                    val p =
                        initial.copy(
                            id = operation,
                            next =
                                if (fromChat && options.value?.get("history") == "1")
                                    initial.next.upsert("betaMessages", row)
                                else initial.next,
                        )
                    val target = if (fromChat) "chat" else "drink"
                    if (
                        cmd is IntentItem.Drink &&
                            !cmd.correct &&
                            cmd.count * cmd.ml <= 2000 &&
                            options.value?.get("quick") == "1"
                    ) {
                        val after = repo.apply(p.id, snap.revision) { p.next }
                        saved(
                            after,
                            target,
                            "บันทึกน้ำแล้ว วันนี้รวม " +
                                after?.book?.day(date.toLocalDate().toString())?.text("waterMl") +
                                " มล.",
                        )
                    } else pending.value = Pending(p, snap.revision, target)
                }
            }
        }
    }

    fun edit(current: Obj, summary: String, next: Obj) {
        val snap = state.value ?: return
        if (snap.book !== current) return
        task { saved(repo.apply(opId(), snap.revision) { next }, null, summary) }
    }

    fun revert(rev: Long, restore: Boolean = false) {
        task("ไม่มีจุดกู้คืนหรือมีการแก้ไขใหม่แล้ว") {
            repo.revert(rev, restore)
            undo.value = null
            setting("reply", "ย้อนกลับแล้ว • ตรวจยอดล่าสุดในสมุด")
            status.value = "ย้อนกลับแล้ว"
            refresh()
        }
    }

    private fun read(uri: Uri) =
        checkNotNull(app.contentResolver.openInputStream(uri)).use { it.bounded() }

    fun preview(uri: Uri, pass: String, photos: Boolean, chat: Boolean) {
        plan.value = null
        task(
            "อ่านไม่ได้ ตรวจรหัสผ่าน รุ่นไฟล์ ชนิดข้อมูล วันที่ หรือขนาด 4 MB • ยังไม่เปลี่ยนข้อมูล"
        ) {
            val snap = repo.current()
            val (preview, skipped) =
                withContext(Dispatchers.IO) {
                    val original =
                        try {
                            decodeBook(read(uri), pass)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            throw ImportFailure(importReason(e))
                        }
                    val incoming = portable(original, photos, chat)
                    ImportPlan(incoming, merge(snap.book, incoming), snap.revision) to
                        (incoming != original)
                }
            if (skipped) status.value = "ข้ามหมวดส่วนตัวที่ไม่ได้เลือก"
            plan.value = preview
        }
    }

    fun import(p: ImportPlan, prefer: Boolean, replace: Boolean, choices: Map<String, Boolean>) {
        task("นำเข้าไม่ได้ ตรวจข้อมูลใหม่และพื้นที่ว่าง • ข้อมูลเดิมยังอยู่") {
            val result =
                repo.apply(p.id, p.at, backup = true) {
                    merge(it, p.incoming, prefer, replace, choices).data
                }
            plan.value = null
            saved(result, null, "นำเข้าแล้ว • ตรวจยอดก่อนลบต้นฉบับ")
            setting("started", "1")
        }
    }

    fun export(
        uri: Uri,
        pass: String,
        calendar: Boolean = false,
        photos: Boolean = false,
        chat: Boolean = false,
    ) {
        task("เขียนหรือตรวจไฟล์ไม่ได้ กรุณาเลือกไฟล์ใหม่") {
            withContext(Dispatchers.IO) {
                val data = portable(repo.current().book, photos, chat)
                val bytes =
                    if (calendar) data.ical(ZoneId.systemDefault()).encodeToByteArray()
                    else exportBook(data, pass)
                checkNotNull(app.contentResolver.openOutputStream(uri, "wt")).use {
                    it.write(bytes)
                }
                val disk = read(uri)
                if (calendar) check(bytes.contentEquals(disk))
                else check(decodeBook(disk, pass) == data)
            }
            status.value = "ส่งออกและอ่านกลับสำเร็จ"
        }
    }
}
