package az.cografiya.ai.data

import android.content.Context
import androidx.compose.runtime.mutableIntStateOf
import az.cografiya.ai.BuildConfig
import java.io.File
import java.net.URL
import java.security.MessageDigest
import org.json.JSONObject

/** main budağındakı oyun, simulyasiya və bayram fayllarını avtomatik yükləyir. */
object AssetSync {
    val version = mutableIntStateOf(0)
    private const val REPO = "hasanzardab/cografiya-content"
    private const val ROOT = "app/src/main/assets/"

    private fun dir(c: Context) = File(c.filesDir, "web-${BuildConfig.VERSION_CODE}")

    fun open(c: Context, path: String) =
        File(dir(c), path).takeIf { it.isFile }?.inputStream() ?: c.assets.open(path)

    /** Yüklənmiş fayl varsa onun ünvanı, yoxsa APK-dakı. */
    fun resolve(c: Context, src: String): String {
        val f = File(dir(c), src.removePrefix("file:///android_asset/"))
        return if (src.startsWith("file:///android_asset/") && f.isFile) android.net.Uri.fromFile(f).toString() else src
    }

    fun simulations(c: Context) = pages(c, "simulations")

    /** games/yeni qovluğuna atılan hər .html siyahıda yeni oyun kimi görünür. */
    fun newGames(c: Context) = pages(c, "games/yeni").map { (name, title) ->
        az.cografiya.ai.logic.GameItem("yeni-$name", title, "Yeni oyunlar", 0, "yeni/${android.net.Uri.encode(name)}", "")
    }

    private fun pages(c: Context, folder: String): List<Pair<String, String>> {
        val names = c.assets.list(folder).orEmpty().toList() + File(dir(c), folder).list().orEmpty()
        return names.filter { it.endsWith(".html") }.distinct().sorted().map { n ->
            val html = runCatching { open(c, "$folder/$n").bufferedReader().use { it.readText() } }.getOrDefault("")
            val title = Regex("<title>(.*?)</title>", RegexOption.IGNORE_CASE).find(html)?.groupValues?.get(1)?.trim()
            n.removeSuffix(".html") to (title?.ifEmpty { null } ?: n.removeSuffix(".html"))
        }
    }

    private fun fetch(url: String) = URL(url).openConnection().apply { connectTimeout = 8000; readTimeout = 20000 }
        .getInputStream().use { it.readBytes() }

    private fun sha(b: ByteArray) = MessageDigest.getInstance("SHA-1")
        .digest("blob ${b.size}\u0000".toByteArray() + b).joinToString("") { "%02x".format(it) }

    /** Bloklayan çağırışdır: yalnız Dispatchers.IO-da. */
    @Synchronized
    fun sync(c: Context): Boolean {
        val json = JSONObject(String(fetch("https://api.github.com/repos/$REPO/git/trees/main?recursive=1")))
        check(!json.optBoolean("truncated")) { "truncated" }
        val tree = json.getJSONArray("tree")
        var changed = false
        val remote = mutableSetOf<String>()
        for (i in 0 until tree.length()) {
            val e = tree.getJSONObject(i)
            val full = e.getString("path")
            if (e.getString("type") != "blob" || !full.startsWith(ROOT)) continue
            val p = full.removePrefix(ROOT)
            if (!p.startsWith("games/") && !p.startsWith("simulations/") && !p.startsWith("maps/") && p != "holidays.json" && p != "config.json") continue
            remote += p
            val old = runCatching { open(c, p).use { it.readBytes() } }.getOrNull()
            if (old != null && sha(old) == e.getString("sha")) continue
            val encoded = full.split('/').joinToString("/") { java.net.URLEncoder.encode(it, "UTF-8").replace("+", "%20") }
            val bytes = fetch("https://raw.githubusercontent.com/$REPO/main/$encoded")
            val dst = File(dir(c), p).apply { parentFile?.mkdirs() }
            val tmp = File(dst.path + ".tmp").apply { writeBytes(bytes) }
            check(tmp.renameTo(dst)) { "rename: $p" }
            changed = true
        }
        for (folder in listOf("simulations", "games/yeni")) {
            File(dir(c), folder).listFiles().orEmpty().filter { "$folder/${it.name}" !in remote }.forEach { if (it.delete()) changed = true }
        }
        if (changed) version.intValue++
        return changed
    }
}
