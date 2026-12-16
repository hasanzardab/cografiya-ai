package az.cografiya.ai

import az.cografiya.ai.data.AnswerRecord
import az.cografiya.ai.data.AppJson
import az.cografiya.ai.data.Block
import az.cografiya.ai.data.KnowledgeFile
import az.cografiya.ai.data.MapsFile
import az.cografiya.ai.data.MistakeEntry
import az.cografiya.ai.data.Question
import az.cografiya.ai.data.TestDef
import az.cografiya.ai.data.TestResult
import az.cografiya.ai.data.TestsFile
import az.cografiya.ai.data.Topic
import az.cografiya.ai.logic.Analytics
import az.cografiya.ai.logic.TestEngine
import az.cografiya.ai.logic.Txt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate
import kotlin.random.Random

private fun q(id: String, topic: String = "xerite", answer: Int = 1) =
    Question(id, "Sual $id", listOf("A1", "B1", "C1", "D1"), answer, topic = topic)

class AnalyticsTest {
    private val today = LocalDate.of(2026, 12, 13)

    @Test fun streakCountsConsecutiveDays() {
        val days = listOf("2026-12-13", "2026-12-12", "2026-12-11", "2026-12-09")
        assertEquals(3, Analytics.streak(days, today))
    }

    @Test fun streakSurvivesUntilEndOfToday() {
        assertEquals(2, Analytics.streak(listOf("2026-12-12", "2026-12-11"), today))
    }

    @Test fun streakBreaksAfterGap() {
        assertEquals(0, Analytics.streak(listOf("2026-12-10"), today))
    }

    @Test fun addDayIsIdempotent() {
        val once = Analytics.addDay(emptyList(), today)
        assertEquals(once, Analytics.addDay(once, today))
    }

    private fun result(vararg a: Pair<String, Boolean>) = TestResult(
        "r", "t", "T", 0L, a.size, a.count { it.second }, 10,
        a.mapIndexed { i, p -> AnswerRecord("q$i", p.first, 0, p.second) },
    )

    @Test fun weakestPicksLowestAccuracyWithEnoughAnswers() {
        val r = result("litosfer" to true, "litosfer" to true, "litosfer" to true,
            "xerite" to false, "xerite" to false, "xerite" to true,
            "kosmos" to false)
        val weak = Analytics.weakest(Analytics.topicStats(listOf(r)))
        assertEquals("xerite", weak?.topic)       // kosmos-da cəmi 1 cavab var -> nəzərə alınmır
    }

    @Test fun weakestIsNullWithoutData() {
        assertNull(Analytics.weakest(emptyList()))
    }
}

class TestEngineTest {
    @Test fun buildResultScoresAndMarksUnanswered() {
        val qs = listOf(q("a"), q("b"), q("c"))
        val r = TestEngine.buildResult("r1", "t", "Test", qs, mapOf(0 to 1, 1 to 0), 0L, 65_000L)
        assertEquals(3, r.total)
        assertEquals(1, r.correct)
        assertEquals(33, r.percent)
        assertEquals(65, r.durationSec)
        assertEquals(TestEngine.UNANSWERED, r.answers[2].chosen)
        assertFalse(r.answers[2].correct)
    }

    @Test fun mistakesAreAddedAndLaterMastered() {
        val wrong = listOf(AnswerRecord("a", "x", 0, false))
        val first = TestEngine.applyMistakes(emptyList(), wrong, 10L)
        assertEquals(1, first.single().count)
        val again = TestEngine.applyMistakes(first, wrong, 20L)
        assertEquals(2, again.single().count)
        val fixed = TestEngine.applyMistakes(again, listOf(AnswerRecord("a", "x", 1, true)), 30L)
        assertTrue(fixed.single().mastered)
    }

    @Test fun masteredMistakeReturnsWhenWrongAgain() {
        val old = listOf(MistakeEntry("a", 1, 1L, mastered = true))
        val now = TestEngine.applyMistakes(old, listOf(AnswerRecord("a", "x", 0, false)), 5L)
        assertFalse(now.single().mastered)
    }

