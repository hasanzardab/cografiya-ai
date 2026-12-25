package az.cografiya.ai.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class NewsItem(val id: String, val group: String, val title: String, val date: String, val url: String)

/** Saytdakı zənglə (js/notify.js) eyni mənbələr: data JSON faylları və admin panelindən əlavə edilənlər. */
object News {
    var items by mutableStateOf<List<NewsItem>>(emptyList())
        private set

    private const val SITE = "https://cografiya.org/"
    private const val KEY = "sb_publishable_GLEkQjz6m-XjYBF4u6lySA_feJMRsU8"
    private const val API = "https://rhdfijmephdocxksfsix.supabase.co/rest/v1/site_content" +
        "?kind=in.(exam,article,lesson)&published=eq.true&select=kind,id,data,created_at&order=created_at.desc&limit=30"

    private fun get(url: String, key: String? = null): String? = runCatching {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 6000
        c.readTimeout = 6000
        if (key != null) { c.setRequestProperty("apikey", key); c.setRequestProperty("Authorization", "Bearer $key") }
        if (c.responseCode == 200) c.inputStream.bufferedReader().use { it.readText() } else null
    }.getOrNull()

    private fun JSONArray.objects() = (0 until length()).mapNotNull { optJSONObject(it) }
    private fun file(name: String): List<JSONObject> =
        runCatching { JSONObject(get("${SITE}data/$name.json")!!).getJSONArray("items").objects() }.getOrDefault(emptyList())

    private fun item(kind: String, o: JSONObject, id: String = "", date: String = ""): NewsItem {
        val key = id.ifBlank { o.optString("id").ifBlank { o.optString("youtube").ifBlank { o.optString("title") } } }
        val (group, path) = when (kind) {
            "exam" -> "📝 Testlər" to "quizzes.html"
            "game" -> "🎮 Oyunlar" to o.optString("url", "oyunlar.html")
            "article" -> "📚 Məqalə və dərslər" to "articles.html"
            else -> "📚 Məqalə və dərslər" to "articles.html#dersler"
        }
        return NewsItem("$kind:$key", group, o.optString("title"), date.ifBlank { o.optString("date") }.take(10), SITE + path)
    }

    /** İnternet yoxdursa əvvəlki siyahı qalır. */
    suspend fun refresh() {
        val list = withContext(Dispatchers.IO) {
            val admin = runCatching { JSONArray(get(API, KEY)!!).objects() }.getOrDefault(emptyList())
            fun mine(kind: String) = admin.filter { it.optString("kind") == kind }.mapNotNull { r ->
                r.optJSONObject("data")?.let { item(kind, it, r.optString("id"), it.optString("date").ifBlank { r.optString("created_at") }) }
            }
            fun top(l: List<NewsItem>) = l.filter { it.title.isNotBlank() }.distinctBy { it.id }.take(4)
            top(mine("exam") + file("tests").map { item("exam", it) }) +
                top(file("games").asReversed().map { item("game", it) }) +
                top((mine("article") + mine("lesson") + file("articles").map { item("article", it) } +
                    file("lessons").map { item("lesson", it) }).sortedByDescending { it.date })
        }
        if (list.isNotEmpty()) items = list
    }
}
