package app.beta

import android.app.NotificationManager
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.security.KeyStore
import java.security.cert.CertificateFactory
import javax.net.ssl.*
import kotlinx.coroutines.*
import kotlinx.serialization.json.*
import org.junit.*
import org.junit.Assert.*

class CloudTest {
    @Test
    fun httpsChatAndLivePush() {
        Assume.assumeTrue(
            InstrumentationRegistry.getArguments().getString("privateGateway") == "true"
        )
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val cert = File(ctx.cacheDir, "local-ca.crt")
        val code = File(ctx.cacheDir, "pair.tmp")
        val store = DeviceStore(ctx)
        val manager = ctx.getSystemService(NotificationManager::class.java)
        val previous = HttpsURLConnection.getDefaultSSLSocketFactory()
        val trust =
            KeyStore.getInstance(KeyStore.getDefaultType()).apply {
                load(null)
                cert.inputStream().use {
                    setCertificateEntry(
                        "test",
                        CertificateFactory.getInstance("X.509").generateCertificate(it),
                    )
                }
            }
        val factory =
            TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm()).apply {
                init(trust)
            }
        val tls = SSLContext.getInstance("TLS").apply { init(null, factory.trustManagers, null) }
        val url = "https://127.0.0.1:19443"
        assertNull("isolated emulator required", store.current())
        var paired: Device? = null
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        try {
            HttpsURLConnection.setDefaultSSLSocketFactory(tls.socketFactory)
            runBlocking {
                val device = store.pair(url, code.readText().trim())
                paired = device
                code.delete()
                val remote = HttpsAssistant(store, device)
                val prefs =
                    mapOf(
                        "server" to url,
                        "consent-CHAT" to url,
                        "consent-FOOD" to url,
                        "consent-REVIEW" to url,
                        "consent-SEARCH" to url,
                    )
                assertTrue(
                    ask(remote, prefs, Feature.CHAT, "ช่วยวางแผนงาน").contains("เผื่อเวลาเดินทาง")
                )
                assertTrue(ask(remote, prefs, Feature.FOOD, "ไข่ต้ม").contains("78 kcal"))
                assertTrue(ask(remote, prefs, Feature.REVIEW, "ยังไม่ได้บันทึก").contains("1 หมวด"))
                assertTrue(ask(remote, prefs, Feature.SEARCH, "ย้ายเครื่อง").contains("สำรอง"))
                assertTrue(LocalAI.answer(ctx, "ช่วยวางแผนงาน").contains("เผื่อเวลาเดินทาง"))
                assertFalse(LocalAI.answer(ctx, "ชาไข่มุก", true).contains("78 kcal"))
                scenario.onActivity { Push.start(it) }
                withTimeout(70000) { while (Push.state.value != "เชื่อมต่อแล้ว") delay(300) }
                scenario.onActivity { it.moveTaskToBack(true) }
                delay(1000)
                val event = post(endpoint(url), "test", store.token(device)).number("id")
                withTimeout(60000) { while (Push.last.value?.id != event) delay(300) }
                assertEquals("test", Push.last.value?.kind)
                assertEquals(event, DeviceStore(ctx).cursor(device))
                assertEquals(listOf(PushEvent(event, "test")), DeviceStore(ctx).inbox())
                store.acknowledge(device, PushEvent(event, "test"))
                assertEquals(1, store.inbox().size)
                store.clearInbox()
                assertTrue(store.inbox().isEmpty())
                assertEquals(event, store.cursor(device))
                withTimeout(30000) {
                    while (manager.activeNotifications.none { it.id == 83 }) delay(200)
                }
                assertEquals(
                    android.app.Notification.VISIBILITY_SECRET,
                    manager.activeNotifications.first { it.id == 83 }.notification.visibility,
                )
                Push.stop(ctx)
                manager.cancel("beta-" + device.id, 83)
                assertTrue(store.unlink(device))
                assertNull(store.current())
            }
        } finally {
            Push.stop(ctx)
            paired?.let { d -> if (store.current() == d) runBlocking { store.unlink(d) } }
            HttpsURLConnection.setDefaultSSLSocketFactory(previous)
            cert.delete()
            code.delete()
            scenario.close()
        }
    }
}
