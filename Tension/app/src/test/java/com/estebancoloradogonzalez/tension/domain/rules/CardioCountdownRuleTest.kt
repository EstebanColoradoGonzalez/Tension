package com.estebancoloradogonzalez.tension.domain.rules

import com.estebancoloradogonzalez.tension.domain.model.ClockReading
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CardioCountdownRuleTest {

    private val planned = 900
    private val start = ClockReading(elapsedMs = 50_000L, bootCount = 3)

    private fun after(millis: Long, bootCount: Int = 3) = ClockReading(start.elapsedMs + millis, bootCount)

    // ----- CA-55.14 (QA-18, QA-19) -----

    @Test
    fun `given 8 minutes gone, when reading the countdown, then 7 are left whoever was watching`() {
        // When
        val status = CardioCountdownRule.status(start, after(480_000L), planned)

        // Then
        assertEquals(CountdownStatus.Running(480), status)
        assertEquals(420_000L, CardioCountdownRule.remainingMillis(start, after(480_000L), planned))
    }

    @Test
    fun `given the exact planned time or more, when reading the countdown, then it is finished`() {
        // Given
        val instants = listOf(after(900_000L), after(960_000L))

        // When
        val statuses = instants.map { CardioCountdownRule.status(start, it, planned) }
        val remaining = instants.map { CardioCountdownRule.remainingMillis(start, it, planned) }

        // Then
        assertEquals(listOf(CountdownStatus.Finished, CountdownStatus.Finished), statuses)
        assertEquals(listOf(0L, 0L), remaining)
    }

    @Test
    fun `given one millisecond less than the planned time, when reading the countdown, then it still runs`() {
        // Given
        val now = after(899_999L)

        // When
        val status = CardioCountdownRule.status(start, now, planned)

        // Then
        assertEquals(CountdownStatus.Running(899), status)
    }

    @Test
    fun `given another boot, when reading the countdown, then it is lost even if the clock went further`() {
        // Given
        val now = after(60_000L, bootCount = 4)

        // When
        val status = CardioCountdownRule.status(start, now, planned)

        // Then
        assertEquals(CountdownStatus.Lost, status)
    }

    @Test
    fun `given a clock behind the start, when reading the countdown, then it is lost`() {
        // Given
        val now = after(-1L)

        // When
        val status = CardioCountdownRule.status(start, now, planned)

        // Then
        assertEquals(CountdownStatus.Lost, status)
    }

    // ----- CA-55.13 (QA-11) -----

    @Test
    fun `given 59 and 60 seconds, when asking if they are recorded, then only the full minute is`() {
        // When
        val almostOneMinute = CardioCountdownRule.isRecordable(59)
        val oneMinute = CardioCountdownRule.isRecordable(60)

        // Then
        assertFalse(almostOneMinute)
        assertTrue(oneMinute)
    }

    @Test
    fun `given a reading between two seconds, when waiting for the next, then it waits only what is missing`() {
        // When
        val betweenSeconds = CardioCountdownRule.millisToNextSecond(start, after(10_250L))
        val onTheSecond = CardioCountdownRule.millisToNextSecond(start, after(10_000L))

        // Then
        assertEquals(750L, betweenSeconds)
        assertEquals(1_000L, onTheSecond)
    }
}