    @Test fun categoryQuizFillsFromOtherCategories() {
        val all = listOf(q("1", "a"), q("2", "a"), q("3", "b"), q("4", "b"), q("5", "b"))
        val picked = TestEngine.forCategory(all, "a", 4, Random(1))
        assertEquals(4, picked.size)
        assertEquals(2, picked.count { it.topic == "a" })
        assertEquals(4, picked.map { it.id }.distinct().size)
    }

    @Test fun timeLimitRules() {
        val t = TestDef("t", "BSQ", "BSQ", "T", questions = listOf(q("a")), timeSec = 900)
        assertEquals(0, TestEngine.timeLimit(t, 1, false))
        assertEquals(900, TestEngine.timeLimit(t, 1, true))
        assertEquals(600, TestEngine.timeLimit(null, 10, true))
    }

    @Test fun passRule() {
        val t = TestDef("t", "BSQ", "BSQ", "T", passScore = 2, questions = listOf(q("a"), q("b"), q("c")))
        val r = TestEngine.buildResult("r", "t", "T", t.questions, mapOf(0 to 1, 1 to 1), 0, 1000)
        assertTrue(TestEngine.isPassed(t, r))
    }
}

class TextAndPromptTest {
    @Test fun splitBold() {
        assertEquals(listOf("a " to false, "b" to true, " c" to false), Txt.splitBold("a **b** c"))
    }
}

/** assets/tests.json və knowledge.json tamlığı (CI-da bazanın sınmasının qarşısını alır). */
class AssetsTest {
    private fun read(name: String) = File("src/main/assets/$name").readText(Charsets.UTF_8)

    @Test fun testsAreWellFormed() {
        val tests = AppJson.decodeFromString<TestsFile>(read("tests.json")).tests
        assertTrue(tests.isNotEmpty())
        val ids = tests.flatMap { it.questions }.map { it.id }
        assertEquals("Sual id-ləri təkrarlanmamalıdır", ids.size, ids.distinct().size)
        tests.flatMap { it.questions }.forEach { qu ->
            assertTrue("${qu.id}: variant sayı", qu.options.size >= 2)
            assertTrue("${qu.id}: düzgün cavab indeksi", qu.answer in qu.options.indices)
        }
    }

    @Test fun categoriesAreConsistent() {
        val kb = AppJson.decodeFromString<KnowledgeFile>(read("knowledge.json"))
        val tests = AppJson.decodeFromString<TestsFile>(read("tests.json")).tests
        val cats = kb.categories.map { it.id }.toSet()
        assertNotNull(kb.topics.firstOrNull())
        kb.topics.forEach { assertTrue("${it.id}: kateqoriya ${it.category}", it.category in cats) }
        tests.flatMap { it.questions }.forEach { assertTrue("${it.id}: mövzu ${it.topic}", it.topic in cats) }
        assertEquals(kb.topics.size, kb.topics.map { it.id }.distinct().size)
    }

    /** Oflayn xəritələr: assets/maps qovluğundakı html faylları mövcuddur, istinad etdiyi yerli fayllar yerindədir, xarici ünvan yoxdur. */
    @Test fun offlineMapsAreSelfContained() {
        val maps = AppJson.decodeFromString<MapsFile>(read("maps.json")).items
        assertTrue(maps.isNotEmpty())
        assertEquals("Xəritə id-ləri təkrarlanmamalıdır", maps.size, maps.map { it.id }.distinct().size)
        val root = File("src/main/assets")
        val ref = Regex("""(?:src|href)=["']([^"'#]+)["']|fetch\(['"]([^'"]+)['"]\)|["'](img/[\w./-]+)["']""")
        maps.forEach { m ->
            val local = m.local ?: return@forEach
            val page = File(root, local)
            assertTrue("${m.id}: $local tapılmadı", page.isFile)
            val html = page.readText(Charsets.UTF_8)
            val stripped = html.replace("http://www.w3.org/2000/svg", "")
            assertFalse("${m.id}: xarici ünvan var (internetsiz işləməz)", Regex("""https?://""").containsMatchIn(stripped))
            ref.findAll(html).forEach { r ->
                val rel = r.groupValues.drop(1).first { it.isNotBlank() }
                if (rel.endsWith(".html") || rel.startsWith("data:") || rel.startsWith("javascript:")) return@forEach
                assertTrue("${m.id}: $rel tapılmadı", File(page.parentFile, rel).isFile)
            }
        }
    }
}
