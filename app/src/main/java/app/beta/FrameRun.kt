package app.beta

import android.util.Log
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.*
import androidx.metrics.performance.JankStats
import java.time.*
import kotlin.math.ceil
import kotlinx.coroutines.*
import kotlinx.serialization.json.*

// Runs only in the separate, non-debuggable .bench3 application sandbox.
object FrameRun {
    var look by mutableIntStateOf(0)
    @Volatile private var step = "open"
    private val samples = linkedMapOf<String, MutableList<Long>>()
    private var stats: JankStats? = null
    private var hz = 60f
    private var ran = false

    fun start(window: android.view.Window) {
        @Suppress("DEPRECATION")
        hz = window.windowManager.defaultDisplay.refreshRate
        stats =
            JankStats.createAndTrack(window) { frame ->
                synchronized(samples) {
                    samples.getOrPut(step) { mutableListOf() }.add(frame.frameDurationUiNanos)
                }
            }
    }

    private fun report() {
        stats?.isTrackingEnabled = false
        synchronized(samples) {
            samples.forEach { (name, values) ->
                val n = values.size
                val p95 = values.sorted()[ceil(n * 0.95).toInt() - 1] / 1e6
                val late = values.count { it > 1e9 / hz }
                Log.i("BetaFrames", "$name hz=$hz frames=$n ui_p95_ms=$p95 over=$late")
            }
        }
        Log.i("BetaFrames", "finished")
    }

    @Composable
    fun Scenario(page: String, list: LazyListState, d: Desk, go: Go) {
        LaunchedEffect(page) {
            if (ran || BuildConfig.BUILD_TYPE != "benchmark") return@LaunchedEffect
            when (page) {
                "today" -> {
                    d.setting("started", "1")
                    delay(4000)
                    step = "week"
                    go("plan")
                }
                "plan" -> {
                    delay(2000)
                    repeat(6) {
                        d.setting("viewDate", LocalDate.now().plusWeeks(it.toLong()).toString())
                        delay(700)
                    }
                    step = "look"
                    repeat(5) {
                        look = (look + 1) % 5
                        delay(900)
                    }
                    step = "setup"
                    val b = d.book
                    val messages =
                        withContext(Dispatchers.Default) {
                            (1..500).map { n ->
                                buildJsonObject {
                                    put("id", "demo-$n")
                                    put("message", "รายการทดสอบ $n")
                                    put("reply", "ตัวอย่าง")
                                    put("date", LocalDate.now().toString())
                                }
                            }
                        }
                    if (b.rows("betaMessages").isEmpty()) {
                        d.edit(b, "", b.withRows("betaMessages", messages))
                        withTimeout(60000) {
                            while (d.book.rows("betaMessages").isEmpty()) delay(200)
                        }
                    }
                    step = "chat"
                    go("chat")
                }
                "chat" -> {
                    delay(3500)
                    step = "history"
                    repeat(5) {
                        list.animateScrollToItem(25 + it * 30)
                        delay(250)
                    }
                    delay(1200)
                    ran = true
                    report()
                }
            }
        }
    }
}
