package app.beta

import android.app.*
import android.content.*
import android.os.IBinder
import java.io.ByteArrayOutputStream
import java.io.InputStream
import javax.net.ssl.HttpsURLConnection
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.serialization.json.*

data class PushEvent(val id: Long, val kind: String) {
    val label
        get() =
            when (kind) {
                "test" -> "ได้รับข้อความทดสอบแล้ว"
                "reminder" -> "ถึงเวลาตรวจสมุดแล้วค่ะ"
                else -> "มีข้อความใหม่ค่ะ"
            }
}

fun parseEvent(line: String, cursor: Long): PushEvent? {
    if (!line.startsWith("data: ")) return null
    val data = Json.parseToJsonElement(line.substring(6)).jsonObject
    val id = data.number("id")
    if (id <= cursor || data.text("kind") !in setOf("test", "reminder", "message")) return null
    return PushEvent(id, data.text("kind"))
}

private fun InputStream.line(): String {
    val out = ByteArrayOutputStream()
    while (out.size() <= 1024) {
        val ch = read()
        if (ch < 0) throw java.io.EOFException()
        if (ch == 10) return out.toString("UTF-8").trimEnd('\r')
        out.write(ch)
    }
    throw java.io.IOException()
}

object Push {
    const val LIVE = "beta_live"
    const val MESSAGES = "beta_messages"
    val state = MutableStateFlow("ปิดอยู่")
    val running = MutableStateFlow(false)
    val last = MutableStateFlow<PushEvent?>(null)

    fun allowed(c: Context): Boolean {
        val manager = c.getSystemService(NotificationManager::class.java)
        return manager.areNotificationsEnabled() &&
            manager.getNotificationChannel(MESSAGES)?.importance !=
                NotificationManager.IMPORTANCE_NONE
    }

    fun start(c: Context) {
        if (!allowed(c)) {
            state.value = "ต้องอนุญาตการแจ้งเตือนก่อน"
            return
        }
        runCatching { c.startForegroundService(Intent(c, PushService::class.java)) }
            .onFailure { state.value = "เปิดการเชื่อมต่อไม่ได้ ลองใหม่เมื่ออยู่ในแอป" }
    }

    fun stop(c: Context) {
        running.value = false
        c.stopService(Intent(c, PushService::class.java))
        state.value = "ปิดอยู่"
    }
}

class PushService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile private var current: HttpsURLConnection? = null
    private val manager by lazy { getSystemService(NotificationManager::class.java) }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        manager.createNotificationChannel(
            NotificationChannel(Push.LIVE, "การเชื่อมต่อ Push", NotificationManager.IMPORTANCE_LOW)
        )
        manager.createNotificationChannel(
            NotificationChannel(
                Push.MESSAGES,
                "ข้อความจากเซิร์ฟเวอร์",
                NotificationManager.IMPORTANCE_DEFAULT,
            )
        )
        val stop =
            PendingIntent.getService(
                this,
                1,
                Intent(this, PushService::class.java).setAction("stop"),
                PendingIntent.FLAG_IMMUTABLE,
            )
        startForeground(
            82,
            Notification.Builder(this, Push.LIVE)
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle("เบต้า • เปิดรับ Push")
                .setContentText("แตะปิดเพื่อหยุดการเชื่อมต่อ")
                .setVisibility(Notification.VISIBILITY_SECRET)
                .setOngoing(true)
                .addAction(Notification.Action.Builder(null, "ปิด Push", stop).build())
                .build(),
        )
        Push.running.value = true
        Push.state.value = "กำลังเชื่อมต่อ"
        scope.launch { listen() }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "stop") stopSelf()
        return START_NOT_STICKY
    }

    private suspend fun listen() {
        val store = DeviceStore(this)
        val device = store.current()
        if (device == null) {
            stopSelf()
            return
        }
        var wait = 1500L
        while (scope.isActive && Push.running.value && device == store.current()) {
            try {
                if (!Push.allowed(this)) break
                val stream =
                    openGateway(
                        endpoint(device.url),
                        "events?after=" + store.cursor(device),
                        store.token(device),
                    )
                current = stream
                stream.setRequestProperty("Accept", "text/event-stream")
                if (stream.responseCode == 401) break
                check(
                    stream.responseCode == 200 &&
                        stream.contentType?.startsWith("text/event-stream") == true
                )
                stream.inputStream.buffered().use { input ->
                    Push.state.value = "เชื่อมต่อแล้ว"
                    while (scope.isActive) {
                        val line = input.line()
                        if (line == ": ping") wait = 1500L
                        val event = parseEvent(line, store.cursor(device)) ?: continue
                        if (
                            !scope.isActive ||
                                !Push.running.value ||
                                store.current() != device ||
                                !Push.allowed(this)
                        )
                            break
                        val open =
                            PendingIntent.getActivity(
                                this,
                                2,
                                Intent(this, MainActivity::class.java)
                                    .setAction("app.beta.INBOX")
                                    .addFlags(
                                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                                            Intent.FLAG_ACTIVITY_CLEAR_TOP
                                    ),
                                PendingIntent.FLAG_IMMUTABLE,
                            )
                        val text = event.label
                        val notification =
                            Notification.Builder(this, Push.MESSAGES)
                                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                                .setContentTitle("เบต้า • Push")
                                .setContentText(text)
                                .setContentIntent(open)
                                .setAutoCancel(true)
                                .setOnlyAlertOnce(true)
                                .setVisibility(Notification.VISIBILITY_SECRET)
                                .build()
                        manager.notify("beta-" + device.id, 83, notification)
                        store.acknowledge(device, event)
                        Push.last.value = event
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (scope.isActive) Push.state.value = "ขาดการเชื่อมต่อ กำลังลองใหม่"
            } finally {
                current?.disconnect()
                current = null
            }
            delay(wait)
            wait = minOf(60000L, wait * 2)
        }
        stopSelf()
    }

    override fun onDestroy() {
        scope.cancel()
        val connection = current
        if (connection != null)
            CoroutineScope(Dispatchers.IO).launch { runCatching { connection.disconnect() } }
        Push.running.value = false
        Push.state.value = "ปิดอยู่"
        super.onDestroy()
    }
}
