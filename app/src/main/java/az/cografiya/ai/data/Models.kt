package az.cografiya.ai.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

val AppJson = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
    encodeDefaults = true
}

// ---------- Test bazası (assets/tests.json) ----------
@Serializable
data class TestsFile(val version: Int = 1, val tests: List<TestDef> = emptyList())

@Serializable
data class TestDef(
    val id: String,
    val kind: String,              // "MİQ" | "KSQ" | "BSQ" | "DQ" | "Mövzu"
    val code: String = "",
    val title: String,
    val level: String = "Orta",    // "Asan" | "Orta" | "Peşəkar"
    val desc: String = "",
    val passScore: Int = 0,        // keçid üçün tələb olunan bal
    val timeSec: Int = 0,          // 0 = limitsiz
    val questions: List<Question> = emptyList(),
    val grade: String = "",        // "6".."11"; boşdursa sinifə bağlı deyil (ümumiləşdirici / MİQ)
    val author: String = "",       // testin müəllifi (varsa göstərilir)
)

@Serializable
data class Question(
    val id: String,
    val text: String,
    val options: List<String>,
    val answer: Int,
    val explanation: String? = null,
    val topic: String = "umumi",   // kateqoriya id-si (knowledge.json categories)
    val figure: Figure? = null,    // sxem / xəritə
    val points: Int = 1,          // sualın bal çəkisi
)

@Serializable
data class Figure(val type: String = "image", val src: String, val caption: String? = null)

// ---------- Məlumat bazası (assets/knowledge.json) ----------
@Serializable
data class KnowledgeFile(
    val version: Int = 1,
    val categories: List<Category> = emptyList(),
    val topics: List<Topic> = emptyList(),
)

@Serializable
data class Category(val id: String, val title: String)

@Serializable
data class Topic(
    val id: String,
    val title: String,
    val section: String = "",
    val category: String = "umumi",
    val grade: String = "",
    val readMin: Int = 5,
    val summary: String = "",
    val blocks: List<Block> = emptyList(),
    val group: String = "",        // Məlumat bölməsindəki qrup açarı (logic/KnowledgeGroups.kt); boşdursa "Materiklər və regionlar"
)

/** type: h | p | list | term | table | image */
@Serializable
data class Block(
    val type: String,
    val text: String? = null,
    val items: List<String>? = null,
    val headers: List<String>? = null,
    val rows: List<List<String>>? = null,
    val src: String? = null,
    val alt: String? = null,
    val caption: String? = null,
    val term: String? = null,
    val definition: String? = null,
)

// ---------- İstifadəçi vəziyyəti ----------
@Serializable
data class AnswerRecord(val questionId: String, val topic: String, val chosen: Int, val correct: Boolean, val points: Int = 1)

@Serializable
data class TestResult(
    val id: String,
    val testId: String?,
    val title: String,
    val timestamp: Long,
    val total: Int,
    val correct: Int,
    val durationSec: Int,
    val answers: List<AnswerRecord>,
    val earnedPoints: Int = 0,
    val maxPoints: Int = 0,
) {
    // Köhnə saxlanmış nəticələrdə bal sahələri olmadığından düzgün cavab sayına geri dön.
    val effectiveEarnedPoints: Int get() = if (maxPoints > 0) earnedPoints else correct
    val effectiveMaxPoints: Int get() = if (maxPoints > 0) maxPoints else total
    val percent: Int get() = if (effectiveMaxPoints == 0) 0 else Math.round(effectiveEarnedPoints * 100f / effectiveMaxPoints)
}

@Serializable
data class MistakeEntry(
    val questionId: String,
    val count: Int = 1,
    val lastWrong: Long = 0L,
    val mastered: Boolean = false,
)

/** Köhnə versiyada saxlanmış "KSQ" və "BSQ" hədəfləri indi "Qəbul" sayılır. */
fun goalOf(saved: String) = if (saved == "KSQ" || saved == "BSQ") "Qəbul" else saved

@Serializable
data class UserState(
    val goal: String = "MİQ",
    val results: List<TestResult> = emptyList(),
    val mistakes: List<MistakeEntry> = emptyList(),
    val activeDays: List<String> = emptyList(),      // ISO tarixlər (yyyy-MM-dd)
    val readProgress: Map<String, Float> = emptyMap(),
    val fontScale: Float = 1f,
    val entered: Boolean = false,                    // giriş ekranı keçilib (qonaq və ya «məni xatırla»)
    val username: String = "",
    val email: String = "",                          // Supabase hesabı (boşdursa qonaq)
    val refreshToken: String = "",
    val darkMode: Boolean? = null,                   // null = sistem
    val lastTopicId: String = "",                    // «Davam et» kartı üçün son oxunan mövzu
    val onboardingDone: Boolean = false,             // ilk açılış tanıtımı keçilib
)

// ---------- Xəritələr (assets/maps.json, cografiya.org ilə eyni format) ----------
/**
 * url = saytın interaktiv xəritə səhifəsi (nisbi; paylaşma/brauzerdə açma üçün);
 * src = birbaşa şəkil ünvanı (varsa baxış/yükləmə/paylaşma şəkil üzərindən işləyir);
 * local = tətbiqin içindəki oflayn səhifə (assets/ altında, məs. "maps/xerite-vulkanlar.html"); varsa internetsiz açılır.
 */
@Serializable
data class MapItem(
    val id: String,
    val title: String,
    val description: String = "",
    val tag: String = "",
    val url: String? = null,
    val src: String? = null,
    val local: String? = null,
    val icon: String = "",
)

@Serializable
data class MapsFile(val items: List<MapItem> = emptyList())

// ---------- Günün faktı (assets/facts.json, cografiya.org ilə eyni siyahı) ----------
@Serializable
data class Fact(val id: String = "", val tag: String = "", val text: String, val date: String = "")

@Serializable
data class FactsFile(val items: List<Fact> = emptyList())

/** Yüklənmiş məzmun + sürətli axtarış indeksləri. */
class Content(val tests: List<TestDef>, val categories: List<Category>, val topics: List<Topic>, val facts: List<Fact> = emptyList(), val maps: List<MapItem> = emptyList()) {
    val questionIndex: Map<String, Question> = tests.flatMap { it.questions }.associateBy { it.id }
    val allQuestions: List<Question> = tests.flatMap { it.questions }
    val topicById: Map<String, Topic> = topics.associateBy { it.id }
    private val catTitles: Map<String, String> = categories.associate { it.id to it.title }
    fun categoryTitle(id: String): String = catTitles[id] ?: "Ümumi"
    fun testOf(q: Question): TestDef? = tests.firstOrNull { t -> t.questions.any { it.id == q.id } }
}
