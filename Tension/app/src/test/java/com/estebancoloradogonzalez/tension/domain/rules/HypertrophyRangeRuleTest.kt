package com.estebancoloradogonzalez.tension.domain.rules

import com.estebancoloradogonzalez.tension.domain.model.ProgressionClassification
import com.estebancoloradogonzalez.tension.domain.model.ProgressionClassification.CONSOLIDATION
import com.estebancoloradogonzalez.tension.domain.model.ProgressionClassification.FIRST_SESSION
import com.estebancoloradogonzalez.tension.domain.model.ProgressionClassification.NO_PROGRESS
import com.estebancoloradogonzalez.tension.domain.model.ProgressionClassification.PROGRESSION
import com.estebancoloradogonzalez.tension.domain.model.ProgressionClassification.WEIGHT_ADJUSTED
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * HU-60 — the first set of the pair decides the raise, in two sessions — over the single reading
 * of the session of HU-53 and the corrections in the moment of HU-54. The data of each test is
 * transcribed from `historia.md` and `qa.md` (QA-NN), not from the code.
 *
 * Notation: `"20 12-11-10"` is three sets of 20 kg with 12, 11 and 10 reps;
 * `"22.5x9 20x12 20x10"` lists each set with its own weight.
 */
class HypertrophyRangeRuleTest {

    // ----- Helpers -----

    private fun s(notation: String): List<RangeSet> {
        if (notation.isBlank()) return emptyList()
        val parts = notation.trim().split(" ")
        return if (parts.size == 2 && !parts[0].contains('x')) {
            val weight = parts[0].toDouble()
            parts[1].split("-").map { RangeSet(weight, it.toInt()) }
        } else {
            parts.map { set ->
                val (weight, reps) = set.split("x")
                RangeSet(weight.toDouble(), reps.toInt())
            }
        }
    }

    private fun read(
        previous: String,
        current: String,
        streak: ConsolidationStreak = ConsolidationStreak.NONE,
        weightLowered: Boolean = false,
        previousWeightLowered: Boolean = false,
    ): SessionRangeReading = HypertrophyRangeRule.readSession(
        current = s(current),
        previous = s(previous),
        previousStreak = streak,
        weightLowered = weightLowered,
        previousWeightLowered = previousWeightLowered,
    )

    private fun streak(count: Int, weightKg: Double) = ConsolidationStreak(count, weightKg)

    private fun assertReading(
        row: String,
        expected: ProgressionClassification,
        expectedStreak: Int,
        actual: SessionRangeReading,
    ) {
        assertEquals("$row — classification", expected, actual.classification)
        assertEquals("$row — streak", expectedStreak, actual.streak.count)
    }

    // ----- Which sessions count with the same weight (CA-60.01, CA-60.07, QA-01) -----

    @Test
    fun `given the same weight, when the session is read, then only the first set decides whether it counts`() {
        // Given
        val d1 = "20 11-10-9"
        val d2 = "20 12-9-8"
        val one = streak(1, 20.0)

        // When / Then
        assertReading("D1 12-9-8", CONSOLIDATION, 1, read(d1, "20 12-9-8"))
        assertReading("D1 13-7-6", CONSOLIDATION, 1, read(d1, "20 13-7-6"))
        assertReading("D1 11-12-12", PROGRESSION, 0, read(d1, "20 11-12-12"))
        assertReading("D1 11-10-9", NO_PROGRESS, 0, read(d1, "20 11-10-9"))
        assertReading("D2 11-11-10", PROGRESSION, 0, read(d2, "20 11-11-10", one))
        assertReading("D2 11-9-8", NO_PROGRESS, 0, read(d2, "20 11-9-8", one))
        assertReading(
            "lighter later sets",
            PROGRESSION,
            0,
            read("20x10 17.5x9 17.5x8", "20x10 17.5x11 17.5x10"),
        )
    }

