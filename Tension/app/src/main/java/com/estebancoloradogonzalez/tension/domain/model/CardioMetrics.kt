package com.estebancoloradogonzalez.tension.domain.model

import java.time.LocalDate

/** The bicycle, not optional, that the plan sets on one day of the week. */
data class CardioPlanDay(
    /** 1 = Monday … 7 = Sunday. */
    val isoDay: Int,
    val routineId: Long,
    val times: CardioTimes,
)

/** What a routine contributes to the planned bicycle of a week (HU-58, CA-58.03). */
data class CardioWeekRoutine(
    val routineId: Long,
    val dayCount: Int,
    val plannedSeconds: Int,
)

/** What was planned for a week when it started. No routines means that nothing was (CA-58.10). */
data class CardioWeekPlan(
    val weekStart: LocalDate,
    val routines: List<CardioWeekRoutine>,
)

/** A week to be fixed, counting the plan from [fromIsoDay] on (CA-58.11). */
data class CardioWeekToFix(
    val weekStart: LocalDate,
    val fromIsoDay: Int,
)

/** Bicycle recorded in a closed session, whatever its origin (CA-58.02, CA-58.07). */
data class CardioDone(
    val date: LocalDate,
    val routineId: Long,
    val performedSeconds: Int,
    val isIntervals: Boolean,
)

/** Minutes of one week, whole ones. */
data class CardioWeekMinutes(
    val weekStart: LocalDate,
    val performedMinutes: Int,
    /** Null when nothing was planned: only the performed minutes are shown (CA-58.10). */
    val plannedMinutes: Int?,
)

/** The Cardio section of the metrics (HU-58). */
data class CardioMetrics(
    /** From the first week with bicycle to the current one, or empty without records (CA-58.05). */
    val weeks: List<CardioWeekMinutes>,
    /** The count that makes the time grow (HU-56, CA-58.04). */
    val completedCount: Int,
    val stage: CardioStage,
) {
    /** Null while there is no bicycle recorded (CA-58.09). */
    val currentWeek: CardioWeekMinutes? get() = weeks.lastOrNull()
}
