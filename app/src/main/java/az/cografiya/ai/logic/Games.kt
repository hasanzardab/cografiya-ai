package az.cografiya.ai.logic

/** Tətbiqdəki oyunlar (internetsiz, assets/games qovluğundakı HTML oyunları WebView-da açılır). */
data class GameItem(
    val id: String,
    val title: String,
    val kind: String,
    val count: Int,
    val page: String,
    val key: String,
)

object Games {
    val all: List<GameItem> = listOf(
        GameItem("dag-afrika", "Afrika dağları", "Dağlar", 8, "dag-tapmaca", "afrika"),
        GameItem("dag-antarktida", "Antarktida dağları", "Dağlar", 5, "dag-tapmaca", "antarktida"),
        GameItem("dag-asiya", "Asiya dağları", "Dağlar", 5, "dag-tapmaca", "asiya"),
        GameItem("dag-avropa", "Avropa dağları", "Dağlar", 5, "dag-tapmaca", "avropa"),
        GameItem("dag-avstraliya", "Avstraliya dağları", "Dağlar", 5, "dag-tapmaca", "avstraliya"),
        GameItem("dag-cenubi", "Cənubi Amerika dağları", "Dağlar", 5, "dag-tapmaca", "cenubi"),
        GameItem("dag-simali", "Şimali Amerika dağları", "Dağlar", 5, "dag-tapmaca", "simali"),
    )

    fun byId(id: String): GameItem? = all.firstOrNull { it.id == id }
}
