package az.cografiya.ai.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import az.cografiya.ai.BuildConfig
import az.cografiya.ai.data.SupabaseAuth
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Seçilmiş ekran şəklini ≤1280px-ə kiçildib JPEG edir (yükləmə sürətli olsun). */
private suspend fun compressShot(ctx: Context, uri: Uri): ByteArray? = withContext(Dispatchers.IO) {
    runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 2560) sample *= 2
        val bmp = ctx.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return@runCatching null
        val k = 1280f / maxOf(bmp.width, bmp.height)
        val out = if (k < 1f) Bitmap.createScaledBitmap(bmp, (bmp.width * k).toInt(), (bmp.height * k).toInt(), true) else bmp
        ByteArrayOutputStream().also { out.compress(Bitmap.CompressFormat.JPEG, 80, it) }.toByteArray()
    }.getOrNull()
}

/** Xəta, təklif və rəy göndərmə forması (istəyə görə ekran şəkli ilə). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FeedbackForm(defaultContact: String) {
    val ctx = LocalContext.current
    var kind by rememberSaveable { mutableStateOf("Xəta") }
    var message by rememberSaveable { mutableStateOf("") }
    var contact by rememberSaveable { mutableStateOf(defaultContact) }
    var shot by remember { mutableStateOf<ByteArray?>(null) }
    var shotPreview by remember { mutableStateOf<Bitmap?>(null) }
    var sending by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    var failed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val uri = LocalUriHandler.current

    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { picked ->
        if (picked == null) return@rememberLauncherForActivityResult
        scope.launch {
            val bytes = compressShot(ctx, picked)
            if (bytes == null) { failed = true; status = "Şəkil açılmadı. Başqa şəkil seçin." }
            else {
                shot = bytes; failed = false; status = null
                shotPreview = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }
        }
    }

    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("Xəta", "Təklif", "Rəy", "Digər").forEach { k ->
            FilterChip(selected = kind == k, onClick = { kind = k }, label = { Text(k) })
        }
    }
    OutlinedTextField(
        value = message, onValueChange = { message = it.take(2000); status = null },
        label = { Text("Mesajınız") }, minLines = 4, modifier = Modifier.fillMaxWidth(),
    )

    // Ekran şəkli: telefonda ekran şəklini çəkin (güc + səs azaltma düyməsi), sonra buradan seçin.
    val preview = shotPreview
    if (preview != null) {
        Image(
            preview.asImageBitmap(), "Ekran şəkli",
            Modifier.fillMaxWidth().heightIn(max = 220.dp).clip(RoundedCornerShape(14.dp)),
            contentScale = ContentScale.Fit,
        )
        TextButton(onClick = { shot = null; shotPreview = null }) { Text("Şəkli sil") }
    } else {
        OutlinedButton(
            onClick = { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("📷 Ekran şəklini əlavə et") }
        Text(
            "Xətanı göstərən ekranın şəklini çəkin (güc + səs azaltma düyməsi), sonra buradan seçin.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    OutlinedTextField(
        value = contact, onValueChange = { contact = it.take(120) },
        label = { Text("E-poçt (cavab üçün, istəyə bağlı)") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
    )
    Button(
        onClick = {
            sending = true; status = null; failed = false
            scope.launch {
                SupabaseAuth.sendFeedback(kind, message.trim(), contact.trim(), BuildConfig.VERSION_NAME, shot)
                    .onSuccess { message = ""; shot = null; shotPreview = null; status = "Göndərildi. Təşəkkür edirik!" }
                    .onFailure { failed = true; status = it.message }
                sending = false
            }
        },
        enabled = !sending && message.trim().length >= 3,
        modifier = Modifier.fillMaxWidth(),
    ) { Text(if (sending) "Göndərilir…" else "Göndər") }
    status?.let {
        Text(it, style = MaterialTheme.typography.bodySmall, color = if (failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
    }
    if (failed) {
        TextButton(onClick = {
            uri.openUri("mailto:info@cografiya.org?subject=" + Uri.encode(kind) + "&body=" + Uri.encode(message))
        }) { Text("E-poçtla göndər") }
    }
}
