package az.cografiya.ai.logic

import az.cografiya.ai.data.Topic
import java.util.Locale

/** İnternet/AI əlçatmaz olduqda məlumat bazasından sadə axtarışla cavab (oflayn rejim). */
class LocalAi(private val topics: List<Topic>) {
    data class Answer(val text: String, val topicId: String?)

    private val az = Locale.forLanguageTag("az")

    private data class Para(val topic: Topic, val text: String, val lower: String)

    private val paras: List<Para> by lazy {
        topics.flatMap { t ->
            t.blocks.mapNotNull { b ->
                val raw = when (b.type) {
                    "p" -> b.text
                    "term" -> if (b.term != null && b.definition != null) "${b.term} — ${b.definition}" else null
                    "list" -> b.items?.joinToString("\n") { "• $it" }
                    else -> null
                }?.let(Txt::stripMarkdown)
                raw?.takeIf { it.length > 30 }?.let { Para(t, it, it.lowercase(az)) }
            }
        }
    }

    fun tokens(query: String): List<String> =
        query.lowercase(az).split(Regex("[^\\p{L}\\p{N}]+"))
            .filter { it.length >= 3 }
            .map { it.take(5) }             // Azərbaycan dili şəkilçilidir: 5 hərflik kök kifayət edir
            .distinct()

    private fun scored(query: String): List<Pair<Para, Int>> {
        val tk = tokens(query)
        if (tk.isEmpty()) return emptyList()
        return paras.map { p ->
            val titleLower = p.topic.title.lowercase(az)
            val s = tk.sumOf { t -> (if (p.lower.contains(t)) 1 else 0) + (if (titleLower.contains(t)) 2 else 0) }
            p to s
        }.filter { it.second > 0 }.sortedByDescending { it.second }
    }

    fun bestTopicId(query: String): String? = scored(query).firstOrNull()?.first?.topic?.id

    fun answer(query: String, hintTopicId: String? = null): Answer {
        val hits = scored(query).let { all ->
            val preferred = all.filter { it.first.topic.id == hintTopicId }
            (if (preferred.isNotEmpty()) preferred else all).take(2)
        }
        if (hits.isEmpty()) {
            return Answer("Oflayn rejimdə bu sual üzrə məlumat bazasında uyğun material tapılmadı. İnternetə qoşulub yenidən cəhd edin.", null)
        }
        val text = buildString {
            append("**Oflayn rejim** — məlumat bazasından tapılan material:\n\n")
            hits.forEach { (p, _) -> append("**").append(p.topic.title).append("**\n").append(Txt.clip(p.text, 600)).append("\n\n") }
        }.trim()
        return Answer(text, hits.first().first.topic.id)
    }
}
