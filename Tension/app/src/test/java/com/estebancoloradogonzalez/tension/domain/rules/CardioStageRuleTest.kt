package com.estebancoloradogonzalez.tension.domain.rules

import com.estebancoloradogonzalez.tension.domain.model.AdaptationProgress
import com.estebancoloradogonzalez.tension.domain.model.CardioStage
import com.estebancoloradogonzalez.tension.domain.model.CardioTimes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** CA-56.01, CA-56.02, CA-56.04 (QA-01, QA-02, QA-05, QA-06). */
class CardioStageRuleTest {

    @Test
    fun `given each count, when resolving the stage, then it changes at the sixth and the tenth`() {
        // Given
        val expected = mapOf(
            0 to CardioStage.ADAPTATION,
            5 to CardioStage.ADAPTATION,
            6 to CardioStage.FULL_PACE,
            9 to CardioStage.FULL_PACE,
            10 to CardioStage.FULL_PACE_WITH_INTERVALS,
            50 to CardioStage.FULL_PACE_WITH_INTERVALS,
        )

        // When
        val actual = expected.keys.associateWith { CardioStageRule.stageOf(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `given a routine that waits for the full pace, when resolving its time, then the adaptation has none`() {
        // Given
        val waiting = CardioTimes(adaptationSeconds = null, fullPaceSeconds = 900)
        val expected = mapOf(
            CardioStage.ADAPTATION to null,
            CardioStage.FULL_PACE to 900,
            CardioStage.FULL_PACE_WITH_INTERVALS to 900,
        )

        // When
        val times = CardioStage.entries.associateWith { CardioStageRule.plannedSeconds(it, waiting) }

        // Then
        assertEquals(expected, times)
    }

    /** CA-57.02, CA-57.03 (QA-02, QA-03). */
    @Test
    fun `given a custom time, when going through the stages, then it never changes`() {
        // Given
        val customs = listOf(3_600, 600)

        // When
        val times = customs.map { custom ->
            CardioStage.entries.map { CardioStageRule.plannedSeconds(it, CardioTimes(null, 900, custom)) }.toSet()
        }

        // Then
        assertEquals(customs.map { setOf(it) }, times)
    }

    /** CA-57.09 (QA-10). */
    @Test
    fun `given the intervals unlocked, when the time is custom, then they are not offered`() {
        // Given
        val automatic = CardioTimes(adaptationSeconds = 900, fullPaceSeconds = 1_200)
        val custom = automatic.copy(customSeconds = 3_600)
        val stage = CardioStage.FULL_PACE_WITH_INTERVALS

        // When
        val offers = listOf(automatic, custom).map { CardioStageRule.offersIntervals(stage, true, it) }

        // Then
        assertEquals(listOf(true, false), offers)
    }

    /** CA-57.04, CA-57.05 (QA-04, QA-05). */
    @Test
    fun `given each origin of the time, when asking to go back, then only a custom one of the plan can`() {
        // Given
        val expected = mapOf(
            CardioTimes(adaptationSeconds = 900, fullPaceSeconds = 1_200) to false,
            CardioTimes(adaptationSeconds = 900, fullPaceSeconds = 1_200, customSeconds = 2_400) to true,
            CardioTimes(adaptationSeconds = null, fullPaceSeconds = null, customSeconds = 900) to false,
        )

        // When
        val actual = expected.keys.associateWith { it.canReturnToAutomatic }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `given only the last stage, when asking for intervals, then they are unlocked`() {
        // When
        val unlocked = CardioStage.entries.filter { CardioStageRule.areIntervalsUnlocked(it) }

        // Then
        assertEquals(listOf(CardioStage.FULL_PACE_WITH_INTERVALS), unlocked)
    }

    @Test
    fun `given one more completed, when it enters a stage, then it is announced only that time`() {
        // Given
        val counts = 0..12

        // When
        val reached = counts.associateWith { CardioStageRule.stageReached(it, it + 1) }.filterValues { it != null }

        // Then
        assertEquals(
            mapOf(5 to CardioStage.FULL_PACE, 9 to CardioStage.FULL_PACE_WITH_INTERVALS),
            reached,
        )
    }

    @Test
    fun `given a session that does not count, when it closes with six completed, then nothing is announced`() {
        // When
        val reached = CardioStageRule.stageReached(completedBefore = 6, completedAfter = 6)

        // Then
        assertNull(reached)
    }

    @Test
    fun `given the adaptation, when reading its progress, then it says 3 of 6 and leaves at the sixth`() {
        // When
        val third = CardioStageRule.adaptationProgress(3)
        val sixth = CardioStageRule.adaptationProgress(6)

        // Then
        assertEquals(AdaptationProgress(completed = 3, required = 6), third)
        assertNull(sixth)
    }
}
