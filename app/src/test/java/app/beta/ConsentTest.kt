package app.beta

import kotlinx.coroutines.*
import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test

class ConsentTest {
    private val server = "https://example.invalid/beta"

    @Test
    fun noRequestWithoutConsent() {
        val adapter = AssistantAdapter { _, _ -> error("unexpected call") }
        val settings = mapOf("server" to server, "consent-CHAT" to server)
        for (feature in listOf(Feature.FOOD, Feature.SEARCH, Feature.REVIEW)) {
            assertThrows(IllegalStateException::class.java) {
                runBlocking { ask(adapter, settings, feature, "ข้อความ") }
            }
        }
        assertThrows(IllegalStateException::class.java) {
            runBlocking {
                ask(
                    adapter,
                    settings + ("server" to "https://example.org"),
                    Feature.CHAT,
                    "ข้อความ",
                )
            }
        }
    }

    @Test
    fun requestOnlyIncludesSelectedData() {
        var sent: Obj? = null
        val adapter = AssistantAdapter { url, body ->
            assertEquals(server, url.toString())
            sent = body
            "ข้อความตอบ"
        }
        val settings =
            mapOf(
                "server" to server,
                "consent-CHAT" to server,
                "name" to "sample",
                "goal" to "sample",
            )
        val reply = runBlocking { ask(adapter, settings, Feature.CHAT, "ถาม") }
        assertEquals("ข้อความตอบ", reply)
        assertEquals(setOf("feature", "text"), sent!!.keys)
        assertEquals("ถาม", sent!!.text("text"))
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { ask(adapter, settings, Feature.CHAT, "ถาม", "/9j/abc") }
        }
    }

    @Test
    fun refusesUnsafeEndpoints() {
        for (raw in
            listOf(
                "http://example.invalid",
                "https://example.invalid/?a=b",
                "https://name@example.invalid",
                "https://example.invalid/#fragment",
            )) {
            assertThrows(IllegalArgumentException::class.java) { endpoint(raw) }
        }
    }

    @Test
    fun delayedResponseCancelled() = runBlocking {
        val started = CompletableDeferred<Unit>()
        val adapter = AssistantAdapter { _, _ ->
            started.complete(Unit)
            delay(2000)
            "ข้อความตอบ"
        }
        var received = ""
        val job = launch {
            received =
                ask(
                    adapter,
                    mapOf("server" to server, "consent-REVIEW" to server),
                    Feature.REVIEW,
                    "ข้อมูลสรุป",
                )
        }
        started.await()
        job.cancelAndJoin()
        assertEquals("", received)
    }
}
