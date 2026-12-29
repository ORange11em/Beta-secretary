package app.beta

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import androidx.exifinterface.media.ExifInterface
import androidx.lifecycle.compose.*
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.ByteArrayOutputStream
import java.time.*
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.*
import kotlinx.serialization.json.*

// Decode a sampled bitmap and strip metadata before persist. No URI grant is retained.
internal fun decodePicture(c: Context, uri: Uri): Bitmap {
    fun stream() = checkNotNull(c.contentResolver.openInputStream(uri))
    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    stream().use { BitmapFactory.decodeStream(it, null, opts) }
    require(opts.outWidth in 1..20000 && opts.outHeight in 1..20000)
    val exif = stream().use { ExifInterface(it) }
    opts.inJustDecodeBounds = false
    while (maxOf(opts.outWidth, opts.outHeight) / opts.inSampleSize > 1600) opts.inSampleSize *= 2
    val src = stream().use { checkNotNull(BitmapFactory.decodeStream(it, null, opts)) }
    val matrix =
        Matrix().apply {
            if (exif.isFlipped) postScale(-1f, 1f)
            postRotate(exif.rotationDegrees.toFloat())
        }
    return Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
}

internal fun packJpeg(b: Bitmap): String {
    val scale = minOf(1f, 640f / maxOf(b.height, b.width))
    val tiny =
        Bitmap.createScaledBitmap(
            b,
            maxOf(1, (b.width * scale).toInt()),
            maxOf(1, (b.height * scale).toInt()),
            true,
        )
    val out = ByteArrayOutputStream()
    check(tiny.compress(Bitmap.CompressFormat.JPEG, 82, out))
    return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
}

fun interface ReceiptReader {
    suspend fun amounts(image: Bitmap): List<String>
}

class LocalNumbers(private val context: Context) : ReceiptReader {
    companion object {
        @Volatile private var initialized = false

        @Synchronized
        internal fun init(context: Context) {
            if (!initialized) {
                com.google.mlkit.common.MlKit.initialize(context.applicationContext)
                initialized = true
            }
        }
    }

    override suspend fun amounts(image: Bitmap): List<String> =
        withContext(Dispatchers.IO) {
            init(context)
            suspendCancellableCoroutine { cont ->
                val scanner = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                scanner
                    .process(InputImage.fromBitmap(image, 0))
                    .addOnSuccessListener { result ->
                        val candidates = decimalAmounts(result.text)
                        if (cont.isActive) cont.resume(candidates)
                    }
                    .addOnFailureListener { if (cont.isActive) cont.resumeWithException(it) }
                    .addOnCompleteListener { scanner.close() }
            }
        }
}

