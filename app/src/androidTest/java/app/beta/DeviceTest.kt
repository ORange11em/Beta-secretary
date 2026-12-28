package app.beta

import android.content.Context
import android.content.res.Configuration
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import androidx.lifecycle.ViewModelProvider
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.time.LocalDateTime
import kotlinx.coroutines.*
import kotlinx.serialization.json.*
import org.junit.*
import org.junit.Assert.*

class StorageTest {
    @Test
    fun importTwiceRestoreAndReopen() = runBlocking {
        val c = ApplicationProvider.getApplicationContext<Context>()
        val name = "roundtrip-" + opId()
        val source =
            InstrumentationRegistry.getInstrumentation().context.assets.open("legacy.json").use {
                decodeBook(it.bounded())
            }
        fun open() =
            Room.databaseBuilder(c, Journal::class.java, name)
                .addMigrations(Journal.upgrade)
                .build()
        try {
            val data =
                open().useDb { repo ->
                    repeat(2) { n ->
                        repo.apply(opId(), n.toLong(), true) { merge(it, source).data }
                    }
                    assertEquals(source, repo.current().book)
                    val date = LocalDateTime.parse("2024-02-29T08:00:00")
                    val event = propose(IntentItem.Event("นัดทดสอบ", date), source, date)
                    repo.apply(event.id, 2) { event.next }
                    event.next
                }
            val backup =
                open().useDb { repo ->
                    assertEquals(data, repo.current().book)
                    exportBook(repo.current().book)
                }
            val fresh = Room.inMemoryDatabaseBuilder(c, Journal::class.java).build()
            fresh.useDb { repo ->
                repo.apply(opId(), 0, true) { merge(it, decodeBook(backup)).data }
                assertEquals(data, repo.current().book)
            }
        } finally {
            c.deleteDatabase(name)
        }
        Unit
    }

    private suspend fun <T> Journal.useDb(block: suspend (Repository) -> T): T {
        try {
            return block(Repository(this))
        } finally {
            close()
        }
    }

    @Test
    fun migrationAndRollback() = runBlocking {
        val c = ApplicationProvider.getApplicationContext<Context>()
        val name = "test-" + opId()
        val bytes = blankBook.toString().toByteArray()
        c.openOrCreateDatabase(name, 0, null).use { old ->
            old.execSQL(
                "CREATE TABLE Page (slot TEXT NOT NULL, part INTEGER NOT NULL, bytes BLOB NOT NULL, PRIMARY KEY(slot,part))"
            )
            old.execSQL("INSERT INTO Page VALUES('live',0,?)", arrayOf(bytes))
            old.version = 1
        }
        val db =
            Room.databaseBuilder(c, Journal::class.java, name)
                .addMigrations(Journal.upgrade)
                .build()
        try {
            val r = Repository(db)
            assertEquals(blankBook, r.current().book)
            val water = propose(IntentItem.Drink(2, 600), blankBook, LocalDateTime.now())
            r.apply(water.id, 0) { water.next }
            assertNull(r.apply(water.id, 0) { error("duplicate") })
            assertTrue(
                runCatching { r.apply("cancel", 1) { throw CancellationException() } }.isFailure
            )
            db.openHelper.writableDatabase.execSQL(
                "CREATE TRIGGER fail BEFORE INSERT ON Page WHEN NEW.slot='live' BEGIN SELECT RAISE(ABORT,'simulated full disk'); END"
            )
            assertTrue(runCatching { r.apply("full", 1, true) { blankBook } }.isFailure)
            assertEquals(Snapshot(water.next, 1), r.current())
            db.openHelper.writableDatabase.execSQL("DROP TRIGGER fail")
            r.apply("import", 1, true) { blankBook }
            assertTrue(runCatching { r.revert(1) }.isFailure)
            r.revert(2, true)
            assertEquals(water.next, r.current().book)
        } finally {
            db.close()
            c.deleteDatabase(name)
        }
        Unit
    }
}

