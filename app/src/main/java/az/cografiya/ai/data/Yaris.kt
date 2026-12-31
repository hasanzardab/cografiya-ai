package az.cografiya.ai.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*
import java.net.HttpURLConnection
import java.net.URL

/** Saytdakı "Yarışlar" ilə eyni Supabase funksiyaları (supabase/yaris.sql). */
object YarisApi {
    private val ERRORS = mapOf(
        "AUTH" to "Hesaba daxil olun.", "NOTFOUND" to "Belə yarış tapılmadı.", "STARTED" to "Yarış artıq başlayıb.",
        "TAKEN" to "Bu ad artıq tutulub.", "NICK" to "Ad çox uzundur.", "SCHOOL" to "Məktəbi seçin.", "SCHOOLS" to "Ən azı 2 məktəb yazın.",
        "FULL" to "Yarış doludur.", "TITLE" to "Yarışın adını yazın.", "QUESTIONS" to "Sualları yoxlayın.",
        "LIMIT" to "Yarış limiti dolub.", "EMPTY" to "Hələ heç kim qoşulmayıb.", "TEAMS" to "Əvvəl komandaları yaradın.", "CLOSED" to "Yarış bitib.",
    )

    private suspend fun http(path: String, body: JsonObject?, token: String?): Pair<Int, String> = withContext(Dispatchers.IO) {
        val c = URL(SupabaseAuth.URL_BASE + path).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 10_000
            c.readTimeout = 20_000
            c.setRequestProperty("apikey", SupabaseAuth.ANON_KEY)
            if (token != null) c.setRequestProperty("Authorization", "Bearer $token")
            if (body != null) {
                c.requestMethod = "POST"
                c.doOutput = true
                c.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                c.outputStream.use { it.write(body.toString().toByteArray()) }
            }
            val code = c.responseCode
            code to ((if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty())
        } finally { c.disconnect() }
    }

    private fun checked(r: Pair<Int, String>): JsonElement {
        val json = if (r.second.isBlank()) JsonNull else Json.parseToJsonElement(r.second)
        if (r.first !in 200..299) {
            val key = (json as? JsonObject)?.get("message")?.jsonPrimitive?.contentOrNull
            error(ERRORS[key] ?: "Xəta baş verdi. Yenidən cəhd edin.")
        }
        return json
    }

    suspend fun rpc(name: String, token: String? = null, args: JsonObjectBuilder.() -> Unit = {}): JsonElement =
        checked(http("/rest/v1/rpc/$name", buildJsonObject(args), token))

    /** Saytın oxuduğu cədvəl (quizzes.html, «nəticələrim»). user_id-ni server özü yazır. */
    suspend fun saveExamResult(token: String, examId: String, correct: Int, total: Int, passed: Boolean, timeUsed: Int) {
        checked(http("/rest/v1/exam_results", buildJsonObject {
            put("exam_id", examId); put("correct", correct); put("total", total)
            put("passed", passed); put("time_used", timeUsed)
        }, token))
    }

    /** Admin paneldən dərc olunan imtahanlar: başlıq → suallar. */
    suspend fun siteExams(): List<Pair<String, JsonArray>> = runCatching {
        checked(http("/rest/v1/site_content?select=data&kind=eq.exam&published=eq.true", null, null)).jsonArray.mapNotNull {
            val d = it.jsonObject["data"]!!.jsonObject
            val q = d["questions"] as? JsonArray ?: return@mapNotNull null
            (d["title"]?.jsonPrimitive?.content ?: "İmtahan") to q
        }
    }.getOrDefault(emptyList())

    suspend fun refresh(refreshToken: String): Pair<String, String>? = runCatching {
        val o = checked(http("/auth/v1/token?grant_type=refresh_token", buildJsonObject { put("refresh_token", refreshToken) }, null)).jsonObject
        o["access_token"]!!.jsonPrimitive.content to o["refresh_token"]!!.jsonPrimitive.content
    }.getOrNull()
}
