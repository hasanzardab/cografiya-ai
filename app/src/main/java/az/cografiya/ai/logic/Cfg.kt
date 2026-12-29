package az.cografiya.ai.logic

/** Admin paneldəki config.json. Boşdursa tətbiqin ilkin ayarları işləyir. */
object Cfg {
    var titles = emptyMap<String, String>()
    var publish = emptyMap<String, String>()
    var homeOrder = emptyList<String>()
    var homeHidden = emptyList<String>()
    var gameHidden = emptyList<String>()
    var gameOrder = emptyList<String>()
    var gameTitles = emptyMap<String, String>()
    var noticeId = ""
    var noticeTitle = ""
    var noticeText = ""

    /** publish: tarix (İİİİ-AA-GG) və ya "gizli" (hər tarixdən böyük sayılır). */
    fun visible(testId: String, today: String = DailyFact.today().toString()) = (publish[testId] ?: "") <= today

    fun load(raw: String) {
        val o = runCatching { org.json.JSONObject(raw) }.getOrDefault(org.json.JSONObject())
        fun map(j: org.json.JSONObject?) = j?.keys()?.asSequence()?.associateWith { j.optString(it) }.orEmpty()
        fun list(j: org.json.JSONArray?) = (0 until (j?.length() ?: 0)).map { j!!.optString(it) }
        val h = o.optJSONObject("home"); val g = o.optJSONObject("games"); val n = o.optJSONObject("announcement")
        titles = map(o.optJSONObject("titles")); publish = map(o.optJSONObject("publish"))
        homeOrder = list(h?.optJSONArray("order")); homeHidden = list(h?.optJSONArray("hidden"))
        gameHidden = list(g?.optJSONArray("hidden")); gameOrder = list(g?.optJSONArray("order")); gameTitles = map(g?.optJSONObject("titles"))
        noticeId = n?.optString("id").orEmpty(); noticeTitle = n?.optString("title").orEmpty(); noticeText = n?.optString("text").orEmpty()
    }
}
