package az.cografiya.ai.data

import az.cografiya.ai.BuildConfig
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class AppUpdate(val code: Int, val notes: String, val url: String)

private const val RELEASES_API = "https://api.github.com/repos/hasanzardab/cografiya-content/releases/latest"

/** GitHub Releases-dən ən son versiyanı oxuyur (həm dialoq, həm bildiriş üçün). Şəbəkə xətası olarsa null qaytarır. */
suspend fun fetchUpdate(current: Int): AppUpdate? = withContext(Dispatchers.IO) {
    if (!BuildConfig.SELF_UPDATE) return@withContext null // Play versiyasında GitHub yeniləməsi yoxdur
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
