package az.cografiya.ai.ui.screens

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.webkit.WebViewAssetLoader
import az.cografiya.ai.AppViewModel
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter

private const val SITE = "https://cografiya.org/"

/** assets/ qovluğu bu sanal ünvanda açılır (WebViewAssetLoader): səhifələr internetsiz, eyni mənşədən (fetch/WebGL işləyir) yüklənir. */
private const val ASSET_HOST = "https://appassets.androidplatform.net/assets/"

private fun fileName(title: String): String =
    title.replace(Regex("[^\\p{L}\\p{N}]+"), "-").trim('-').ifBlank { "xerite" }

/** Xəritəyə baxış: böyütmək/kiçiltmək, yükləmək, paylaşmaq, brauzerdə açmaq. Şəkil xəritələri (src), tətbiqin içindəki OFLAYN xəritələr (local, assets/maps) və saytın onlayn səhifələri (url) dəstəklənir. */
@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun MapViewerScreen(vm: AppViewModel, mapId: String, onBack: () -> Unit) {
    val content by vm.content.collectAsStateWithLifecycle()
    val item = content?.maps?.firstOrNull { it.id == mapId }
    if (item == null) { LaunchedEffect(Unit) { onBack() }; return }
    val ctx = LocalContext.current
    val isImage = item.src != null
    // Oflayn xəritə: tətbiqin içindəki səhifə. Paylaşma/brauzer üçün isə saytın ünvanı saxlanılır.
    val localPage = item.local?.takeIf { it.isNotBlank() }
    val link = item.src ?: (SITE + item.url.orEmpty().trimStart('/'))
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    var web by remember { mutableStateOf<WebView?>(null) }
    var progress by remember { mutableIntStateOf(0) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var imgError by remember { mutableStateOf(false) }

    BackHandler { if (web?.canGoBack() == true) web?.goBack() else onBack() }
    DisposableEffect(Unit) { onDispose { web?.destroy() } }

    fun toast(t: String) = Toast.makeText(ctx, t, Toast.LENGTH_LONG).show()

    fun zoom(factor: Float) {
        if (isImage) {
            scale = (scale * factor).coerceIn(1f, 6f)
            if (scale == 1f) offset = Offset.Zero
        } else if (factor > 1f) web?.zoomIn() else web?.zoomOut()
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

    fun download() {
        val name = fileName(item.title)
        if (isImage) {
            runCatching {
                val ext = item.src!!.substringBefore('?').substringAfterLast('.', "jpg").take(4)
                val req = DownloadManager.Request(Uri.parse(item.src))
                    .setTitle(item.title)
                    .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "$name.$ext")
                (ctx.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).enqueue(req)
                toast("Yükləmə başladı. Yükləmələr qovluğuna düşəcək.")
            }.onFailure { toast("Yükləmək alınmadı.") }
        } else {
            // İnteraktiv səhifə: görünən hissənin şəkli (Şəkillər qovluğuna)
            val w = web
            if (w == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                toast("Bu cihazda səhifəni şəkil kimi yükləmək dəstəklənmir. Paylaş və ya brauzerdə aç düyməsindən istifadə edin.")
                return
            }
            runCatching {
                val bmp = Bitmap.createBitmap(w.width.coerceAtLeast(1), w.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
                w.draw(Canvas(bmp))
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, "$name.png")
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Cografiya.org")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val uri = ctx.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: error("insert")
                ctx.contentResolver.openOutputStream(uri)?.use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                ctx.contentResolver.update(uri, values, null, null)
                toast("Xəritənin görünən hissəsi Şəkillər qovluğuna yükləndi.")
            }.onFailure { toast("Yükləmək alınmadı.") }
        }
    }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { Text(item.title, maxLines = 1, fontWeight = FontWeight.Bold) },
                    navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Geri") } },
                )
                if (!isImage && progress in 1..99) LinearProgressIndicator(progress = { progress / 100f }, modifier = Modifier.fillMaxWidth(), color = BlueA)
            }
        },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    ToolButton(Icons.Filled.Add, "Böyüt") { zoom(1.4f) }
                    ToolButton(Icons.Filled.Remove, "Kiçilt") { zoom(1 / 1.4f) }
                    ToolButton(Icons.Filled.Download, "Yüklə") { download() }
                    ToolButton(Icons.Filled.Share, "Paylaş") { share() }
                    ToolButton(Icons.Filled.OpenInBrowser, "Brauzer") { openBrowser() }
                }
            }
        },
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            if (isImage) {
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
                        model = item.src, contentDescription = item.title, contentScale = ContentScale.Fit,
                        onState = { imgError = it is AsyncImagePainter.State.Error },
                        modifier = Modifier.fillMaxSize().graphicsLayer(scaleX = scale, scaleY = scale, translationX = offset.x, translationY = offset.y),
                    )
                    if (imgError) Text("Şəkil yüklənmədi. İnternet bağlantısını yoxlayın.", color = Color.White)
                }
            } else {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { c ->
                        WebView(c).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.setSupportZoom(true)
                            settings.builtInZoomControls = true
                            settings.displayZoomControls = false
                            settings.useWideViewPort = true
                            settings.loadWithOverviewMode = true
                            if (localPage != null) {
                                val loader = WebViewAssetLoader.Builder()
                                    .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(c))
                                    .build()
                                webViewClient = object : WebViewClient() {
                                    override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? =
                                        loader.shouldInterceptRequest(request.url)
                                }
                            } else {
                                webViewClient = WebViewClient()
                            }
                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) { progress = newProgress }
                            }
                            loadUrl(if (localPage != null) ASSET_HOST + localPage + (if (dark) "#dark" else "") else link)
                            web = this
                        }
                    },
                )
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
        Icon(icon, label, tint = BlueA)
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}
