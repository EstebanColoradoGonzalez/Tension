package com.estebancoloradogonzalez.tension.domain.rules

import com.estebancoloradogonzalez.tension.domain.model.CardioDone
import com.estebancoloradogonzalez.tension.domain.model.CardioPlanDay
import com.estebancoloradogonzalez.tension.domain.model.CardioStage
import com.estebancoloradogonzalez.tension.domain.model.CardioTimes
import com.estebancoloradogonzalez.tension.domain.model.CardioWeekMinutes
import com.estebancoloradogonzalez.tension.domain.model.CardioWeekPlan
import com.estebancoloradogonzalez.tension.domain.model.CardioWeekRoutine
import com.estebancoloradogonzalez.tension.domain.model.CardioWeekToFix
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Planned and performed bicycle of each week (HU-58). */
class CardioWeekRuleTest {

    // ----- Which weeks have to be fixed -----

    @Test
    fun `given the week already fixed, when any of its days comes, then there is nothing to fix`() {
        // Given
        val days = (0L..6L).map { MONDAY.plusDays(it) }

        // When
        val pending = days.flatMap { CardioWeekRule.weeksToFix(lastFixed = MONDAY, today = it) }

        // Then
        assertTrue(pending.isEmpty())
    }

    @Test
    fun `given three weeks without opening the application, when it opens, then every one is fixed whole`() {
        // Given
        val today = MONDAY.plusWeeks(3).plusDays(2)

        // When
        val pending = CardioWeekRule.weeksToFix(lastFixed = MONDAY, today = today)

        // Then
        assertEquals((1L..3L).map { CardioWeekToFix(MONDAY.plusWeeks(it), 1) }, pending)
    }

    @Test
    fun `given the clock set back, when the application opens, then no past week is invented`() {
        // Given
        val today = MONDAY.minusWeeks(2)

        // When
        val pending = CardioWeekRule.weeksToFix(lastFixed = MONDAY, today = today)

        // Then
        assertTrue(pending.isEmpty())
    }

    /** CA-58.11 (QA-12). */
    @Test
    fun `given each day of installation, when fixing the week, then it only counts from that day on`() {
        // Given
        val expected = mapOf(0L to 45, 3L to 30, 4L to 15, 5L to 0)

        // When
        val actual = expected.keys.associateWith { day ->
            val week = CardioWeekRule.weeksToFix(lastFixed = null, today = MONDAY.plusDays(day)).single()
            assertEquals(MONDAY, week.weekStart)
            minutes(CardioWeekRule.planOf(DEFAULT_PLAN, CardioStage.ADAPTATION, week.fromIsoDay))
        }

        // Then
        assertEquals(expected, actual)
    }

    // ----- What a week plans: CA-58.03 (QA-03) -----

    @Test
    fun `given each situation on Monday, when planning the week, then it adds up what the story says`() {
        // Given
        val ownTime = DEFAULT_PLAN.map { day ->
            if (day.routineId == 1L) day.copy(times = day.times.copy(customSeconds = 3_600)) else day
        }
        val withoutFourth = DEFAULT_PLAN.filterNot { it.routineId == 4L }

        // When
        val actual = listOf(
            DEFAULT_PLAN to CardioStage.ADAPTATION,
            DEFAULT_PLAN to CardioStage.FULL_PACE,
            DEFAULT_PLAN to CardioStage.FULL_PACE_WITH_INTERVALS,
            ownTime to CardioStage.FULL_PACE,
            withoutFourth to CardioStage.FULL_PACE,
        ).map { (days, stage) -> minutes(CardioWeekRule.planOf(days, stage, fromIsoDay = 1)) }

        // Then
        assertEquals(listOf(45, 70, 70, 110, 50), actual)
    }

    @Test
    fun `given a routine on two days, when planning the week, then both days count`() {
        // Given
        val days = DEFAULT_PLAN + CardioPlanDay(isoDay = 6, routineId = 1L, times = CardioTimes(900, 1_200))

        // When
        val plan = CardioWeekRule.planOf(days, CardioStage.FULL_PACE, fromIsoDay = 1)

        // Then
        assertEquals(CardioWeekRoutine(1L, dayCount = 2, plannedSeconds = 1_200), plan.first())
        assertEquals(90, minutes(plan))
    }

    // ----- Minutes of a week: CA-58.02, CA-58.03 (QA-02, QA-04) -----

    @Test
    fun `given each set of bicycles, when adding up the week, then the minutes are whole`() {
        // Given
        val fourDone = listOf(done(0, 1L, 1_200), done(1, 2L, 900), done(3, 4L, 1_200), done(4, 5L, 900))
        val weeks = listOf(
            listOf(done(0, 1L, 1_200), done(1, 2L, 900), done(3, 4L, 900)) to 50,
            fourDone + done(2, 3L, 300) to 75,
            listOf(done(0, 1L, 760), done(1, 2L, 760)) to 25,
            fourDone + done(5, 6L, 900) to 85,
        )

        weeks.forEach { (bicycles, expected) ->
            // When
            val week = CardioWeekRule.evolution(listOf(FULL_PACE_WEEK), bicycles, MONDAY.plusDays(6)).single()

            // Then
            assertEquals(CardioWeekMinutes(MONDAY, expected, 70), week)
        }
    }

