package az.cografiya.ai

import az.cografiya.ai.data.Question
import az.cografiya.ai.logic.DailyQuestion
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class DailyQuestionTest {
    private val qs = (1..5).map { Question(id = "q$it", text = "Sual $it", options = listOf("a", "b"), answer = 0) }
    private val day = LocalDate.of(2026, 12, 22)

    @Test fun sameDaySameQuestion() = assertEquals(DailyQuestion.pick(qs, day), DailyQuestion.pick(qs, day))
    @Test fun nextDayDiffers() = assertNotEquals(DailyQuestion.pick(qs, day), DailyQuestion.pick(qs, day.plusDays(1)))
    @Test fun emptyIsNull() = assertNull(DailyQuestion.pick(emptyList(), day))
}
