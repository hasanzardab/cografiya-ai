package az.cografiya.ai.logic

import az.cografiya.ai.data.Fact
import java.time.LocalDate
import java.time.ZoneId

/** Saytdakı daily-fact.js ilə eyni qayda: bugünün tarixinə bağlı fakt varsa o, yoxsa tarixsizlərdən günə görə növbə. Bakı vaxtı. */
object DailyFact {
    private val BAKU = ZoneId.of("Asia/Baku")

    fun today(): LocalDate = LocalDate.now(BAKU)

    fun pick(facts: List<Fact>, day: LocalDate = today()): Fact? {
        if (facts.isEmpty()) return null
        val iso = day.toString()
        val md = "%02d-%02d".format(day.monthValue, day.dayOfMonth)
        facts.firstOrNull { it.date == iso || it.date == md }?.let { return it }
        val rotation = facts.filter { it.date.isBlank() }.ifEmpty { return facts.first() }
        return rotation[(day.toEpochDay() % rotation.size).toInt()]
    }

    private val MONTHS = listOf("yanvar", "fevral", "mart", "aprel", "may", "iyun", "iyul", "avqust", "sentyabr", "oktyabr", "noyabr", "dekabr")
    fun label(day: LocalDate = today()) = "${day.dayOfMonth} ${MONTHS[day.monthValue - 1]}"
}