    @Test
    fun `given later sets with another weight, when the session is read, then only equal weights are compared`() {
        // Given / When — the third set is heavier: no set gained reps with the same weight
        val heavierLater = read("20 10-10-10", "20x10 20x10 22.5x10")
        val moreRepsWithLess = read("20 10-10", "20x10 17.5x12")

        // Then
        assertReading("heavier later set", NO_PROGRESS, 0, heavierLater)
        assertFalse(heavierLater.weightRaised)
        assertReading("more reps with less weight", NO_PROGRESS, 0, moreRepsWithLess)
    }

    // ----- Two in a row, capped (CA-60.02, RN-2) -----

    @Test
    fun `given one session that counts, when the next ones count too, then the streak reaches 2 and stays there`() {
        // Given
        val first = read("20 11-10-9", "20 12-9-8")

        // When
        val second = read("20 12-9-8", "20 12-10-8", first.streak)
        val third = read("20 12-10-8", "20 12-10-8", second.streak)

        // Then
        assertReading("second", CONSOLIDATION, 2, second)
        assertEquals(20.0, second.workingWeightKg, 0.001)
        assertReading("third", CONSOLIDATION, 2, third)
    }

    // ----- The first session counts (CA-60.04, QA-04) -----

    @Test
    fun `given a pair without history, when its first set reaches 12, then it is first session and counts`() {
        // Given / When
        val first = read("", "20 12-10-9")
        val second = read("20 12-10-9", "20 12-9-9", first.streak)

        // Then
        assertReading("first", FIRST_SESSION, 1, first)
        assertFalse(first.weightRaised)
        assertReading("second", CONSOLIDATION, 2, second)
        assertReading("first under 12", FIRST_SESSION, 0, read("", "20 11-12-12"))
    }

    // ----- Weight changes (CA-60.06, QA-06) -----

    @Test
    fun `given a streak of 1, when the first set has another weight, then a new count starts`() {
        // Given
        val d2 = "20 12-9-8"
        val one = streak(1, 20.0)

        // When
        val raisedAtTop = read(d2, "22.5 12-8-8", one)
        val raised = read(d2, "22.5 9-8-8", one)
        val loweredAtTop = read(d2, "17.5 12-8-8", one)
        val lowered = read(d2, "17.5 10-8-8", one)

        // Then
        assertReading("22.5 x 12", CONSOLIDATION, 1, raisedAtTop)
        assertTrue(raisedAtTop.weightRaised)
        assertReading("22.5 x 9", PROGRESSION, 0, raised)
        assertTrue(raised.weightRaised)
        assertReading("17.5 x 12", WEIGHT_ADJUSTED, 1, loweredAtTop)
        assertFalse(loweredAtTop.weightRaised)
        assertReading("17.5 x 10", WEIGHT_ADJUSTED, 0, lowered)
        assertReading("17.5 again", CONSOLIDATION, 2, read("17.5 12-8-8", "17.5 12-8-8", loweredAtTop.streak))
    }

    // ----- Working weight is the first set's (CA-60.08, RN-3, QA-07) -----

    @Test
    fun `given a voluntary drop after the first set, when read, then the working weight is the first set's`() {
        // Given / When
        val reading = read("20 12-9-8", "20x12 17.5x10 17.5x9", streak(1, 20.0))

        // Then
        assertReading("QA-07", CONSOLIDATION, 2, reading)
        assertEquals(20.0, reading.workingWeightKg, 0.001)
        // The next session is compared against 20 kg, not against the last 17.5 kg
        assertReading("next", WEIGHT_ADJUSTED, 0, read("20x12 17.5x10 17.5x9", "17.5 10-9-9"))
    }

    // ----- Mandatory lowering (CA-60.09, CA-54.06, QA-08) -----