// Only run on an isolated emulator using synthetic records.
class DeviceTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    @Test
    fun layouts() {
        Assume.assumeTrue(
            InstrumentationRegistry.getArguments().getString("syntheticScreens") == "true"
        )
        val device = ui.activity
        val d = ViewModelProvider(device)[Desk::class.java]
        ui.waitUntil(60000) { d.state.value != null && d.options.value != null }
        val target = mutableStateOf(360)
        val scale = mutableStateOf(1f)
        ui.activityRule.scenario.onActivity { activity ->
            activity.setContent {
                val width = target.value
                val config = Configuration(LocalConfiguration.current)
                config.screenWidthDp = width
                val density = activity.resources.displayMetrics.widthPixels.toFloat() / width
                CompositionLocalProvider(
                    LocalConfiguration provides config,
                    LocalDensity provides Density(density, scale.value),
                ) {
                    Beta(d)
                }
            }
        }
        d.setting("started", "0")
        waitFor("เริ่มด้วยสมุดเปล่า")
        capture("welcome")
        tap("เริ่มด้วยสมุดเปล่า")
        waitFor("คุยกับเบต้า")
        val sizes =
            InstrumentationRegistry.getArguments().getString("widths")?.split(",")?.map {
                it.toInt()
            } ?: listOf(320, 360, 412, 600)
        for (theme in listOf("สว่าง", "มืด")) {
            d.setting("theme", theme)
            ui.waitUntil(60000) { d.options.value?.get("theme") == theme }
            for (width in sizes) {
                ui.runOnIdle { target.value = width }
                capture((if (theme == "สว่าง") "light" else "dark") + width)
            }
        }
        d.setting("theme", "สว่าง")
        ui.runOnIdle {
            target.value = 320
            scale.value = 2f
        }
        capture("large")
        ui.runOnIdle {
            target.value = 360
            scale.value = 1f
        }
        tap("วางแผน")
        waitFor("‹  7 วัน")
        capture("plan")
        tap("ดูแลตัวเอง")
        waitFor("ขึ้นบน")
        capture("care")
        tap("การเงิน")
        waitFor("เดือนนี้")
        capture("finance")
        ui.onNode(
                hasText("วันนี้") and
                    SemanticsMatcher.expectValue(
                        androidx.compose.ui.semantics.SemanticsProperties.Role,
                        androidx.compose.ui.semantics.Role.Tab,
                    )
            )
            .performClick()
        waitFor("คุยกับเบต้า")
        tap("คุยกับเบต้า")
        waitFor("ส่ง")
        capture("chat-empty")
        ui.onNode(hasSetTextAction()).performTextReplacement("ช่วยวางแผนงาน")
        tap("ถาม AI ในเครื่อง")
        val answer = hasText("เผื่อเวลาเดินทาง", substring = true)
        ui.waitUntil(60000) { ui.onAllNodes(answer).fetchSemanticsNodes().isNotEmpty() }
        ui.onNode(answer).performScrollTo()
        capture("thai-ai")
        ui.onNode(hasSetTextAction()).performTextReplacement("")
        ui.onNodeWithContentDescription("โปรไฟล์").performClick()
        waitFor("AI และ Push")
        ui.onNodeWithText("จับคู่เซิร์ฟเวอร์").performScrollTo()
        capture("services")
    }

    private fun waitFor(label: String) {
        ui.waitUntil(120000) { ui.onAllNodesWithText(label).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun tap(label: String) {
        waitFor(label)
        ui.onAllNodesWithText(label)[0].performClick()
    }

    private fun capture(key: String) {
        if (InstrumentationRegistry.getArguments().getString("syntheticScreens") != "true") return
        ui.activityRule.scenario.onActivity {
            it.window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        }
        ui.waitForIdle()
        Thread.sleep(1500)
        val img = ui.onRoot().captureToImage().asAndroidBitmap()
        File(ui.activity.filesDir, "$key.png").outputStream().use {
            img.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    @Test
    fun coachAndFood() {
        val d = ViewModelProvider(ui.activity)[Desk::class.java]
        ui.waitUntil(90000) { d.options.value != null && d.state.value != null }
        val date = java.time.LocalDate.now().toString()
        val initial = d.book
        d.setting("started", "1")
        val old = d.options.value?.get("coach") ?: "ทั่วไป"
        d.setting("coach", "Femboy")
        try {
            waitFor("คุยกับเบต้า")
            tap("ดูแลตัวเอง")
            waitFor("ขึ้นบน")
            tap(titles.getValue("workout"))
            waitFor("Femboy")
            fun choose(label: String) {
                waitFor(label)
                ui.onAllNodesWithText(label)[0].performScrollTo().performClick()
            }
            choose("แรงต้าน")
            ui.waitUntil(90000) {
                d.book.day(date).obj("workout").text("overrideProgramId") == "strength"
            }
            capture("workout")
            waitFor("ย้อนกลับ")
            tap("ย้อนกลับ")
            ui.waitUntil(90000) { d.book == initial }
            ui.onNodeWithContentDescription("กลับ").performClick()
            waitFor("ขึ้นบน")
            tap(titles.getValue("food"))
            choose("เลือกชุดมื้อกลางวันและเย็น")
            choose("วุ้นเส้น")
            ui.waitUntil(90000) { d.book.day(date).obj("nutrition").text("noodle") == "glass" }
            capture("food")
            waitFor("ย้อนกลับ")
            tap("ย้อนกลับ")
            ui.waitUntil(90000) { d.book == initial }
        } finally {
            d.setting("coach", old)
        }
    }

    @Test
    fun offlineFlow() {
        ui.waitUntil(120000) {
            ui.onAllNodesWithText("เริ่มด้วยสมุดเปล่า").fetchSemanticsNodes().isNotEmpty() ||
                ui.onAllNodesWithText("คุยกับเบต้า").fetchSemanticsNodes().isNotEmpty()
        }
        if (ui.onAllNodesWithText("เริ่มด้วยสมุดเปล่า").fetchSemanticsNodes().isNotEmpty()) {
            capture("welcome")
            tap("เริ่มด้วยสมุดเปล่า")
        }
        waitFor("คุยกับเบต้า")
        capture("today")
        tap("คุยกับเบต้า")
        waitFor("ส่ง")
        ui.onNode(hasSetTextAction()).performTextReplacement("ดื่มน้ำไป 2 ขวด ขวดละ 600 มล.")
        ui.activityRule.scenario.recreate()
        waitFor("ส่ง")
        ui.onNodeWithText("ดื่มน้ำไป 2 ขวด ขวดละ 600 มล.").assertExists()
        capture("chat")
        tap("ส่ง")
        tap("ยืนยัน")
        waitFor("ย้อนกลับ")
        val repo = (ui.activity.application as BetaApp).repo
        fun total() = runBlocking {
            repo.current().book.day(java.time.LocalDate.now().toString()).number("waterMl")
        }
        val before = total()
        assertTrue(before >= 1200L)
        ui.onNode(hasSetTextAction()).performTextReplacement("จริง ๆ ขวดละ 500")
        tap("ส่ง")
        tap("ยืนยัน")
        ui.waitUntil(60000) { total() == before - 200 }
        tap("ย้อนกลับ")
        ui.waitUntil(60000) { total() == before }
    }
}
