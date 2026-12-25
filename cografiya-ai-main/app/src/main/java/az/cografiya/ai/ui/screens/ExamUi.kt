package az.cografiya.ai.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.foundation.LocalIndication
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer

/** Basılanda yığılan rəngli böyük düymə; altında nə işə yaradığı yazılır. */
@Composable
internal fun ActionTile(emoji: String, title: String, hint: String, colors: List<Color>, modifier: Modifier, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.94f else 1f, label = "press")
    Column(
        modifier.scale(scale).clip(RoundedCornerShape(20.dp)).background(Brush.linearGradient(colors))
            .clickable(interactionSource = source, indication = LocalIndication.current, onClick = onClick).padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(emoji, fontSize = 34.sp)
        Text(title, color = Color.White, fontWeight = FontWeight.ExtraBold)
        Text(hint, color = Color.White, fontSize = 12.sp, textAlign = TextAlign.Center)
    }
}

/** Qalereyadan seçilən şəkli kiçildib mətnə (data URI) çevirir. */
internal fun encodeImage(context: Context, uri: Uri): String? = runCatching {
    fun open() = context.contentResolver.openInputStream(uri)!!
    val size = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    open().use { BitmapFactory.decodeStream(it, null, size) }
    var sample = 1
    while (maxOf(size.outWidth, size.outHeight) / sample > 640) sample *= 2
    val bitmap = open().use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) }!!
    val out = ByteArrayOutputStream()
    bitmap.compress(Bitmap.CompressFormat.JPEG, 65, out)
    "data:image/jpeg;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
}.getOrNull()

/** Profil şəkli: mərkəzdən kvadrat kəsilir, saytdakı limitə (3200 simvol) sığana qədər kiçildilir. */
internal fun encodeAvatar(context: Context, uri: Uri): String? = runCatching {
    val data = encodeImage(context, uri)!!.substringAfter(',')
    val bytes = Base64.decode(data, Base64.DEFAULT)
    val src = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    val side = minOf(src.width, src.height)
    val square = Bitmap.createBitmap(src, (src.width - side) / 2, (src.height - side) / 2, side, side)
    listOf(96, 80, 64, 48).asSequence().flatMap { size ->
        val small = Bitmap.createScaledBitmap(square, size, size, true)
        sequenceOf(75, 60, 45, 30).map { quality ->
            val out = ByteArrayOutputStream()
            small.compress(Bitmap.CompressFormat.JPEG, quality, out)
            "data:image/jpeg;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        }
    }.first { it.length <= 3200 }
}.getOrNull()

/** Coil üçün sualın şəkli: data URI, tam ünvan və ya saytdakı nisbi yol. */
internal fun imageModel(img: String): Any = when {
    img.startsWith("data:") -> ByteBuffer.wrap(Base64.decode(img.substringAfter(','), Base64.DEFAULT))
    img.startsWith("https://") -> img
    else -> "https://cografiya.org/$img"
}
