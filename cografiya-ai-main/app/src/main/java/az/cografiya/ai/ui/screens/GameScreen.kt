package az.cografiya.ai.ui.screens

import android.annotation.SuppressLint
import android.view.HapticFeedbackConstants
import android.view.ViewGroup
import android.util.Log
import android.webkit.ConsoleMessage
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import az.cografiya.ai.BuildConfig
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.viewinterop.AndroidView
import az.cografiya.ai.logic.Games

/** Oyun ekranı: assets/games içindəki HTML oyunu WebView-da (internetsiz) açır. */
@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun GameScreen(gameId: String, onBack: () -> Unit) {
    val game = Games.byId(gameId)
    if (game == null) { LaunchedEffect(Unit) { onBack() }; return }
    val bg = MaterialTheme.colorScheme.surface
    val dark = bg.luminance() < 0.5f
    val bgArgb = bg.toArgb()
    BackHandler { onBack() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(game.title, maxLines = 1, fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Geri") } },
            )
        },
    ) { pad ->
        AndroidView(
            modifier = Modifier.padding(pad).fillMaxSize(),
            factory = { ctx ->
                WebView(ctx).apply {
                    val view = this
                    // WRAP_CONTENT olduqda WebView-da vh/% = 0 çıxır və sual qutusu əzilir
                    layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                    setBackgroundColor(bgArgb)
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    // Xəritələri barmaqla böyütmək üçün (səhifənin öz viewport-u ilə işləyir)
                    settings.setSupportZoom(true)
                    settings.builtInZoomControls = true
                    settings.displayZoomControls = false
                    settings.allowFileAccess = true
                    if (BuildConfig.DEBUG) WebView.setWebContentsDebuggingEnabled(true) // chrome://inspect
                    // Xəta olarsa boş ekran əvəzinə səbəbi göstərir və Logcat-a yazır
                    webChromeClient = object : WebChromeClient() {
                        override fun onConsoleMessage(m: ConsoleMessage): Boolean {
                            Log.w("GameWebView", "${m.message()} (${m.sourceId()}:${m.lineNumber()})")
                            return true
                        }
                    }
                    webViewClient = object : WebViewClient() {
                        override fun onReceivedError(v: WebView, r: WebResourceRequest, e: WebResourceError) {
                            Log.e("GameWebView", "${r.url}: ${e.description}")
                            if (r.isForMainFrame) {
                                v.loadData("<body style='font-family:sans-serif;padding:24px'>Oyun açılmadı: ${e.description}</body>", "text/html", "utf-8")
                            }
                        }
                    }
                    addJavascriptInterface(object {
                        @JavascriptInterface
                        fun buzz(kind: String) {
                            view.post {
                                view.performHapticFeedback(
                                    if (kind == "bad" || kind == "win") HapticFeedbackConstants.LONG_PRESS
                                    else HapticFeedbackConstants.KEYBOARD_TAP,
                                )
                            }
                        }
                    }, "AndroidHaptics")
                    // Səhifə yalnız WebView-un ölçüsü bəlli olandan sonra yüklənir: əks halda vh = 0 çıxır
                    // (çarxda sual pəncərəsi əzilir, rayon xəritəsi görünmür).
                    val url = "file:///android_asset/games/${game.page}.html#k=${game.key}&dark=${if (dark) 1 else 0}"
                    var started = false
                    addOnLayoutChangeListener { v, l, t, r, b, _, _, _, _ ->
                        if (!started && r - l > 0 && b - t > 0) { started = true; (v as WebView).loadUrl(url) }
                    }
                }
            },
        )
    }
}
