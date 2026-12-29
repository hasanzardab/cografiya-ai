package az.cografiya.ai.ui.screens

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.cografiya.ai.AppViewModel
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter
import coil.request.ImageRequest
import coil.size.Size

private const val SITE = "https://cografiya.org/"

private fun fileName(title: String): String =
    title.replace(Regex("[^\\p{L}\\p{N}]+"), "-").trim('-').ifBlank { "xerite" }

/** Xəritə şəklinə baxış (assets/maps): böyütmək/kiçiltmək, yükləmək, paylaşmaq, saytda açmaq. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapViewerScreen(vm: AppViewModel, mapId: String, onBack: () -> Unit) {
    val content by vm.content.collectAsStateWithLifecycle()
    val item = content?.maps?.firstOrNull { it.id == mapId }
    if (item == null) { LaunchedEffect(Unit) { onBack() }; return }
    val ctx = LocalContext.current
    val src = item.src.orEmpty()
    val link = SITE + "xeriteler"

    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var imgError by remember { mutableStateOf(false) }

    BackHandler { onBack() }

    fun toast(t: String) {
        android.os.Handler(android.os.Looper.getMainLooper()).post { Toast.makeText(ctx, t, Toast.LENGTH_LONG).show() }
    }

    fun zoom(factor: Float) {
        scale = (scale * factor).coerceIn(1f, 6f)
        if (scale == 1f) offset = Offset.Zero
    }

    fun share() {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, item.title)
            putExtra(Intent.EXTRA_TEXT, "${item.title}\n$link")
        }
        ctx.startActivity(Intent.createChooser(send, "Paylaş"))
    }

    fun openBrowser() {
        runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link))) }
    }

    /** Xəritə şəkli tətbiqin içindədir (assets): Şəkillər/Cografiya.org qovluğuna kopyalanır. */
    fun download() {
        val name = fileName(item.title)
        val assetPath = src.removePrefix("file:///android_asset/")
        val ext = src.substringAfterLast('.').lowercase().takeIf { it == "png" || it == "webp" } ?: "jpg"
        kotlin.concurrent.thread {
        runCatching {
            val resolver = ctx.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "$name.$ext")
                put(MediaStore.Images.Media.MIME_TYPE, if (ext == "jpg") "image/jpeg" else "image/$ext")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Cografiya.org")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: error("insert")
            (if (!src.startsWith("file:///android_asset/")) java.net.URL(src).openStream() else ctx.assets.open(assetPath)).use { input -> resolver.openOutputStream(uri)?.use { out -> input.copyTo(out) } }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            toast("Xəritə Şəkillər qovluğuna yükləndi.")
        }.onFailure { toast("Yükləmək alınmadı.") }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(item.title, maxLines = 1, fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Geri") } },
            )
        },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    ToolButton(Icons.Filled.Add, "Böyüt") { zoom(1.4f) }
                    ToolButton(Icons.Filled.Remove, "Kiçilt") { zoom(1 / 1.4f) }
                    ToolButton(Icons.Filled.Download, "Yüklə") { download() }
                    ToolButton(Icons.Filled.Share, "Paylaş") { share() }
                    ToolButton(Icons.Filled.OpenInBrowser, "Saytda aç") { openBrowser() }
                }
            }
        },
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            val state = rememberTransformableState { z, pan, _ ->
                scale = (scale * z).coerceIn(1f, 6f)
                offset = if (scale == 1f) Offset.Zero else offset + pan
            }
            Box(
                Modifier.fillMaxSize().background(Color.Black).transformable(state)
                    .pointerInput(Unit) { detectTapGestures(onDoubleTap = { if (scale > 1f) { scale = 1f; offset = Offset.Zero } else scale = 2.5f }) },
                contentAlignment = Alignment.Center,
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(ctx)
                        .data(src)
                        .size(Size.ORIGINAL)
                        .crossfade(200)
                        .memoryCachePolicy(coil.request.CachePolicy.ENABLED)
                        .diskCachePolicy(coil.request.CachePolicy.ENABLED)
                        .build(),
                    contentDescription = item.title, contentScale = ContentScale.Fit,
                    onState = { imgError = it is AsyncImagePainter.State.Error },
                    modifier = Modifier.fillMaxSize().graphicsLayer(scaleX = scale, scaleY = scale, translationX = offset.x, translationY = offset.y),
                )
                if (imgError) Text("Xəritə açılmadı.", color = Color.White)
            }
        }
    }
}

@Composable
private fun ToolButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(
        Modifier.clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, label, tint = AccentA)
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}
