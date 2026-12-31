package az.cografiya.ai.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.DialogProperties
import az.cografiya.ai.BuildConfig
import az.cografiya.ai.logic.Cfg

private const val APK_URL = "https://github.com/hasanzardab/cografiya-content/releases/latest/download/cografiya.org.apk"

/** config.json-dakı minimum versiyadan köhnə tətbiqdə bağlanmayan pəncərə göstərir. */
@Composable
fun ForceUpdate() {
    val ctx = LocalContext.current
    val min = if (BuildConfig.SELF_UPDATE) Cfg.minApk.intValue else Cfg.minPlay.intValue
    if (BuildConfig.VERSION_CODE >= min) return
    val url = if (BuildConfig.SELF_UPDATE) APK_URL
        else "https://play.google.com/store/apps/details?id=${ctx.packageName}"
    AlertDialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        title = { Text("Yeniləmə tələb olunur") },
        text = { Text("Davam etmək üçün tətbiqi yeniləyin.") },
        confirmButton = {
            TextButton(onClick = {
                runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
            }) { Text("Yenilə") }
        },
    )
}
