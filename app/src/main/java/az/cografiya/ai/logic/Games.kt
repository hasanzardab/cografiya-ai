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
    val emoji: String get() = if (page == "duzenlik-tapmaca") "🌾" else "⛰️"
    val unit: String get() = if (page == "duzenlik-tapmaca") "obyekt" else "zirvə"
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

    /** Dağlar tapmacası, onun alt hissəsində düzənliklər tapmacası. */
    val all: List<GameItem> = mountains + plains

    val kinds: List<String> = listOf("Dağlar", "Düzənliklər")

    /** Ana səhifə üçün qısa seçmə: hər növdən bir neçə kart (qalanı "Hamısı"nda). */
    val featured: List<GameItem> = mountains.take(3) + plains.take(3)

    fun byId(id: String): GameItem? = all.firstOrNull { it.id == id }
}
