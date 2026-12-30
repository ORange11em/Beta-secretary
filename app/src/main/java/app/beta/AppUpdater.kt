package app.beta

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import app.beta.ui.components.BetaCard
import app.beta.ui.components.BetaOutlinedButton
import app.beta.ui.theme.BetaSpacing
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

private const val RELEASE_API_URL =
    "https://api.github.com/repos/ORange11em/Beta-secretary/releases/tags/latest-debug"
private const val RELEASE_PAGE_URL =
    "https://github.com/ORange11em/Beta-secretary/releases/tag/latest-debug"
private const val PREFERRED_APK = "Beta-Secretary-latest-release.apk"
private const val FALLBACK_APK = "Beta-Secretary-latest-debug.apk"

data class UpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val apkName: String,
    val downloadUrl: String,
    val sizeBytes: Long,
    val hasUpdate: Boolean,
    val notes: String,
)

fun parseReleaseUpdateInfo(jsonRaw: String, currentVersionCode: Int): UpdateInfo? {
    val root = Json.parseToJsonElement(jsonRaw).jsonObject
    val body = root["body"]?.jsonPrimitive?.content.orEmpty()
    val assets = root["assets"]?.jsonArray ?: return null

    val apkObj =
        assets
            .map { it.jsonObject }
            .firstOrNull { it["name"]?.jsonPrimitive?.content == PREFERRED_APK }
            ?: assets
                .map { it.jsonObject }
                .firstOrNull { it["name"]?.jsonPrimitive?.content == FALLBACK_APK }
            ?: return null

    val downloadUrl = apkObj["browser_download_url"]?.jsonPrimitive?.content ?: return null
    val apkName = apkObj["name"]?.jsonPrimitive?.content ?: PREFERRED_APK
    val sizeBytes = apkObj["size"]?.jsonPrimitive?.longOrNull ?: 0L

    val codeMatch = Regex("""versionCode:(\d+)""").find(body)
    val nameMatch = Regex("""versionName:([^\s]+)""").find(body)
    val remoteCode = codeMatch?.groupValues?.get(1)?.toIntOrNull() ?: 0
    val remoteName = nameMatch?.groupValues?.get(1) ?: "latest"

    val hasUpdate = remoteCode > currentVersionCode
    val cleanNotes =
        body.replace(Regex("""<!--.*?-->""", RegexOption.DOT_MATCHES_ALL), "").trim()

    return UpdateInfo(
        versionCode = remoteCode,
        versionName = remoteName,
        apkName = apkName,
        downloadUrl = downloadUrl,
        sizeBytes = sizeBytes,
        hasUpdate = hasUpdate,
        notes = cleanNotes,
    )
}

private suspend fun fetchLatestReleaseInfo(): Result<UpdateInfo> =
    withContext(Dispatchers.IO) {
        runCatching {
            val conn =
                (URL(RELEASE_API_URL).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 10_000
                    readTimeout = 15_000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "BetaSecretary/${BuildConfig.VERSION_NAME}")
                }
            try {
                check(conn.responseCode in 200..299) {
                    "เช็กอัปเดตไม่สำเร็จ (HTTP ${conn.responseCode})"
                }
                val raw = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                parseReleaseUpdateInfo(raw, BuildConfig.VERSION_CODE)
                    ?: error("ยังไม่พบไฟล์ APK ในหน้า Release")
            } finally {
                conn.disconnect()
            }
        }
    }

private suspend fun downloadApkToCache(
    context: Context,
    url: String,
    onProgress: (Float) -> Unit,
): Result<File> =
    withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, "updates").apply { mkdirs() }
            val outFile = File(dir, "beta-update.apk")
            val conn =
                (URL(url).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = true
                    connectTimeout = 15_000
                    readTimeout = 60_000
                    setRequestProperty("User-Agent", "BetaSecretary/${BuildConfig.VERSION_NAME}")
                }
            try {
                check(conn.responseCode in 200..299) {
                    "ดาวน์โหลดไม่สำเร็จ (HTTP ${conn.responseCode})"
                }
                val total = conn.contentLengthLong.takeIf { it > 0 } ?: 0L
                var received = 0L
                conn.inputStream.use { input ->
                    outFile.outputStream().use { output ->
                        val buf = ByteArray(16 * 1024)
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            output.write(buf, 0, n)
                            received += n
                            if (total > 0L) {
                                onProgress((received.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                            }
                        }
                    }
                }
                check(outFile.exists() && outFile.length() > 1_000_000L) {
                    "ไฟล์ที่ดาวน์โหลดไม่สมบูรณ์ กรุณาลองใหม่"
                }
                outFile
            } finally {
                conn.disconnect()
            }
        }
    }

