package az.cografiya.ai.logic

import az.cografiya.ai.data.TestDef

/** Testlər ekranındakı bölmələr: 6–11-ci siniflər, ümumiləşdirici testlər, MİQ (sertifikasiya daxil). */
data class TestSection(val key: String, val title: String, val emoji: String, val hint: String, val byType: Boolean)

object TestSections {
    const val GENERAL = "umumi"
    const val MIQ = "miq"

    /** Sinif bölmələrində filtr kimi göstərilən test növləri (sıra əhəmiyyətlidir). */
    val TYPES = listOf("KSQ", "BSQ", "DQ")

    val ALL: List<TestSection> get() = BASE.map { it.copy(title = Cfg.titles[it.key] ?: it.title) }

    private val BASE: List<TestSection> =
        (6..11).map { TestSection("g$it", gradeTitle(it), "🎒", "KSQ · BSQ · DQ", true) } +
            TestSection(GENERAL, "Ümumiləşdirici testlər", "🧩", "Mövzu üzrə ümumiləşdirici testlər", false) +
            TestSection(MIQ, "MİQ", "🎓", "İşə qəbul və sertifikasiya üzrə sınaqlar", false)

    fun gradeTitle(g: Int) = when (g) {
        6 -> "6-cı sinif"; 7 -> "7-ci sinif"; 8 -> "8-ci sinif"; 9 -> "9-cu sinif"
        10 -> "10-cu sinif"; 11 -> "11-ci sinif"; else -> "$g-ci sinif"
    }

    fun byKey(key: String): TestSection? = ALL.firstOrNull { it.key == key }

    /** Test hansı bölməyə aiddir. */
    fun sectionKeyOf(t: TestDef): String = when {
        t.kind == "MİQ" || t.kind == "Sertifikasiya" -> MIQ
        t.grade.trim() in (6..11).map { it.toString() } -> "g${t.grade.trim()}"
        else -> GENERAL
    }

    /** Səviyyə filtrində göstərilmə sırası. */
    val LEVELS = listOf("Asan", "Orta", "Çətin", "Qarışıq", "Peşəkar")

    /** Sinif bölmələrində testlər nömrəyə (KSQ 1, 2…), sonra səviyyəyə görə sıralanır. */
    fun testsIn(all: List<TestDef>, key: String): List<TestDef> {
        val list = all.filter { sectionKeyOf(it) == key }
        if (!key.startsWith("g")) return list
        return list.sortedWith(compareBy<TestDef>({ numberOf(it) }, { LEVELS.indexOf(it.level) }))
    }

    private fun numberOf(t: TestDef): Int = Regex("\\d+").find(t.code)?.value?.toIntOrNull() ?: 0

    fun levelsIn(tests: List<TestDef>): List<String> = LEVELS.filter { l -> tests.any { it.level == l } }
}
