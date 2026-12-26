package az.cografiya.ai

import az.cografiya.ai.logic.HomeLayout
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeLayoutTest {
    @Test fun emptyGivesDefault() = assertEquals(HomeLayout.DEFAULT, HomeLayout.parse(null))
    @Test fun unknownDroppedMissingAppended() {
        val order = HomeLayout.parse("maps,old,maps")
        assertEquals("maps", order.first())
        assertEquals(HomeLayout.DEFAULT.size, order.size)
    }
    @Test fun moveStaysInBounds() {
        assertEquals(listOf("b", "a"), HomeLayout.move(listOf("a", "b"), "b", -1))
        assertEquals(listOf("a", "b"), HomeLayout.move(listOf("a", "b"), "a", -1))
    }
    @Test fun tilesPairUp() = assertEquals(
        listOf(listOf("search"), listOf("tests", "maps"), listOf("games")),
        HomeLayout.rows(listOf("search", "tests", "maps", "games")),
    )
}
