package com.estebancoloradogonzalez.tension.domain.rules

import com.estebancoloradogonzalez.tension.domain.model.CardioPrescription
import com.estebancoloradogonzalez.tension.domain.model.CardioType
import org.junit.Assert.assertEquals
import org.junit.Test

/** CA-56.06, CA-56.07, CA-56.11 (QA-09, QA-10, QA-14). */
class IntervalsRuleTest {

    @Test
    fun `given the sequence, when adding up its phases, then they are 17 minutes`() {
        // When
        val total = IntervalsRule.TOTAL_SECONDS

        // Then
        assertEquals(17 * 60, total)
    }

    @Test
    fun `given each moment of the story, when reading the phase, then the round and its time are right`() {
        // Given
        val expected = mapOf(
            0 to Triple(IntervalPhase.EASY, null, 180),
            180 to Triple(IntervalPhase.FAST, 1, 30),
            210 to Triple(IntervalPhase.VERY_SLOW, 1, 60),
            360 to Triple(IntervalPhase.FAST, 3, 30),
            // Reopened at 6:10 after the phone killed the application (QA-14).
            370 to Triple(IntervalPhase.FAST, 3, 20),
            899 to Triple(IntervalPhase.VERY_SLOW, 8, 1),
            900 to Triple(IntervalPhase.EASY, null, 120),
            1_020 to Triple(IntervalPhase.EASY, null, 0),
        )

        // When
        val actual = expected.keys.associateWith { second ->
            IntervalsRule.momentAt(second).let { Triple(it.phase, it.round, it.phaseRemainingSeconds) }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `given the 17 minutes, when going through them, then there are 17 changes and 8 rounds`() {
        // Given
        val moments = (0 until IntervalsRule.TOTAL_SECONDS).map { IntervalsRule.momentAt(it) }

        // When
        val changes = moments.zipWithNext().count { (previous, next) -> previous.index != next.index }
        val rounds = moments.mapNotNull { it.round }.distinct()

        // Then
        assertEquals(17, changes)
        assertEquals((1..8).toList(), rounds)
    }

    @Test
    fun `given any instant, when asking for the next change, then waiting it lands exactly on it`() {
        // Given
        val expected = mapOf(
            0L to 180_000L,
            179_999L to 1L,
            180_000L to 30_000L,
            195_500L to 14_500L,
            900_000L to 120_000L,
            1_020_000L to 0L,
        )

        // When
        val actual = expected.keys.associateWith { IntervalsRule.millisToNextPhase(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `given what the plan prescribes, when applying the intervals, then only the type and time change`() {
        // Given
        val prescribed = CardioPrescription(40L, "Bicicleta Estática", CardioType.ZONE_2, 1_200, false)

        // When
        val intervals = IntervalsRule.applyTo(prescribed)

        // Then
        assertEquals(prescribed.copy(type = CardioType.INTERVALS, plannedSeconds = 1_020), intervals)
    }
}
