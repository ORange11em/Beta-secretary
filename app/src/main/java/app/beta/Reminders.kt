package app.beta

import android.app.*
import android.content.*
import android.os.Build
import androidx.work.*
import java.time.*
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

object Reminders {
    const val FIRE = "app.beta.FIRE"
    const val LATER = "app.beta.LATER"
    private const val CHANNEL = "agenda"
    private val lock = Mutex()

    private fun intent(c: Context, action: String = FIRE, whenMs: Long = 0) =
        PendingIntent.getBroadcast(
            c,
            0,
            Intent(c, AlarmReceiver::class.java).setAction(action).putExtra("due", whenMs),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    private fun next(a: Obj, now: ZonedDateTime): Long? {
        if (a.text("enabled") != "true") return null
        val days = a["days"] as kotlinx.serialization.json.JsonArray
        val t = timeKey(a.text("time"))
        if (days.isEmpty() && a.text("once").isNotEmpty())
            return a.number("once").takeIf { it > now.toInstant().toEpochMilli() }
        return (0..7)
            .map { now.plusDays(it.toLong()).with(t) }
            .firstOrNull {
                it > now &&
                    (days.isEmpty() ||
                        days.any { d -> d.toString() == weekday(it.toLocalDate()).toString() })
            }
            ?.toInstant()
            ?.toEpochMilli()
    }

    suspend fun sync(c: Context, fire: Long? = null, snooze: Boolean = false): String =
        lock.withLock {
            val am = c.getSystemService(AlarmManager::class.java)
            val nm = c.getSystemService(NotificationManager::class.java)
            val prefs = c.getSharedPreferences("delivery", Context.MODE_PRIVATE)
            val now = ZonedDateTime.now()
            val ms = now.toInstant().toEpochMilli()
            val repo = (c.applicationContext as BetaApp).repo
            val snap = repo.current()
            val data = snap.book
            val candidates =
                data
                    .agenda()
                    .map {
                        it.start()
                            .minusMinutes(it.number("remindBeforeMins"))
                            .atZone(now.zone)
                            .toInstant()
                            .toEpochMilli()
                    }
                    .toMutableList()
            val keys = mutableSetOf<String>()
            val update = prefs.edit()
            for (a in data.rows("alarms")) {
                val key = "once_" + a.text("id") + a.text("time")
                val instant =
                    if (
                        a["days"].toString() == "[]" && a.text("enabled") == "true" && "once" !in a
                    ) {
                        keys += key
                        if (prefs.contains(key)) prefs.getLong(key, 0)
                        else next(a, now)?.also { update.putLong(key, it) }
                    } else next(a, now)
                if (instant != null) candidates += instant
            }
            prefs.all.keys
                .filter { it.startsWith("once_") && it !in keys }
                .forEach { update.remove(it) }
            if (snooze) {
                nm.cancel(41)
                update.putLong("snooze", ms + 300000)
                candidates += ms + 300000
            } else candidates += prefs.getLong("snooze", 0)
            update.apply()
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, "เวลาและนัดหมาย", NotificationManager.IMPORTANCE_HIGH)
            )
            val enabled =
                nm.areNotificationsEnabled() &&
                    nm.getNotificationChannel(CHANNEL).importance !=
                        NotificationManager.IMPORTANCE_NONE
            if (
                enabled && fire != null && fire > 0 && fire == prefs.getLong("due", 0) && ms >= fire
            ) {
                val open =
                    PendingIntent.getActivity(
                        c,
                        0,
                        Intent(c, MainActivity::class.java),
                        PendingIntent.FLAG_IMMUTABLE,
                    )
                val note =
                    Notification.Builder(c, CHANNEL)
                        .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                        .setVisibility(Notification.VISIBILITY_SECRET)
                        .setContentTitle("เบต้า • ถึงเวลาแล้ว")
                        .setContentText("เปิดสมุดเพื่อดูรายละเอียด")
                        .setContentIntent(open)
                        .setAutoCancel(true)
                        .addAction(
                            Notification.Action.Builder(null, "เลื่อน 5 นาที", intent(c, LATER))
                                .build()
                        )
                        .build()
                nm.notify(41, note)
            }
            val due = candidates.filter { it > ms }.minOrNull()
            am.cancel(intent(c))
            prefs.edit().putLong("due", due ?: 0).apply()
            if (!enabled) return@withLock "ยังไม่ได้เตือน • ปิดสิทธิ์การแจ้งเตือน"
            if (due == null) return@withLock "ยังไม่มีการเตือนครั้งถัดไป"
            val exact = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()
            val pi = intent(c, FIRE, due)
            if (exact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, due, pi)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, due, pi)
            val d = Instant.ofEpochMilli(due).atZone(now.zone)
            "เตือนถัดไป ${thaiDate(d.toLocalDate())} ${d.toLocalTime().withNano(0)}" +
                if (exact) "" else " • อาจล่าช้า"
        }
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in listOf(Reminders.FIRE, Reminders.LATER)) {
            WorkManager.getInstance(context)
                .enqueueUniqueWork(
                    "refresh",
                    ExistingWorkPolicy.REPLACE,
                    OneTimeWorkRequestBuilder<Refresh>().build(),
                )
            return
        }
        val token = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                runCatching {
                    Reminders.sync(
                        context,
                        intent.getLongExtra("due", 0),
                        intent.action == Reminders.LATER,
                    )
                }
            } finally {
                token.finish()
            }
        }
    }
}

class Refresh(context: Context, p: WorkerParameters) : CoroutineWorker(context, p) {
    override suspend fun doWork() =
        runCatching {
                Reminders.sync(applicationContext)
                Result.success()
            }
            .getOrElse { Result.retry() }
}
