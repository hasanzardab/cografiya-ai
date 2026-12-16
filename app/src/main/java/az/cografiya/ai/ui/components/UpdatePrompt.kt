package az.cografiya.ai.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import az.cografiya.ai.BuildConfig
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

private data class AppUpdate(val code: Int, val notes: String, val url: String)

private const val RELEASES_API = "https://api.github.com/repos/hasanzardab/cografiya-ai/releases/latest"

/** GitHub Releases-dən ən son versiyanı oxuyur. Şəbəkə xətası olarsa səssizcə keçir. */
private suspend fun fetchUpdate(current: Int): AppUpdate? = withContext(Dispatchers.IO) {
    try {
        val c = URL(RELEASES_API).openConnection() as HttpURLConnection
        c.connectTimeout = 6000
        c.readTimeout = 6000
        c.setRequestProperty("Accept", "application/vnd.github+json")
        if (c.responseCode != 200) return@withContext null
        val j = JSONObject(c.inputStream.bufferedReader().use { it.readText() })
        val code = j.getString("tag_name").substringAfterLast('-').toIntOrNull() ?: return@withContext null
        if (code <= current) return@withContext null
        val assets = j.getJSONArray("assets")
        var apk: String? = null
        for (i in 0 until assets.length()) {
            val a = assets.getJSONObject(i)
            if (a.getString("name").endsWith(".apk")) { apk = a.getString("browser_download_url"); break }
        }
        AppUpdate(code, j.optString("body"), apk ?: j.getString("html_url"))
    } catch (e: Exception) {
        null
    }
}

@Composable
fun UpdatePrompt() {
    val ctx = LocalContext.current
    var update by remember { mutableStateOf<AppUpdate?>(null) }
    var dismissed by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { update = fetchUpdate(BuildConfig.VERSION_CODE) }
    val u = update
    if (u != null && !dismissed) {
        AlertDialog(
            onDismissRequest = { dismissed = true },
            title = { Text("Yeni versiya mövcuddur") },
            text = { Text(if (u.notes.isBlank()) "Tətbiqin yeni versiyasını yükləyin." else u.notes.trim()) },
            confirmButton = {
                TextButton(onClick = {
                    ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(u.url)))
                    dismissed = true
                }) { Text("Yenilə") }
            },
            dismissButton = { TextButton(onClick = { dismissed = true }) { Text("Sonra") } },
        )
    }
}
