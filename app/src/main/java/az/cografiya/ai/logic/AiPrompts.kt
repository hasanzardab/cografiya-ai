package az.cografiya.ai.logic

import az.cografiya.ai.data.Question
import az.cografiya.ai.data.Topic

/** Server hər mesajı 1200 simvola kəsir: kontekst + sual həmişə bu limitə sığdırılır. */
object AiPrompts {
    const val LIMIT = 1150

    fun compose(context: String?, question: String): String {
        val q = Txt.clip(question.trim(), 500)
        if (context.isNullOrBlank()) return q
        val room = (LIMIT - q.length - 2).coerceAtLeast(0)
        return Txt.clip(context.trim(), room) + "\n\n" + q
    }

    fun questionContext(q: Question, chosen: Int?, revealed: Boolean): String = buildString {
        append("[Test sualı] ").append(Txt.stripMarkdown(q.text)).append('\n')
        q.options.forEachIndexed { i, o -> append(Txt.optionLabel(i)).append(") ").append(o).append('\n') }
        if (chosen != null && chosen >= 0) append("[Şagirdin seçimi] ").append(Txt.optionLabel(chosen)).append('\n')
        if (revealed) append("[Düzgün cavab] ").append(Txt.optionLabel(q.answer)).append('\n')
    }

    fun explainRequest(q: Question, chosen: Int?): String {
        val right = q.options.getOrNull(q.answer).orEmpty()
        return if (chosen != null && chosen >= 0 && chosen != q.answer)
            "Niyə düzgün cavab \"$right\"-dir və mənim seçdiyim variant niyə yanlışdır? Qısa izah et."
        else "Niyə düzgün cavab \"$right\"-dir? Qısa izah et və yadda saxlamaq üçün qayda ver."
    }

    fun topicContext(t: Topic): String = buildString {
        append("[Mövzu] ").append(t.title).append('\n')
        if (t.summary.isNotBlank()) append(t.summary).append('\n')
        t.blocks.firstOrNull { it.type == "p" }?.text?.let { append(Txt.stripMarkdown(it)) }
    }
}
