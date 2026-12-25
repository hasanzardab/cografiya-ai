package az.cografiya.ai.logic

import az.cografiya.ai.data.Question
import java.time.LocalDate

object DailyQuestion {
    /** Gün ərzində eyni, ertəsi gün fərqli sual. Şəkilli suallar ana ekrana sığmadığı üçün seçilmir. */
    fun pick(questions: List<Question>, day: LocalDate): Question? {
        val pool = questions.filter { it.figure == null && it.options.size in 2..5 && it.answer in it.options.indices && it.text.length <= 220 }
        if (pool.isEmpty()) return null
        return pool[Math.floorMod(day.toEpochDay() * 31, pool.size.toLong()).toInt()]
    }
}
