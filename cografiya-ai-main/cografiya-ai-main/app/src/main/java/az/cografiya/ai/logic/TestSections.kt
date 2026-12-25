package az.cografiya.ai.logic

import az.cografiya.ai.data.TestDef

/** Testlər ekranındakı bölmələr: 6–11-ci siniflər, ümumiləşdirici testlər, MİQ. */
data class TestSection(val key: String, val title: String, val emoji: String, val hint: String, val byType: Boolean)

object TestSections {
    const val GENERAL = "umumi"
    const val MIQ = "miq"

    /** Sinif bölmələrində filtr kimi göstərilən test növləri (sıra əhəmiyyətlidir). */
    val TYPES = listOf("KSQ", "BSQ", "DQ")

    val ALL: List<TestSection> =
        (6..11).map { TestSection("g$it", gradeTitle(it), "🎒", "KSQ · BSQ · DQ", true) } +
            TestSection(GENERAL, "Ümumiləşdirici testlər", "🧩", "Mövzu üzrə ümumiləşdirici testlər", false) +
            TestSection(MIQ, "MİQ", "🎓", "Müəllimlərin işə qəbulu üzrə sınaq", false)

    fun gradeTitle(g: Int) = when (g) {
        6 -> "6-cı sinif"; 7 -> "7-ci sinif"; 8 -> "8-ci sinif"; 9 -> "9-cu sinif"
        10 -> "10-cu sinif"; 11 -> "11-ci sinif"; else -> "$g-ci sinif"
    }

    fun byKey(key: String): TestSection? = ALL.firstOrNull { it.key == key }

    /** Test hansı bölməyə aiddir. */
    fun sectionKeyOf(t: TestDef): String = when {
        t.kind == "MİQ" -> MIQ
        t.grade.trim() in (6..11).map { it.toString() } -> "g${t.grade.trim()}"
        else -> GENERAL
    }

    fun testsIn(all: List<TestDef>, key: String): List<TestDef> = all.filter { sectionKeyOf(it) == key }
}
