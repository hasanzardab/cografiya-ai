package az.cografiya.ai.logic

object Txt {
    /** "**qalın**" işarələrini parçalara ayırır: (mətn, qalındır?) */
    fun splitBold(s: String): List<Pair<String, Boolean>> {
        val out = ArrayList<Pair<String, Boolean>>()
        val parts = s.split("**")
        parts.forEachIndexed { i, p -> if (p.isNotEmpty()) out.add(p to (i % 2 == 1)) }
        return if (out.isEmpty()) listOf("" to false) else out
    }

    fun stripMarkdown(s: String): String = s.replace("**", "").replace(Regex("^#+\\s*", RegexOption.MULTILINE), "")

    fun clip(s: String, max: Int): String = if (s.length <= max) s else s.take(max - 1).trimEnd() + "…"

    fun optionLabel(i: Int): String = "ABCDEFGH".getOrNull(i)?.toString() ?: "${i + 1}"
}