@Composable
fun PhotoPicker(label: String, d: Desk, read: Boolean = false, chosen: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current
    var busy by remember { mutableStateOf(false) }
    var candidates by remember { mutableStateOf(listOf<String>()) }
    var thai by remember { mutableStateOf("") }
    var includeThai by remember { mutableStateOf(false) }
    val pick =
        rememberLauncherForActivityResult(OpenDocument()) { uri ->
            if (uri != null)
                scope.launch {
                    busy = true
                    candidates = emptyList()
                    try {
                        val img = withContext(Dispatchers.IO) { decodePicture(ctx, uri) }
                        if (read) {
                            thai =
                                if (includeThai)
                                    withContext(Dispatchers.IO) {
                                        runCatching { ThaiReader.read(ctx, img) }.getOrDefault("")
                                    }
                                else ""
                            val latin =
                                try {
                                    LocalNumbers(ctx).amounts(img)
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (_: Exception) {
                                    emptyList()
                                }
                            candidates = (latin + decimalAmounts(thai)).distinct()
                            if (candidates.isEmpty())
                                d.status.value = "ไม่พบตัวเลขทศนิยม กรอกยอดเองได้ค่ะ"
                        } else chosen(withContext(Dispatchers.Default) { packJpeg(img) })
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        d.status.value = "อ่านรูปไม่ได้ ลองรูปอื่นหรือกรอกเอง"
                    } finally {
                        busy = false
                    }
                }
        }
    if (read && !busy) {
        Link((if (includeThai) "✓ " else "") + "ทดลองอ่านข้อความไทยในเครื่อง") {
            includeThai = !includeThai
            thai = ""
        }
        if (thai.isNotBlank()) {
            app.beta.ui.components.BetaCard(padding = PaddingValues(app.beta.ui.theme.BetaSpacing.sm)) {
                Text(thai, style = MaterialTheme.typography.bodySmall, color = telemetry.ink)
                Link("ซ่อนข้อความ") { thai = "" }
            }
        }
    }
    if (busy) {
        Column(verticalArrangement = Arrangement.spacedBy(app.beta.ui.theme.BetaSpacing.xs)) {
            app.beta.ui.components.BetaSkeletonBox(
                modifier = Modifier.fillMaxWidth(),
                height = 18.dp,
            )
            Text(
                "กำลังอ่านรูปในเครื่อง...",
                color = telemetry.muted,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    } else {
        app.beta.ui.components.BetaOutlinedButton(label = label, onClick = { pick.launch(arrayOf("image/*")) })
    }
    if (candidates.isNotEmpty()) {
        app.beta.ui.components.BetaCard(padding = PaddingValues(app.beta.ui.theme.BetaSpacing.sm)) {
            Text(
                "เลือกยอดที่ถูกต้อง • ตัวเลขอาจอ่านผิดได้",
                color = telemetry.muted,
                style = MaterialTheme.typography.bodySmall,
            )
            Choices(candidates) {
                chosen(it)
                candidates = emptyList()
            }
        }
    }
}

@Composable
fun Photo(data: String, label: String) {
    var bitmap by remember(data) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(data) {
        bitmap =
            withContext(Dispatchers.Default) {
                runCatching {
                        val bytes = Base64.decode(data, Base64.NO_WRAP)
                        val opts = BitmapFactory.Options().also { it.inJustDecodeBounds = true }
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                        require(opts.outWidth in 1..640 && opts.outHeight in 1..640)
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size).asImageBitmap()
                    }
                    .getOrNull()
            }
    }
    val shape = RoundedCornerShape(app.beta.ui.theme.BetaRadius.md)
    val loaded = bitmap
    if (loaded == null) {
        app.beta.ui.components.BetaSkeletonBox(
            modifier = Modifier.fillMaxWidth(),
            height = 120.dp,
            radius = app.beta.ui.theme.BetaRadius.md,
        )
    } else {
        Image(
            loaded,
            label,
            Modifier.fillMaxWidth()
                .heightIn(max = 280.dp)
                .clip(shape)
                .border(1.dp, telemetry.borderSubtle, shape),
        )
    }
}

@Composable
fun Gallery(d: Desk, b: Obj, role: String, date: String) {
    val rows = b.rows("betaPhotos").filter { it.text("role") == role }.sortedBy { it.text("date") }
    PhotoPicker(if (role == "food") "เพิ่มรูปมื้ออาหาร" else "เพิ่มรูปเทียบส่วนตัว", d) { jpeg ->
        d.proposeEdit { book ->
            val row = buildJsonObject {
                put("id", opId())
                put("role", role)
                put("date", date)
                put("jpeg", jpeg)
            }
            Proposal("เก็บรูปย่อในเครื่อง • $date", book.upsert("betaPhotos", row))
        }
    }
    if (rows.isNotEmpty()) {
        Tag("รูปย่อในเครื่อง • ${rows.size} รูป")
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            rows.takeLast(12).forEach { item ->
                Column(Modifier.width(148.dp)) {
                    Photo(item.text("jpeg"), item.text("date"))
                    if (role == "food") ServiceButton(d, Feature.FOOD, "", item.text("jpeg"))
                    Link("ลบ • " + item.text("date")) {
                        d.proposeEdit { book ->
                            Proposal(
                                "ลบรูป " + item.text("date"),
                                book.withRows("betaPhotos", book.rows("betaPhotos") - item),
                            )
                        }
                    }
                }
            }
        }
    }
}
