package az.cografiya.ai.logic

/** Ana səhifə bloklarının sırası. İstifadəçi dəyişə bilir; yeni bloklar "progress" blokundan əvvələ əlavə olunur. */
object HomeLayout {
    val DEFAULT = listOf("search", "continue", "tests", "knowledge", "maps", "games", "simulations", "mistakes", "exam", "progress")
    private val WIDE = setOf("search", "continue", "progress")

    fun parse(saved: String?): List<String> {
        val all = DEFAULT + Cfg.homeCustom.map { it.id }
        val kept = saved.orEmpty().split(",").filter { it in all }.distinct()
        val out = kept.toMutableList()
        // Yeni bloklar "gün ardıcıl" (progress) blokundan yuxarıya əlavə olunur ki, o, aşağıda qalsın.
        all.filter { it !in kept }.forEach { id ->
            val p = out.indexOf("progress")
            if (p >= 0) out.add(p, id) else out.add(id)
        }
        return out
    }

    fun move(order: List<String>, id: String, delta: Int): List<String> {
        val from = order.indexOf(id)
        val to = from + delta
        if (from < 0 || to !in order.indices) return order
        return order.toMutableList().apply { removeAt(from); add(to, id) }
    }

    private fun wide(id: String) = id in WIDE || id.startsWith("x-")

    /** Geniş bloklar tək sətirdə, yanaşı plitələr cüt-cüt. */
    fun rows(visible: List<String>): List<List<String>> {
        val out = mutableListOf<MutableList<String>>()
        for (id in visible) {
            val last = out.lastOrNull()
            if (!wide(id) && last != null && last.size == 1 && !wide(last[0])) last.add(id)
            else out.add(mutableListOf(id))
        }
        return out
    }
}
