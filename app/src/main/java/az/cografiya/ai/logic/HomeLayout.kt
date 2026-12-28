package az.cografiya.ai.logic

/** Ana səhifə bloklarının sırası. İstifadəçi dəyişə bilir; yeni bloklar "progress" blokundan əvvələ əlavə olunur. */
object HomeLayout {
    val DEFAULT = listOf("search", "continue", "tests", "knowledge", "maps", "games", "simulations", "mistakes", "exam", "progress")
    private val WIDE = setOf("search", "continue", "progress")

    fun parse(saved: String?): List<String> {
        val kept = saved.orEmpty().split(",").filter { it in DEFAULT }.distinct()
        val out = kept.toMutableList()
        // Yeni bloklar "gün ardıcıl" (progress) blokundan yuxarıya əlavə olunur ki, o, aşağıda qalsın.
        DEFAULT.filter { it !in kept }.forEach { id ->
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

    /** Geniş bloklar tək sətirdə, yanaşı plitələr cüt-cüt. */
    fun rows(visible: List<String>): List<List<String>> {
        val out = mutableListOf<MutableList<String>>()
        for (id in visible) {
            val last = out.lastOrNull()
            if (id !in WIDE && last != null && last.size == 1 && last[0] !in WIDE) last.add(id)
            else out.add(mutableListOf(id))
        }
        return out
    }
}
