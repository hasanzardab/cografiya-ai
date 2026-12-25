package az.cografiya.ai.data

import android.content.Context
import androidx.compose.runtime.*
import az.cografiya.ai.BuildConfig
import az.cografiya.ai.logic.DailyFact
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.*
import org.json.JSONArray
import org.json.JSONObject

data class ChatMsg(val mine: Boolean, val text: String, val sources: List<Pair<String, String>> = emptyList(),
    val related: List<String> = emptyList(), val error: Boolean = false, val reported: Boolean = false)

/** Saytdakı «Coğrafiya AI» ilə eyni Supabase funksiyası; API açarı tətbiqdə saxlanmır. */
object Chat {
    const val LIMIT = 20
    private const val URL_AI = "https://rhdfijmephdocxksfsix.supabase.co/functions/v1/cografiya-ai"
    private const val KEY = "sb_publishable_GLEkQjz6m-XjYBF4u6lySA_feJMRsU8"
    private val scope = MainScope()

    val messages = mutableStateListOf<ChatMsg>()
    var sending by mutableStateOf(false)
        private set
    var enabled by mutableStateOf(true)
        private set
    var used by mutableIntStateOf(0)
        private set

    private fun p(c: Context) = c.getSharedPreferences("cg_chat", Context.MODE_PRIVATE)
    fun load(c: Context) {
        enabled = p(c).getBoolean("on", true)
        used = if (p(c).getString("day", "") == DailyFact.today().toString()) p(c).getInt("used", 0) else 0
    }
    fun enable(c: Context, v: Boolean) { enabled = v; p(c).edit().putBoolean("on", v).apply() }
    private fun count(c: Context, delta: Int) {
        used = (used + delta).coerceAtLeast(0)
        p(c).edit().putString("day", DailyFact.today().toString()).putInt("used", used).apply()
    }

    fun send(c: Context, question: String) {
        val app = c.applicationContext
        load(app)
        val q = question.trim()
        if (q.isEmpty() || sending || used >= LIMIT) return
        messages.add(ChatMsg(true, q))
        val history = JSONArray()
        messages.filter { !it.error }.takeLast(6).forEach {
            history.put(JSONObject().put("role", if (it.mine) "user" else "assistant").put("content", it.text))
        }
        messages.add(ChatMsg(false, ""))
        val i = messages.lastIndex
        sending = true
        count(app, 1)
        scope.launch {
            val error = withContext(Dispatchers.IO) { stream(history, i) }
            if (error != null) {
                val partial = messages[i].text
                messages[i] = messages[i].copy(text = if (partial.isBlank()) error else "$partial\n\n$error", error = true)
                if (partial.isBlank()) count(app, -1)
            }
            sending = false
        }
    }

    /** Cavabı hissə-hissə oxuyur; xəta olarsa mətnini qaytarır. */
    private suspend fun stream(history: JSONArray, i: Int): String? = try {
        val con = URL(URL_AI).openConnection() as HttpURLConnection
        con.requestMethod = "POST"
        con.doOutput = true
        con.connectTimeout = 10000
        con.readTimeout = 30000
        con.setRequestProperty("Content-Type", "application/json")
        con.setRequestProperty("apikey", KEY)
        con.outputStream.use { it.write(JSONObject().put("messages", history).put("stream", true).toString().toByteArray()) }
        if (con.responseCode !in 200..299) {
            val body = con.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
            runCatching { JSONObject(body).getString("error") }.getOrDefault("AI cavab vermədi. Bir az sonra yenə cəhd edin.")
        } else {
            var error: String? = null
            var done = false
            con.inputStream.bufferedReader().use { reader ->
                while (true) {
                    val line = reader.readLine() ?: break
                    if (!line.startsWith("data:")) continue
                    val j = JSONObject(line.substring(5).trim())
                    when (j.optString("t")) {
                        "d" -> withContext(Dispatchers.Main) { messages[i] = messages[i].copy(text = messages[i].text + j.optString("x")) }
                        "meta" -> {
                            val s = j.optJSONArray("sources") ?: JSONArray()
                            val r = j.optJSONArray("related") ?: JSONArray()
                            withContext(Dispatchers.Main) {
                                messages[i] = messages[i].copy(
                                    sources = (0 until s.length()).map { s.getJSONObject(it).let { o -> o.optString("title") to o.optString("url") } },
                                    related = (0 until r.length()).map { r.getString(it) },
                                )
                            }
                        }
                        "done" -> done = true
                        "err" -> error = j.optString("x")
                    }
                }
            }
            error ?: if (done) null else "Cavab yarımçıq qaldı. Yenidən cəhd edin."
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        "İnternet bağlantısını yoxlayın."
    }

    /** Google Play tələbi: süni intellekt cavabından şikayət. «Bildir» cədvəlinə yazılır. */
    fun report(i: Int) {
        val answer = messages.getOrNull(i) ?: return
        val question = messages.getOrNull(i - 1)?.text.orEmpty()
        messages[i] = answer.copy(reported = true)
        scope.launch {
            SupabaseAuth.sendFeedback("Çat şikayəti", "Sual: ${question.take(500)}\nCavab: ${answer.text}".take(2000), "", BuildConfig.VERSION_NAME)
                .onFailure { if (i < messages.size) messages[i] = messages[i].copy(reported = false) }
        }
    }
}
