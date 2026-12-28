package app.beta

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.URI
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.net.ssl.HttpsURLConnection
import kotlinx.coroutines.*
import kotlinx.serialization.json.*

class GatewayError(val status: Int) : java.io.IOException("HTTP $status")

fun InputStream.readSmall(limit: Int): ByteArray {
    val output = ByteArrayOutputStream()
    val buf = ByteArray(4096)
    while (true) {
        val n = read(buf)
        if (n < 0) return output.toByteArray()
        require(output.size() + n <= limit)
        output.write(buf, 0, n)
    }
}

fun openGateway(uri: URI, path: String, token: String?): HttpsURLConnection {
    val base = endpoint(uri.toString()).toString().trimEnd('/')
    require(
        path in setOf("pair", "test", "unlink", "ask") ||
            Regex("events[?]after=[0-9]+").matches(path)
    )
    return (URI("$base/$path").toURL().openConnection() as HttpsURLConnection).apply {
        instanceFollowRedirects = false
        useCaches = false
        connectTimeout = 9000
        readTimeout = 35000
        setRequestProperty("Cache-Control", "no-store")
        if (token != null) setRequestProperty("Authorization", "Bearer $token")
    }
}

suspend fun post(uri: URI, path: String, token: String?, data: Obj = empty): Obj =
    withContext(Dispatchers.IO) {
        val connection = openGateway(uri, path, token)
        try {
            connection.requestMethod = "POST"
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            val bytes = data.toString().encodeToByteArray()
            connection.setFixedLengthStreamingMode(bytes.size)
            connection.outputStream.use { it.write(bytes) }
            if (connection.responseCode != 200) throw GatewayError(connection.responseCode)
            val text =
                connection.inputStream
                    .use { it.readSmall(32768) }
                    .decodeToString(throwOnInvalidSequence = true)
            Json.parseToJsonElement(text).jsonObject
        } finally {
            connection.disconnect()
        }
    }

data class Device(val url: String, val id: String)

class DeviceStore(context: Context) {
    private val data = context.getSharedPreferences("beta_device", Context.MODE_PRIVATE)
    private val alias = "beta_session_v3"

    private fun key(create: Boolean): SecretKey {
        val vault = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (vault.getKey(alias, null) as? SecretKey)?.let {
            return it
        }
        check(create)
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
            .apply {
                init(
                    KeyGenParameterSpec.Builder(
                            alias,
                            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
                        )
                        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                        .build()
                )
            }
            .generateKey()
    }

    fun current(): Device? {
        val id = data.getString("device", null) ?: return null
        return Device(data.getString("url", null) ?: return null, id)
    }

    suspend fun pair(url: String, code: String): Device =
        withContext(Dispatchers.IO) {
            check(current() == null)
            val clean = endpoint(url.trim()).toString().trimEnd('/')
            require(code.trim().length in 16..128)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key(true))
            val response =
                post(endpoint(clean), "pair", null, buildJsonObject { put("code", code.trim()) })
            val device = Device(clean, response.text("device"))
            require(device.id.matches(Regex("[a-f0-9]{16}")))
            val secret = response.text("token")
            require(secret.matches(Regex("[A-Za-z0-9_-]{32,128}")))
            cipher.updateAAD((device.url + "|" + device.id).encodeToByteArray())
            val encrypted = cipher.iv + cipher.doFinal(secret.encodeToByteArray())
            check(
                data
                    .edit()
                    .clear()
                    .putString("url", clean)
                    .putString("device", device.id)
                    .putString("key", Base64.encodeToString(encrypted, Base64.NO_WRAP))
                    .commit()
            )
            device
        }

    fun token(device: Device): String {
        check(device == current())
        val bytes = Base64.decode(checkNotNull(data.getString("key", null)), Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(false), GCMParameterSpec(128, bytes, 0, 12))
        cipher.updateAAD((device.url + "|" + device.id).encodeToByteArray())
        return cipher.doFinal(bytes, 12, bytes.size - 12).decodeToString()
    }

    suspend fun unlink(device: Device): Boolean =
        withContext(Dispatchers.IO) {
            check(device == current())
            val revoked =
                runCatching { post(endpoint(device.url), "unlink", token(device)) }.isSuccess
            check(data.edit().clear().commit())
            KeyStore.getInstance("AndroidKeyStore").apply {
                load(null)
                deleteEntry(alias)
            }
            revoked
        }

    fun cursor(device: Device) = data.getLong("last-" + device.id, 0)

    fun inbox(): List<PushEvent> =
        data.getString("inbox", null)?.lines().orEmpty().mapNotNull { parseEvent(it, 0) }

    fun clearInbox() {
        data.edit().remove("inbox").apply()
    }

    fun acknowledge(device: Device, event: PushEvent) {
        if (current() == device && event.id > cursor(device)) {
            val messages =
                (listOf(event) + inbox()).take(20).joinToString("\n") { row ->
                    "data: " +
                        buildJsonObject {
                            put("id", row.id)
                            put("kind", row.kind)
                        }
                }
            check(
                data
                    .edit()
                    .putLong("last-" + device.id, event.id)
                    .putString("inbox", messages)
                    .commit()
            )
        }
    }
}

class HttpsAssistant(
    private val store: DeviceStore,
    private val device: Device,
    private val external: Boolean = false,
) : AssistantAdapter {
    override suspend fun request(uri: URI, query: Obj): String =
        withContext(Dispatchers.IO) {
            require(device.url == uri.toString())
            val payload = if (external) query.change("external" to JsonPrimitive(true)) else query
            val result = post(uri, "ask", store.token(device), payload)
            result.text("answer").also { require(it.length in 1..4096) }
        }
}