    @Test
    fun `given intervals, completed or not, when reading the week, then their routine is worth 17`() {
        listOf(1_020 to 17, 540 to 9).forEach { (seconds, performed) ->
            // Given
            val bicycles = listOf(done(0, 1L, seconds, isIntervals = true))

            // When
            val week = CardioWeekRule.evolution(listOf(FULL_PACE_WEEK), bicycles, MONDAY).single()

            // Then
            assertEquals(CardioWeekMinutes(MONDAY, performed, 67), week)
        }
    }

    @Test
    fun `given the week planned with 60 of its own, when doing intervals, then those 60 become 17`() {
        // Given
        val plan = CardioWeekPlan(MONDAY, listOf(CardioWeekRoutine(1L, 1, 3_600), CardioWeekRoutine(4L, 1, 1_200)))

        // When
        val week = CardioWeekRule.evolution(
            plans = listOf(plan),
            done = listOf(done(2, 1L, 1_020, isIntervals = true)),
            today = MONDAY.plusDays(2),
        ).single()

        // Then
        assertEquals(37, week.plannedMinutes)
    }

    @Test
    fun `given intervals beyond the plan, when reading the week, then nothing else is adjusted`() {
        // Given
        val repeated = listOf(done(0, 1L, 1_020, isIntervals = true), done(2, 1L, 1_020, isIntervals = true))
        val unplanned = listOf(done(0, 9L, 1_020, isIntervals = true))

        // When
        val planned = listOf(repeated, unplanned).map {
            CardioWeekRule.evolution(listOf(FULL_PACE_WEEK), it, MONDAY.plusDays(2)).single().plannedMinutes
        }

        // Then
        assertEquals(listOf(67, 70), planned)
    }

    // ----- Evolution: CA-58.05, CA-58.09, CA-58.10 (QA-06, QA-10, QA-11) -----

    @Test
    fun `given an empty week in the middle, when reading the evolution, then it appears with zero`() {
        // Given
        val plans = (-1L..2L).map { FULL_PACE_WEEK.copy(weekStart = MONDAY.plusWeeks(it)) }
        val bicycles = listOf(done(0, 1L, 2_700), done(14, 1L, 1_800))

        // When
        val weeks = CardioWeekRule.evolution(plans, bicycles, MONDAY.plusDays(16))

        // Then
        assertEquals(listOf(45, 0, 30), weeks.map { it.performedMinutes })
        assertEquals((0L..2L).map { MONDAY.plusWeeks(it) }, weeks.map { it.weekStart })
    }

    @Test
    fun `given Sunday and Monday, when grouping by week, then each one falls on its own`() {
        // Given
        val bicycles = listOf(done(6, 1L, 600), done(7, 1L, 1_200))

        // When
        val weeks = CardioWeekRule.evolution(emptyList(), bicycles, MONDAY.plusDays(7))

        // Then
        assertEquals(listOf(10, 20), weeks.map { it.performedMinutes })
    }

    @Test
    fun `given nothing recorded, when reading the evolution, then there are no weeks`() {
        // Given
        val plans = listOf(FULL_PACE_WEEK)

        // When
        val weeks = CardioWeekRule.evolution(plans, emptyList(), MONDAY)

        // Then
        assertTrue(weeks.isEmpty())
    }

    @Test
    fun `given a week without planned bicycle, when reading it, then it has no planned minutes`() {
        // Given
        val plan = CardioWeekPlan(MONDAY, emptyList())

        // When
        val week = CardioWeekRule.evolution(listOf(plan), listOf(done(2, 3L, 300)), MONDAY.plusDays(2)).single()

        // Then
        assertEquals(CardioWeekMinutes(MONDAY, 5, plannedMinutes = null), week)
    }

    private fun minutes(plan: List<CardioWeekRoutine>): Int = plan.sumOf { it.dayCount * it.plannedSeconds } / 60

    private fun done(
        day: Long,
        routineId: Long,
        seconds: Int,
        isIntervals: Boolean = false,
    ) = CardioDone(
        date = MONDAY.plusDays(day),
        routineId = routineId,
        performedSeconds = seconds,
        isIntervals = isIntervals,
    )

    private companion object {
        val MONDAY: LocalDate = LocalDate.of(2026, 12, 28)

        /** The bicycles of the default plan that are not optional. */
        val DEFAULT_PLAN = listOf(
            CardioPlanDay(1, 1L, CardioTimes(900, 1_200)),
            CardioPlanDay(2, 2L, CardioTimes(null, 900)),
            CardioPlanDay(4, 4L, CardioTimes(900, 1_200)),
            CardioPlanDay(5, 5L, CardioTimes(900, 900)),
        )

        val FULL_PACE_WEEK = CardioWeekPlan(
            weekStart = MONDAY,
            routines = CardioWeekRule.planOf(DEFAULT_PLAN, CardioStage.FULL_PACE, fromIsoDay = 1),
        )
    }
}