    @Test
    fun `given the mandatory lowering, when read, then it is weight adjusted, never counts and moves the baseline`() {
        // Given / When
        val lowered = read("20 11-10-9", "25x7 22.5x12 22.5x10", weightLowered = true)
        val next = read(
            "25x7 22.5x12 22.5x10",
            "22.5 12-10-9",
            streak = lowered.streak,
            previousWeightLowered = true,
        )

        // Then
        assertReading("lowered", WEIGHT_ADJUSTED, 0, lowered)
        assertEquals(22.5, lowered.workingWeightKg, 0.001)
        assertFalse(lowered.weightRaised)
        assertReading("next", CONSOLIDATION, 1, next)
        assertFalse(next.weightRaised)
    }

    @Test
    fun `given a pending raise that was excessive, when lowered in the moment, then the streak restarts`() {
        // Given — HU-54 QA-26
        val two = streak(2, 20.0)

        // When
        val reading = read("20 12-12-12", "22.5x7 20x10 20x9", two, weightLowered = true)

        // Then
        assertReading("QA-26", WEIGHT_ADJUSTED, 0, reading)
    }

    @Test
    fun `given the mandatory lowering on the first session of the pair, when read, then it is first session`() {
        // Given / When / Then
        // HU-54 QA-13: precedence Primera sesión > Peso ajustado
        assertReading("QA-13", FIRST_SESSION, 0, read("", "50x6 45x12 45x12", weightLowered = true))
    }

    // ----- Incomplete sessions and different number of sets (CA-60.10, QA-09) -----

    @Test
    fun `given one set on one day and three on another, when both reach 12 first, then they add to one streak`() {
        // Given / When
        val monday = read("20 11-10-9", "20 12")
        val thursday = read("20 12", "20 12-9-8", monday.streak)

        // Then
        assertReading("Monday", CONSOLIDATION, 1, monday)
        assertReading("Thursday", CONSOLIDATION, 2, thursday)
    }

    // ----- Without external load (CA-60.13, QA-12) -----

    @Test
    fun `given a pair without external load, when the sessions are read, then only reps decide`() {
        // Given / When
        val first = read("0 8-7-6", "0 12-9-8")
        val second = read("0 12-9-8", "0 12-9-8", first.streak)

        // Then
        assertReading("gained", PROGRESSION, 0, read("0 8-7-6", "0 9-7-6"))
        assertReading("same", NO_PROGRESS, 0, read("0 9-7-6", "0 9-7-6"))
        assertReading("first", CONSOLIDATION, 1, first)
        assertReading("second", CONSOLIDATION, 2, second)
    }

    // ----- Close signal (CA-60.05, CA-54.01): never a number -----

    private fun signal(
        streak: ConsolidationStreak,
        hasExternalLoad: Boolean,
        canEarnRaise: Boolean,
    ) =
        HypertrophyRangeRule.sessionSignal(streak, hasExternalLoad, canEarnRaise)

    @Test
    fun `given a streak, when the close signal is resolved, then 1 is consolidating and 2 is time to raise`() {
        // Given / When / Then
        assertEquals(RangeSignal.InRange, signal(ConsolidationStreak.NONE, true, true))
        assertEquals(RangeSignal.Consolidating(1), signal(streak(1, 14.0), true, true))
        assertEquals(RangeSignal.Increase(2), signal(streak(2, 14.0), true, true))
        assertEquals(RangeSignal.AddExtraWeight(2), signal(streak(2, 0.0), false, true))
    }

    @Test
    fun `given a pair that cannot earn a raise at 2 de 2, when the close signal is resolved, then keep doing`() {
        // Given / When / Then
        assertEquals(RangeSignal.InRange, signal(streak(2, 0.0), false, false))
    }

    // ----- Signal carried into the session (CA-54.01, CA-60.05) -----

    private fun carried(
        raisePending: Boolean,
        streak: Int,
        hasExternalLoad: Boolean,
    ) =
        HypertrophyRangeRule.carriedSignal(raisePending, streak, hasExternalLoad, canEarnRaise = true)

