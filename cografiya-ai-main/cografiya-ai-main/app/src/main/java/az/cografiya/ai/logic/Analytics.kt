package az.cografiya.ai.logic

import az.cografiya.ai.data.TestResult
import java.time.LocalDate

object Analytics {
    data class TopicStat(val topic: String, val correct: Int, val total: Int) {
        val accuracy: Float get() = if (total == 0) 0f else correct.toFloat() / total
    }

    /** Ardıcıl məşq günlərinin sayı. Bu gün hələ məşq edilməyibsə, dünənə qədərki seriya qorunur. */
    fun streak(days: Collection<String>, today: LocalDate): Int {
        val set = days.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }.toSet()
        var cursor = if (today in set) today else today.minusDays(1)
        var n = 0
        while (cursor in set) { n++; cursor = cursor.minusDays(1) }
        return n
    }

    fun addDay(days: List<String>, today: LocalDate, keep: Int = 120): List<String> =
        (days + today.toString()).distinct().sorted().takeLast(keep)

    fun topicStats(results: List<TestResult>): List<TopicStat> =
        results.flatMap { it.answers }
            .groupBy { it.topic }
            .map { (topic, list) -> TopicStat(topic, list.count { it.correct }, list.size) }
            .sortedBy { it.accuracy }

    /** Ən zəif mövzu: ən azı [minAnswers] cavabı olan və dəqiqliyi ən aşağı olan. */
    fun weakest(stats: List<TopicStat>, minAnswers: Int = 3): TopicStat? =
        stats.filter { it.total >= minAnswers && it.accuracy < 1f }
            .sortedWith(compareBy<TopicStat> { it.accuracy }.thenByDescending { it.total })
            .firstOrNull()

    fun averagePercent(results: List<TestResult>): Int =
        if (results.isEmpty()) 0 else results.sumOf { it.percent } / results.size

    fun totalAnswered(results: List<TestResult>): Int = results.sumOf { it.total }
}
