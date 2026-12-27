package az.cografiya.ai.logic

import az.cografiya.ai.data.AnswerRecord
import az.cografiya.ai.data.MistakeEntry
import az.cografiya.ai.data.Question
import az.cografiya.ai.data.TestDef
import az.cografiya.ai.data.TestResult
import kotlin.random.Random

object TestEngine {
    const val UNANSWERED = -1

    fun filterTests(tests: List<TestDef>, level: String?): List<TestDef> =
        if (level == null) tests else tests.filter { it.level.equals(level, ignoreCase = true) }

    fun pickQuick(pool: List<Question>, count: Int, rnd: Random = Random): List<Question> =
        pool.shuffled(rnd).take(count)

    /** Variantların göstərilmə sırası (orijinal indekslər). Cavablar həmişə orijinal indekslə saxlanır. */
    fun optionOrder(q: Question, rnd: Random = Random): List<Int> = q.options.indices.shuffled(rnd)

    /** Vaxtın qalığı (saniyə) başlanğıc anından hesablanır: ekran fırlananda taymer sıfırlanmır. */
    fun secondsLeft(timeSec: Int, startedAt: Long, now: Long): Int =
        (timeSec - (now - startedAt) / 1000).toInt().coerceIn(0, timeSec)

    /** Kateqoriya üzrə mini-test; sual çatmırsa digər kateqoriyalardan tamamlanır. */
    fun forCategory(all: List<Question>, category: String, count: Int, rnd: Random = Random): List<Question> {
        val own = all.filter { it.topic == category }.shuffled(rnd)
        if (own.size >= count) return own.take(count)
        val rest = all.filter { it.topic != category }.shuffled(rnd)
        return (own + rest).take(count)
    }

    fun timeLimit(test: TestDef?, questionCount: Int, timed: Boolean): Int =
        if (!timed) 0 else (test?.timeSec?.takeIf { it > 0 } ?: questionCount * 60)

    fun buildResult(
        id: String, testId: String?, title: String, questions: List<Question>,
        chosen: Map<Int, Int>, startedAt: Long, now: Long,
    ): TestResult {
        val answers = questions.mapIndexed { i, q ->
            val c = chosen[i] ?: UNANSWERED
            AnswerRecord(q.id, q.topic, c, c == q.answer, q.points.coerceAtLeast(1))
        }
        return TestResult(
            id = id, testId = testId, title = title, timestamp = now,
            total = questions.size, correct = answers.count { it.correct },
            durationSec = ((now - startedAt) / 1000).toInt().coerceAtLeast(0), answers = answers,
            earnedPoints = answers.filter { it.correct }.sumOf { it.points },
            maxPoints = answers.sumOf { it.points },
        )
    }

    /** Səhv dəftərini yeniləyir: səhv -> say artır; sonradan düzgün cavab -> "mənimsənilib". */
    fun applyMistakes(old: List<MistakeEntry>, answers: List<AnswerRecord>, now: Long): List<MistakeEntry> {
        val map = old.associateBy { it.questionId }.toMutableMap()
        for (a in answers) {
            val e = map[a.questionId]
            if (!a.correct) {
                map[a.questionId] = MistakeEntry(a.questionId, (e?.count ?: 0) + 1, now, mastered = false)
            } else if (e != null && !e.mastered) {
                map[a.questionId] = e.copy(mastered = true)
            }
        }
        return map.values.toList()
    }

    fun isPassed(test: TestDef?, result: TestResult): Boolean =
        if (test == null || test.passScore <= 0) result.percent >= 50 else result.effectiveEarnedPoints >= test.passScore
}