    @Test
    fun `given a pending raise, when carried into the session, then it wins over the streak`() {
        // Given / When / Then
        // The streak went back to 0 after a session that did not count: still pending
        assertEquals(RangeSignal.Increase(2), carried(true, 0, true))
        assertEquals(RangeSignal.AddExtraWeight(2), carried(true, 2, false))
    }

    @Test
    fun `given no pending raise, when carried into the session, then only the consolidation is said`() {
        // Given / When / Then
        assertEquals(RangeSignal.Consolidating(1), carried(false, 1, true))
        // A raise fulfilled in the session in course leaves streak 2 and nothing to say
        assertNull(carried(false, 2, true))
        assertNull(carried(false, 0, true))
    }

    // ----- Live notice (CA-60.03, CA-54.04, CA-54.08, QA-03) -----

    @Suppress("LongParameterList")
    private fun notice(
        reps: Int,
        weightKg: Double,
        streak: ConsolidationStreak = ConsolidationStreak.NONE,
        isFirstSetOfSession: Boolean = true,
        isFirstSetOfPair: Boolean = true,
        hasExternalLoad: Boolean = true,
        canEarnRaise: Boolean = true,
    ) = HypertrophyRangeRule.setNotice(
        reps = reps,
        weightKg = weightKg,
        isFirstSetOfSession = isFirstSetOfSession,
        isFirstSetOfPair = isFirstSetOfPair,
        streak = streak,
        hasExternalLoad = hasExternalLoad,
        canEarnRaise = canEarnRaise,
    )

    @Test
    fun `given the notice table, when a set is registered, then the notice is the row's`() {
        // Given
        val one = streak(1, 20.0)
        val counts = SetRangeNotice.SessionCounts(1)

        // When / Then
        assertEquals("D1", counts, notice(12, 20.0))
        assertEquals("D2", SetRangeNotice.RaiseNextSession(addBallast = false), notice(12, 20.0, one))
        assertEquals("D2, heavier", counts, notice(12, 22.5, one))
        assertEquals("D2, lighter", counts, notice(12, 17.5, one))
        assertEquals("raise fulfilled", counts, notice(12, 22.5, streak(2, 20.0)))
        assertNull("second set", notice(12, 20.0, isFirstSetOfSession = false, isFirstSetOfPair = false))
        assertNull("11 reps", notice(11, 20.0))
        assertNull("8 reps", notice(8, 20.0, one))
        assertEquals(
            "Barra Fija",
            SetRangeNotice.RaiseNextSession(addBallast = true),
            notice(12, 0.0, streak(1, 0.0), hasExternalLoad = false),
        )
    }

    @Test
    fun `given the second implement of the session, when its first set reaches 12, then it has its own notice`() {
        // Given / When / Then
        // CA-60.12
        assertEquals(SetRangeNotice.SessionCounts(1), notice(12, 8.0, isFirstSetOfSession = false))
    }

    @Test
    fun `given a pair that cannot earn a raise, when 12 reps are registered, then there is no notice`() {
        // Given / When / Then
        // CA-60.13: the assisted pull-up machine, or no «Peso Añadido»
        assertNull(notice(12, 0.0, streak(1, 0.0), hasExternalLoad = false, canEarnRaise = false))
    }

    @Test
    fun `given set 1 of the session under 8, when registered, then lower the next set`() {
        // Given / When / Then
        // HU-54 QA-07 and QA-20: also without external load
        assertEquals(SetRangeNotice.LowerNextSet, notice(7, 25.0))
        assertEquals(
            SetRangeNotice.LowerNextSet,
            notice(6, 0.0, hasExternalLoad = false, canEarnRaise = false),
        )
    }

    @Test
    fun `given set 2 or 3 under 8, when registered, then there is no notice`() {
        // Given / When / Then
        // HU-54 QA-11, also when it is the first set of another implement
        assertNull(notice(7, 25.0, isFirstSetOfSession = false, isFirstSetOfPair = false))
        assertNull(notice(7, 25.0, isFirstSetOfSession = false))
    }
}