private fun launchApkInstaller(context: Context, apkFile: File): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
        val permIntent =
            Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}"),
                )
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(permIntent) }
        return false
    }
    val uri = FileProvider.getUriForFile(context, "${BuildConfig.APPLICATION_ID}.files", apkFile)
    val installIntent =
        Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    return runCatching {
        context.startActivity(installIntent)
        true
    }.getOrDefault(false)
}

@Composable
fun AppUpdateCard(modifier: Modifier = Modifier) {
    val t = telemetry
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var checking by remember { mutableStateOf(false) }
    var downloading by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var info by remember { mutableStateOf<UpdateInfo?>(null) }
    var message by remember { mutableStateOf<String?>(null) }

    BetaCard(modifier = modifier) {
        Text("อัปเดตแอป (ติดตั้งทับ)", style = MaterialTheme.typography.titleMedium, color = t.ink)
        Text(
            "เวอร์ชันปัจจุบัน: ${BuildConfig.VERSION_NAME} (#${BuildConfig.VERSION_CODE})",
            color = t.muted,
            style = MaterialTheme.typography.bodySmall,
        )

        info?.let { u ->
            val mb = if (u.sizeBytes > 0) " (${(u.sizeBytes / 1_048_576)} MB)" else ""
            Text(
                if (u.hasUpdate) "พบเวอร์ชันใหม่: ${u.versionName} (#${u.versionCode})$mb"
                else "เป็นเวอร์ชันล่าสุดแล้ว (${u.versionName})",
                color = if (u.hasUpdate) t.lime else t.accent,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            )
            if (u.notes.isNotBlank() && u.hasUpdate) {
                Text(u.notes, color = t.muted, style = MaterialTheme.typography.bodySmall)
            }
        }

        message?.let {
            Text(it, color = t.amber, style = MaterialTheme.typography.bodySmall)
        }

        if (downloading) {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(6.dp)),
                color = t.lime,
                trackColor = t.surfaceRaised,
            )
            Text(
                "กำลังดาวน์โหลด... ${(progress * 100).toInt()}%",
                color = t.muted,
                style = MaterialTheme.typography.bodySmall,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(BetaSpacing.xs),
        ) {
            Box(Modifier.weight(1f)) {
                BetaOutlinedButton(
                    label = if (checking) "กำลังเช็ก..." else "เช็กอัปเดต",
                    enabled = !checking && !downloading,
                    onClick = {
                        checking = true
                        message = null
                        scope.launch {
                            fetchLatestReleaseInfo()
                                .onSuccess { info = it }
                                .onFailure { message = it.message ?: "เช็กอัปเดตไม่สำเร็จ" }
                            checking = false
                        }
                    },
                )
            }
            if (info?.hasUpdate == true) {
                Box(Modifier.weight(1f)) {
                    Action(if (downloading) "กำลังโหลด..." else "ติดตั้งทับเลย") {
                        if (downloading) return@Action
                        val target = info ?: return@Action
                        downloading = true
                        progress = 0f
                        message = null
                        scope.launch {
                            downloadApkToCache(context, target.downloadUrl) { p ->
                                progress = p
                            }.onSuccess { apk ->
                                val launched = launchApkInstaller(context, apk)
                                if (!launched) {
                                    message =
                                        "กรุณาเปิดสิทธิ์ “ติดตั้งแอปที่ไม่รู้จัก” แล้วกด “ติดตั้งทับเลย” อีกครั้ง"
                                }
                            }.onFailure {
                                message = it.message ?: "ดาวน์โหลดไม่สำเร็จ"
                            }
                            downloading = false
                        }
                    }
                }
            }
        }

        Link("เปิดหน้าดาวน์โหลด APK บน GitHub") {
            runCatching {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse(RELEASE_PAGE_URL))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    }
}
