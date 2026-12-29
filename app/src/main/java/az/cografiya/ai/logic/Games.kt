package az.cografiya.ai.logic

/** Tətbiqdəki oyunlar (internetsiz, assets/games qovluğundakı HTML oyunları WebView-da açılır). */
data class GameItem(
    val id: String,
    val title: String,
    val kind: String,
    val count: Int,
    val page: String,
    val key: String,
) {
    val emoji: String get() = when {
        page == "duzenlik-tapmaca" -> "🏜️"
        page == "dag-tapmaca" -> "⛰️"
        page == "oyun-carx" -> "🎡"
        page.startsWith("oyun-milyoncu") -> "💰"
        page == "oyun-lovhe" -> "🎁"
        else -> "🗺️"
    }
    val meta: String get() = when {
        page == "duzenlik-tapmaca" -> "$count obyekt · internetsiz"
        page == "dag-tapmaca" -> "$count zirvə · internetsiz"
        page.startsWith("oyun-milyoncu") || page == "oyun-lovhe" -> "$count sual · internetsiz"
        else -> "internetsiz"
    }
}

object Games {
    private fun dag(k: String, t: String, n: Int) = GameItem("dag-$k", "$t dağları", "Dağlar", n, "dag-tapmaca", k)
    private fun duz(k: String, t: String, n: Int) = GameItem("duzenlik-$k", "$t düzənlikləri", "Düzənliklər", n, "duzenlik-tapmaca", k)

    val mountains: List<GameItem> = listOf(
        dag("afrika", "Afrika", 8), dag("antarktida", "Antarktida", 5), dag("asiya", "Asiya", 5),
        dag("avropa", "Avropa", 5), dag("avstraliya", "Avstraliya", 5),
        dag("cenubi", "Cənubi Amerika", 5), dag("simali", "Şimali Amerika", 5),
    )

    val plains: List<GameItem> = listOf(
        duz("afrika", "Afrika", 7), duz("antarktida", "Antarktida", 1), duz("asiya", "Asiya", 16),
        duz("avropa", "Avropa", 6), duz("avstraliya", "Avstraliya", 7),
        duz("cenubi", "Cənubi Amerika", 5), duz("simali", "Şimali Amerika", 5),
    )

    private fun site(page: String, title: String, kind: String, count: Int = 0) =
        GameItem(page, title, kind, count, page, "")

    private fun map(k: String, title: String) = site("oyun-tapmaca-$k", title, "Xəritə tapmacaları")

    /** Saytdakı oyunlar (tools/build_offline_games.py ilə yaradılır). */
    val siteGames: List<GameItem> = listOf(
        site("oyun-milyoncu", "Coğrafiya Milyonçusu", "Quiz oyunları", 15),
        site("oyun-milyoncu2", "Milyonçu 2: Atmosfer", "Quiz oyunları", 15),
        site("oyun-carx", "Test çarxı", "Təsadüfi"),
        site("oyun-lovhe", "Sual lövhəsi", "Quiz oyunları", 21),
        map("azerbaycan", "Azərbaycan rayonları"),
        map("avropa", "Avropa ölkələri"), map("asiya", "Asiya ölkələri"), map("afrika", "Afrika ölkələri"),
        map("amerika", "Amerika ölkələri"), map("simali-amerika", "Şimali Amerika ölkələri"),
        map("cenubi-amerika", "Cənubi Amerika ölkələri"),
    )

    val all: List<GameItem> get() = arrange(siteGames + mountains + plains)

    private fun arrange(list: List<GameItem>) = list.filter { it.id !in Cfg.gameHidden }
        .map { it.copy(title = Cfg.gameTitles[it.id] ?: it.title) }
        .sortedBy { Cfg.gameOrder.indexOf(it.id).let { i -> if (i < 0) Int.MAX_VALUE else i } }

    val kinds: List<String> = listOf("Xəritə tapmacaları", "Quiz oyunları", "Təsadüfi", "Dağlar", "Düzənliklər", "Yeni oyunlar")

    /** Ana səhifə üçün qısa seçmə: hər növdən bir neçə kart (qalanı "Hamısı"nda). */
    val featured: List<GameItem> get() = arrange(siteGames + mountains.take(2) + plains.take(2))

    fun byId(id: String): GameItem? = all.firstOrNull { it.id == id }
}
