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
 * HU-53 — the single reading of the session of the 8–12 range (and what stays of HU-46: the
 * «lower» reading by majority and the live notice). The data of each test is transcribed
 * from `qa.md` (QA-NN), not from the code.
 *
 * Notation, as in `qa.md` D2: `"20 12-11-10"` is three sets of 20 kg with 12, 11 and 10 reps;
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
        plannedSets: Int = s(current).size,
        streak: ConsolidationStreak = ConsolidationStreak.NONE,
    ): SessionRangeReading = HypertrophyRangeRule.readSession(
        current = s(current),
        previous = s(previous),
        plannedSets = plannedSets,
        previousStreak = streak,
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

    // ----- Progression: adding reps in any set (CA-53.01, QA-01) -----

    @Test
    fun `given the same weight, when any set gains reps over the same set before, then it is progression`() {
        val rows = listOf(
            "20 12-11-10" to "20 12-12-9",
            "20 12-11-10" to "20 12-11-11",
            "20 12-11-10" to "20 12-12-10",
            "20 10-10-10" to "20 11-9-8",
            "40 12-10" to "40 12-11",
            "40 11-10" to "40 12-9",
        )
        rows.forEach { (previous, current) ->
            assertReading("$previous → $current", PROGRESSION, 0, read(previous, current))
        }
    }

    // ----- Fatigue within the session is not regression (CA-53.02, QA-02) -----

    @Test
    fun `given fewer reps in the later sets, when the session is read, then only same positions are compared`() {
        assertReading("— → 20 11-9-8", FIRST_SESSION, 0, read("", "20 11-9-8"))
        assertReading("20 11-8-7 → 20 11-9-8", PROGRESSION, 0, read("20 11-8-7", "20 11-9-8"))
        assertReading("20 11-9-8 → 20 11-9-8", NO_PROGRESS, 0, read("20 11-9-8", "20 11-9-8"))
        assertReading("— → 40 11-9", FIRST_SESSION, 0, read("", "40 11-9"))
        assertReading("40 11-8 → 40 11-9", PROGRESSION, 0, read("40 11-8", "40 11-9"))
    }

    // ----- Precedence (RN-4, QA-03) -----

    @Test
    fun `given the decision table, when each session is read, then the first condition that holds wins`() {
        val rows = listOf(
            Triple("", "20 12-12-12", FIRST_SESSION to 0),
            Triple("20 12-12-12", "17.5 12-12-12", WEIGHT_ADJUSTED to 0),
            Triple("20 12-12-11", "17.5 13-12-11", WEIGHT_ADJUSTED to 0),
            Triple("20 12-12-12", "20 12-12-12", CONSOLIDATION to 1),
            Triple("20 12-12-11", "20 12-12-12", CONSOLIDATION to 1),
            Triple("20 12-12-12", "22.5 12-12-12", CONSOLIDATION to 1),
            Triple("20 12-11-10", "22.5 9-8-8", PROGRESSION to 0),
            Triple("20 12-11-10", "20 12-12-9", PROGRESSION to 0),
            Triple("20 12-11-10", "20 12-11-10", NO_PROGRESS to 0),
            Triple("20 12-11-10", "20 11-10-10", NO_PROGRESS to 0),
            Triple("", "40 12-12", FIRST_SESSION to 0),
            Triple("40 12-11", "40 12-12", CONSOLIDATION to 1),
            Triple("40 12-10", "40 12-10", NO_PROGRESS to 0),
        )
        rows.forEachIndexed { index, (previous, current, expected) ->
            assertReading(
                "row ${index + 1}: $previous → $current",
                expected.first,
                expected.second,
                read(previous, current),
            )
        }
    }

    // ----- Strict consolidation: 11 / 12 / 13 (CA-53.03, CA-53.09, QA-04) -----

    @Test
    fun `given a streak of 2, when the next session is read, then only 12 or more in every set continues it`() {
        val p2 = streak(2, 14.0)
        val p8 = streak(2, 40.0)
        val rows = listOf(
            Triple(read("14 12-12-12", "14 12-12-12", streak = p2), CONSOLIDATION, 3),
            Triple(read("14 12-12-12", "14 13-13-12", streak = p2), CONSOLIDATION, 3),
            Triple(read("14 12-12-12", "14 13-13-13", streak = p2), CONSOLIDATION, 3),
            Triple(read("14 12-12-12", "14 12-12-11", streak = p2), NO_PROGRESS, 0),
            Triple(read("14 12-12-12", "14 13-12-11", streak = p2), PROGRESSION, 0),
            Triple(read("14 12-12-12", "14 11-12-12", streak = p2), NO_PROGRESS, 0),
            Triple(read("40 12-12", "40 12-12", streak = p8), CONSOLIDATION, 3),
            Triple(read("40 12-12", "40 13-12", streak = p8), CONSOLIDATION, 3),
            Triple(read("40 12-12", "40 12-11", streak = p8), NO_PROGRESS, 0),
            Triple(read("40 12-12", "40 13-11", streak = p8), PROGRESSION, 0),
            Triple(read("40 12-12", "40 11-12", streak = p8), NO_PROGRESS, 0),
        )
        rows.forEachIndexed { index, (actual, classification, count) ->
            assertReading("row ${index + 1}", classification, count, actual)
        }
    }

    @Test
    fun `given the streak was broken, when 12 in every set comes back, then it starts again at 1`() {
        val broken = read("14 12-12-12", "14 12-12-11", streak = streak(2, 14.0))

        val next = read("14 12-12-11", "14 12-12-12", streak = broken.streak)

        assertReading("after a reset", CONSOLIDATION, 1, next)
    }

    // ----- A set with another weight prevents consolidation (QA-05) -----

    @Test
    fun `given a set outside the working weight, when the session is read, then it never consolidates`() {
        val p2 = streak(2, 14.0)
        val p8 = streak(2, 40.0)
        val row1 = read("14 12-12-12", "16.5x12 14x12 14x12", streak = p2)
        assertReading("16.5×12 · 14×12 · 14×12", NO_PROGRESS, 0, row1)
        val row2 = read("14 12-12-12", "14x13 14x12 16.5x12", streak = p2)
        assertReading("14×13 · 14×12 · 16.5×12", PROGRESSION, 0, row2)
        assertReading("45×12 · 40×12", NO_PROGRESS, 0, read("40 12-12", "45x12 40x12", streak = p8))
        assertReading("40×12 · 35×12", WEIGHT_ADJUSTED, 0, read("40 12-12", "40x12 35x12", streak = p8))
    }

    // ----- Four consolidations: 0 → 4, capped (CA-53.04, QA-06) -----

    @Test
    fun `given four consolidations in a row, when a fifth one is read, then the streak stays at 4`() {
        var state = read("", "14 12-12-12")
        assertReading("S0", FIRST_SESSION, 0, state)
        val sessions = listOf("14 12-12-12", "14 13-12-12", "14 12-12-12", "14 12-12-12", "14 12-12-12")
        var previous = "14 12-12-12"
        val expected = listOf(1, 2, 3, 4, 4)
        sessions.forEachIndexed { index, current ->
            state = read(previous, current, streak = state.streak)
            assertReading("S${index + 1}", CONSOLIDATION, expected[index], state)
            previous = current
        }

        val s6 = read(previous, "14 12-12-11", streak = state.streak)

        assertReading("S6", NO_PROGRESS, 0, s6)
    }

    // ----- A weight change resets the streak (CA-53.09, CA-53.06, CA-53.05, QA-07) -----

    @Test
    fun `given a streak of 2, when the working weight changes, then the old streak never reaches 3`() {
        val p2 = streak(2, 14.0)

        val raisedAtTop = read("14 12-12-12", "16.5 12-12-12", streak = p2)
        assertReading("16.5 12-12-12", CONSOLIDATION, 1, raisedAtTop)
        assertTrue(raisedAtTop.weightRaised)
        assertReading(
            "next 16.5 12-12-12",
            CONSOLIDATION,
            2,
            read("16.5 12-12-12", "16.5 12-12-12", streak = raisedAtTop.streak),
        )

        val raised = read("14 12-12-12", "16.5 12-11-10", streak = p2)
        assertReading("16.5 12-11-10", PROGRESSION, 0, raised)
        assertTrue(raised.weightRaised)
        assertReading("next", CONSOLIDATION, 1, read("16.5 12-11-10", "16.5 12-12-12", streak = raised.streak))

        val lowered = read("14 12-12-12", "12 12-12-12", streak = p2)
        assertReading("12 12-12-12", WEIGHT_ADJUSTED, 0, lowered)
        assertFalse(lowered.weightRaised)
        assertReading("next", CONSOLIDATION, 1, read("12 12-12-12", "12 12-12-12", streak = lowered.streak))

        val p8 = streak(2, 40.0)
        assertReading("45 12-12", CONSOLIDATION, 1, read("40 12-12", "45 12-12", streak = p8))
        val p8Lowered = read("40 12-12", "35 13-12", streak = p8)
        assertReading("35 13-12", WEIGHT_ADJUSTED, 0, p8Lowered)
        assertReading("next", CONSOLIDATION, 1, read("35 13-12", "35 12-12", streak = p8Lowered.streak))
    }

    // ----- Weight raise is progression and the new baseline (CA-53.06, QA-10) -----

    @Test
    fun `given a raise with fewer reps, when read, then it is progression and the new baseline`() {
        assertReading("P1 S1", PROGRESSION, 0, read("20 12-11-10", "22.5 9-8-8"))
        assertReading("P1 S2", NO_PROGRESS, 0, read("22.5 9-8-8", "22.5 9-8-8"))
        assertReading("P1 S3", PROGRESSION, 0, read("22.5 9-8-8", "22.5 10-8-8"))
        assertReading("P8 S1", PROGRESSION, 0, read("40 12-11", "45 9-8"))
        assertReading("P8 S2", NO_PROGRESS, 0, read("45 9-8", "45 9-8"))
    }

    // ----- Working weight is the last set (RN-2, QA-11) -----

    @Test
    fun `given sets with different weights, when the session is read, then the last set decides the working weight`() {
        val p1 = "20 12-11-10"
        val row1 = read(p1, "22.5x9 20x12 20x10")
        assertReading("row 1", PROGRESSION, 0, row1)
        assertEquals(20.0, row1.workingWeightKg, 0.001)
        assertFalse(row1.weightRaised)
        assertReading("row 2", NO_PROGRESS, 0, read(p1, "22.5x9 20x11 20x10"))
        val row3 = read(p1, "20x12 20x11 22.5x8")
        assertReading("row 3", PROGRESSION, 0, row3)
        assertTrue(row3.weightRaised)
        assertReading("row 4", WEIGHT_ADJUSTED, 0, read(p1, "20x12 20x11 17.5x11"))
        assertReading("row 5", PROGRESSION, 0, read("40 12-10", "45x9 40x11"))
    }

    // ----- Incomplete sessions and different number of sets (CA-53.15, QA-24, QA-25) -----

    @Test
    fun `given fewer sets than planned, when read, then it never consolidates and compares common positions`() {
        val rows = listOf(
            Triple(read("14 12-12-12", "14 12-12", plannedSets = 3, streak = streak(2, 14.0)), NO_PROGRESS, 0),
            Triple(read("14 12-11-10", "14 12-12", plannedSets = 3), PROGRESSION, 0),
            Triple(read("14 12-10", "14 12-11-8", plannedSets = 3), PROGRESSION, 0),
            Triple(read("14 12-12", "14 12-12-12", plannedSets = 3), CONSOLIDATION, 1),
            Triple(read("40 12-12", "40 12", plannedSets = 2, streak = streak(2, 40.0)), NO_PROGRESS, 0),
            Triple(read("40 11-10", "40 12", plannedSets = 2), PROGRESSION, 0),
            Triple(read("40 12", "40 12-12", plannedSets = 2), CONSOLIDATION, 1),
        )
        rows.forEachIndexed { index, (actual, classification, count) ->
            assertReading("row ${index + 1}", classification, count, actual)
        }
    }

    @Test
    fun `given the same pair in a 2-set and a 3-set slot, when the sessions alternate, then they add to one streak`() {
        val s0 = read("", "24 12-11-10", plannedSets = 3)
        assertReading("S0", FIRST_SESSION, 0, s0)
        val s1 = read("24 12-11-10", "24 12-12", plannedSets = 2, streak = s0.streak)
        assertReading("S1", CONSOLIDATION, 1, s1)
        val s2 = read("24 12-12", "24 12-12-12", plannedSets = 3, streak = s1.streak)
        assertReading("S2", CONSOLIDATION, 2, s2)
        val s3 = read("24 12-12-12", "24 13-12", plannedSets = 2, streak = s2.streak)
        assertReading("S3", CONSOLIDATION, 3, s3)
        val s4 = read("24 13-12", "24 12-12-11", plannedSets = 3, streak = s3.streak)
        assertReading("S4", NO_PROGRESS, 0, s4)
        val s5 = read("24 12-12-11", "24 13-12", plannedSets = 2, streak = s4.streak)
        assertReading("S5", CONSOLIDATION, 1, s5)
    }

    // ----- Bodyweight with and without added weight (CA-53.16, QA-26, QA-27) -----

    @Test
    fun `given a pair without external load, when the sessions are read, then only reps decide`() {
        val s0 = read("", "0 8-7-6")
        assertReading("S0", FIRST_SESSION, 0, s0)
        assertReading("S1", PROGRESSION, 0, read("0 8-7-6", "0 9-7-6"))
        assertReading("S2", NO_PROGRESS, 0, read("0 9-7-6", "0 9-7-6"))
        var state = read("0 9-7-6", "0 12-12-12")
        assertReading("S3", CONSOLIDATION, 1, state)
        listOf(2, 3, 4).forEach { expected ->
            state = read("0 12-12-12", "0 12-12-12", streak = state.streak)
            assertReading("S${expected + 2}", CONSOLIDATION, expected, state)
        }
        assertReading("Crunch", PROGRESSION, 0, read("0 12-11-10", "0 12-12-10"))
    }

    @Test
    fun `given the added-weight pair, when the ballast goes up or down, then it is progression or weight adjusted`() {
        assertReading("A", FIRST_SESSION, 0, read("", "5 10-9-8"))
        assertReading("B", PROGRESSION, 0, read("5 10-9-8", "7.5 8-7-7"))
        assertReading("C", WEIGHT_ADJUSTED, 0, read("7.5 8-7-7", "5 10-9-8"))
    }

    // ----- RIR never decides (CA-53.18, QA-29) -----

    @Test
    fun `given the same reps, when the session is read, then the result does not depend on the RIR`() {
        // The reading takes no RIR at all: rows of QA-29 read only by reps and weight.
        assertReading("+1.67 RIR", NO_PROGRESS, 0, read("20 12-11-10", "20 12-11-10"))
        assertReading("−2 RIR", PROGRESSION, 0, read("20 12-11-10", "20 12-12-10"))
        assertReading(
            "+2 RIR, consolidation 1",
            CONSOLIDATION,
            2,
            read("20 12-12-12", "20 12-12-12", streak = streak(1, 20.0)),
        )
        assertReading("P8", NO_PROGRESS, 0, read("40 12-10", "40 12-10"))
    }

    // ----- «Bajar peso» by majority, unchanged until HU-54 (RN-12, QA-23) -----

    @Test
    fun `given the sets of a session, when read for lowering, then only a strict majority under 8 is below`() {
        assertEquals(RangeReading.BELOW, HypertrophyRangeRule.readBelow(listOf(8, 7, 6)))
        assertEquals(RangeReading.WITHIN, HypertrophyRangeRule.readBelow(listOf(8, 8, 7)))
        assertEquals(RangeReading.BELOW, HypertrophyRangeRule.readBelow(listOf(7, 7)))
        assertEquals(RangeReading.WITHIN, HypertrophyRangeRule.readBelow(listOf(8, 7)))
    }

    // ----- Close signal (CA-53.04, CA-53.13) -----

    @Test
    fun `given a streak of 1 to 3, when the close signal is resolved, then it is consolidating`() {
        (1..3).forEach { count ->
            assertEquals(
                RangeSignal.Consolidating(count),
                HypertrophyRangeRule.sessionSignal(RangeReading.WITHIN, streak(count, 14.0), true, false),
            )
        }
    }

    @Test
    fun `given 4 de 4, when the close signal is resolved, then it is the raise of always`() {
        assertEquals(
            RangeSignal.Increase(4),
            HypertrophyRangeRule.sessionSignal(RangeReading.WITHIN, streak(4, 14.0), true, false),
        )
        assertEquals(
            RangeSignal.AddExtraWeight(4),
            HypertrophyRangeRule.sessionSignal(RangeReading.WITHIN, streak(4, 0.0), false, true),
        )
    }

    @Test
    fun `given most sets under 8 with external load, when the close signal is resolved, then lower the weight`() {
        assertEquals(
            RangeSignal.Decrease,
            HypertrophyRangeRule.sessionSignal(RangeReading.BELOW, ConsolidationStreak.NONE, true, false),
        )
    }

    @Test
    fun `given no streak, when the close signal is resolved, then keep the weight`() {
        assertEquals(
            RangeSignal.InRange,
            HypertrophyRangeRule.sessionSignal(RangeReading.WITHIN, ConsolidationStreak.NONE, true, false),
        )
    }

    @Test
    fun `given a pair with no weight to raise at 4 de 4, when the close signal is resolved, then keep doing`() {
        assertEquals(
            RangeSignal.InRange,
            HypertrophyRangeRule.sessionSignal(RangeReading.WITHIN, streak(4, 0.0), false, false),
        )
    }

    // ----- Live notice at 12 reps (CA-53.14, QA-22) -----

    private fun notice(
        reps: Int,
        weightKg: Double,
        previousWorkingKg: Double?,
        streakCount: Int,
        streakWeightKg: Double? = previousWorkingKg,
    ) = HypertrophyRangeRule.setNotice(
        reps = reps,
        weightKg = weightKg,
        previousWorkingWeightKg = previousWorkingKg,
        streak = if (streakCount == 0) ConsolidationStreak.NONE else ConsolidationStreak(streakCount, streakWeightKg),
        hasExternalLoad = true,
        admitsAddedWeight = false,
    )

    @Test
    fun `given the notice table, when a set is registered, then the notice is the one of the row`() {
        val twelve = { n: Int? -> SetRangeNotice.TwelveReps(n) }
        val rows = listOf(
            notice(12, 14.0, 14.0, 0) to twelve(1),
            notice(13, 14.0, 14.0, 2) to twelve(3),
            notice(12, 14.0, 14.0, 3) to twelve(4),
            notice(12, 16.5, 14.0, 2) to twelve(1),
            notice(12, 12.0, 14.0, 2) to twelve(null),
            notice(12, 14.0, null, 0) to twelve(null),
            notice(12, 14.0, 14.0, 4) to SetRangeNotice.IncreaseDue,
            notice(12, 16.5, 14.0, 4) to twelve(1),
            notice(12, 12.0, 14.0, 4) to twelve(null),
            notice(12, 40.0, 40.0, 4) to SetRangeNotice.IncreaseDue,
            notice(12, 45.0, 40.0, 4) to twelve(1),
            notice(12, 35.0, 40.0, 4) to twelve(null),
            notice(12, 40.0, 40.0, 1) to twelve(2),
            notice(12, 45.0, 40.0, 1) to twelve(1),
            notice(12, 35.0, 40.0, 1) to twelve(null),
            notice(12, 40.0, null, 0) to twelve(null),
        )
        rows.forEachIndexed { index, (actual, expected) ->
            assertEquals("row ${index + 1}", expected, actual)
        }
    }

    @Test
    fun `given 8 to 11 reps, when a set is registered, then there is no notice`() {
        assertNull(notice(8, 14.0, 14.0, 2))
        assertNull(notice(11, 14.0, 14.0, 2))
    }

    @Test
    fun `given fewer than 8 reps with external load, when a set is registered, then lower the next set`() {
        assertEquals(SetRangeNotice.LowerNextSet, notice(7, 14.0, 14.0, 2))
    }

    @Test
    fun `given a bodyweight pair with added weight at 4 de 4, when 12 reps are registered, then add weight is due`() {
        val actual = HypertrophyRangeRule.setNotice(
            reps = 12,
            weightKg = 0.0,
            previousWorkingWeightKg = 0.0,
            streak = ConsolidationStreak(4, 0.0),
            hasExternalLoad = false,
            admitsAddedWeight = true,
        )

        assertEquals(SetRangeNotice.AddWeightDue, actual)
    }

    @Test
    fun `given a pair with no weight signal, when 12 reps are registered, then there is no notice`() {
        val actual = HypertrophyRangeRule.setNotice(
            reps = 12,
            weightKg = 0.0,
            previousWorkingWeightKg = 0.0,
            streak = ConsolidationStreak.NONE,
            hasExternalLoad = false,
            admitsAddedWeight = false,
        )

        assertNull(actual)
    }
}
