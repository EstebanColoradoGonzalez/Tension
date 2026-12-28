package com.estebancoloradogonzalez.tension.domain.rules

import com.estebancoloradogonzalez.tension.domain.model.CardioDone
import com.estebancoloradogonzalez.tension.domain.model.CardioPlanDay
import com.estebancoloradogonzalez.tension.domain.model.CardioStage
import com.estebancoloradogonzalez.tension.domain.model.CardioWeekMinutes
import com.estebancoloradogonzalez.tension.domain.model.CardioWeekPlan
import com.estebancoloradogonzalez.tension.domain.model.CardioWeekRoutine
import com.estebancoloradogonzalez.tension.domain.model.CardioWeekToFix
import com.estebancoloradogonzalez.tension.domain.util.CardioTimeFormatter
import java.time.DayOfWeek
import java.time.LocalDate

/** Planned and performed bicycle of each week, from Monday to Sunday (HU-58). */
object CardioWeekRule {

    fun weekStartOf(date: LocalDate): LocalDate = date.with(DayOfWeek.MONDAY)

    /**
     * The weeks up to [today] still without a plan. Without any fixed week it is the installation,
     * and that week only counts from today on (CA-58.11). A week in which the application was not
     * opened is fixed on coming back: nothing could change the plan meanwhile.
     */
    fun weeksToFix(lastFixed: LocalDate?, today: LocalDate): List<CardioWeekToFix> {
        val currentWeek = weekStartOf(today)
        if (lastFixed == null) return listOf(CardioWeekToFix(currentWeek, today.dayOfWeek.value))
        return generateSequence(lastFixed.plusWeeks(1)) { it.plusWeeks(1) }
            .takeWhile { it <= currentWeek }
            .map { CardioWeekToFix(it, DayOfWeek.MONDAY.value) }
            .toList()
    }

    /** What each routine contributes to a week that starts in [stage] (CA-58.03). */
    fun planOf(
        days: List<CardioPlanDay>,
        stage: CardioStage,
        fromIsoDay: Int,
    ): List<CardioWeekRoutine> = days
        .filter { it.isoDay >= fromIsoDay }
        .groupBy { it.routineId }
        .mapNotNull { (routineId, routineDays) ->
            CardioStageRule.plannedSeconds(stage, routineDays.first().times)?.let { seconds ->
                CardioWeekRoutine(
                    routineId = routineId,
                    dayCount = routineDays.size,
                    plannedSeconds = seconds,
                )
            }
        }

    /** Every week from the first with bicycle to the current one (CA-58.05). */
    fun evolution(
        plans: List<CardioWeekPlan>,
        done: List<CardioDone>,
        today: LocalDate,
    ): List<CardioWeekMinutes> {
        if (done.isEmpty()) return emptyList()
        val planByWeek = plans.associateBy { it.weekStart }
        val doneByWeek = done.groupBy { weekStartOf(it.date) }
        return generateSequence(doneByWeek.keys.min()) { it.plusWeeks(1) }
            .takeWhile { it <= weekStartOf(today) }
            .map { week ->
                val doneInWeek = doneByWeek[week].orEmpty()
                val plannedSeconds = plannedSeconds(planByWeek[week]?.routines.orEmpty(), doneInWeek)
                CardioWeekMinutes(
                    weekStart = week,
                    performedMinutes = CardioTimeFormatter.minutes(doneInWeek.sumOf { it.performedSeconds }),
                    plannedMinutes = CardioTimeFormatter.minutes(plannedSeconds).takeIf { it > 0 },
                )
            }
            .toList()
    }

    /**
     * The intervals last what they last, completed or not, so they replace the time of their routine
     * (CA-58.03): once per session, and never more times than the routine was planned.
     */
    private fun plannedSeconds(routines: List<CardioWeekRoutine>, done: List<CardioDone>): Int =
        routines.sumOf { routine ->
            val byIntervals = done
                .count { it.isIntervals && it.routineId == routine.routineId }
                .coerceAtMost(routine.dayCount)
            byIntervals * IntervalsRule.TOTAL_SECONDS +
                (routine.dayCount - byIntervals) * routine.plannedSeconds
        }
}
