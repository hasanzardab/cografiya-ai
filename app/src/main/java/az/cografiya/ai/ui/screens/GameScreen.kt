package az.cografiya.ai.ui.screens

import android.annotation.SuppressLint
import android.view.HapticFeedbackConstants
import android.webkit.JavascriptInterface
import android.webkit.WebView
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
    val bg = MaterialTheme.colorScheme.background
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
                    setBackgroundColor(bgArgb)
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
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
                    loadUrl("file:///android_asset/games/${game.page}.html#k=${game.key}&dark=${if (dark) 1 else 0}")
                }
            },
        )
    }
}
