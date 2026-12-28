package com.estebancoloradogonzalez.tension.domain.rules

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The time the executant sets (HU-57, CA-57.01). */
class CustomCardioTimeRuleTest {

    /** QA-01. */
    @Test
    fun `given each value of the story, when validating it, then only 5 to 60 in steps of 5 pass`() {
        // Given
        val expected = mapOf(
            0 to false,
            5 to true,
            25 to true,
            27 to false,
            60 to true,
            65 to false,
        )

        // When
        val actual = expected.keys.associateWith(CustomCardioTimeRule::isValid)

        // Then
        assertEquals(expected, actual)
    }

    /** QA-01. */
    @Test
    fun `given the bottom, when going up to the top, then it visits the twelve values`() {
        // Given
        val bottom = CustomCardioTimeRule.MIN_MINUTES

        // When
        val visited = generateSequence(bottom, CustomCardioTimeRule::increase).toList()

        // Then
        assertEquals((5..60 step 5).toList(), visited)
        assertEquals(visited.reversed(), generateSequence(60, CustomCardioTimeRule::decrease).toList())
    }

    @Test
    fun `given each end, when going further, then there is no value`() {
        // When
        val below = CustomCardioTimeRule.decrease(5)
        val above = CustomCardioTimeRule.increase(60)

        // Then
        assertNull(below)
        assertNull(above)
    }
}
