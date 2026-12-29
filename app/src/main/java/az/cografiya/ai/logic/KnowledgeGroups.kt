package az.cografiya.ai.logic

import az.cografiya.ai.data.Topic

/** Məlumat bölməsinin qrupları (sıra istifadəçinin verdiyi ardıcıllıqdır; nömrələr ekranda göstərilmir). */
data class KnowledgeGroup(val key: String, val title: String, val emoji: String)

object KnowledgeGroups {
    /** Heç bir qrupa uyğun gəlməyən mövzular (məs. Avropa, Avrasiya) buraya düşür. */
    const val OTHER = "diger"

    val ALL: List<KnowledgeGroup> get() = BASE.map { it.copy(title = Cfg.titles[it.key] ?: it.title) }

    private val BASE: List<KnowledgeGroup> = listOf(
        KnowledgeGroup("cografi-bilikler", "Coğrafi biliklərin inkişafı", "📜"),
        KnowledgeGroup("cografi-unvanlar", "Coğrafi ünvanlar", "🧭"),
        KnowledgeGroup("kainat", "Kainat və günəş sisteminin yaranması", "🌌"),
        KnowledgeGroup("litosfer", "Litosfer, yerin daxili quruluşu", "🌋"),
        KnowledgeGroup("atmosfer", "Atmosfer", "🌤️"),
        KnowledgeGroup("hidrosfer", "Hidrosfer, dünya okeanının öyrənilməsi", "🌊"),
        KnowledgeGroup("biosfer", "Biosfer, coğrafi təbəqə", "🌿"),
        KnowledgeGroup("sivilizasiya", "Sivilizasiya", "🏛️"),
        KnowledgeGroup("ehali-artimi", "Əhali artımı", "👥"),
        KnowledgeGroup("istehsal", "İstehsal amilləri və istehsalın təşkili", "🏭"),
        KnowledgeGroup("az-inzibati", "Azərbaycanın inzibati ərazi quruluşu və əhalisi", "📍"),
        KnowledgeGroup("turk-dunyasi", "Türk dünyasının coğrafiyası", "🌍"),
        KnowledgeGroup("tullantilar", "Tullantılar və onlardan istifadə", "♻️"),
        KnowledgeGroup(OTHER, "Materiklər və regionlar", "🗂️"),
    )

    fun byKey(key: String): KnowledgeGroup? = ALL.firstOrNull { it.key == key }

    fun keyOf(t: Topic): String = if (ALL.any { it.key == t.group }) t.group else OTHER

    fun topicsIn(all: List<Topic>, key: String): List<Topic> = all.filter { keyOf(it) == key }
}
