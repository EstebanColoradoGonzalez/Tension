package com.estebancoloradogonzalez.tension.data.repository

import com.estebancoloradogonzalez.tension.data.local.dao.CardioDao
import com.estebancoloradogonzalez.tension.data.local.dao.toDomain
import com.estebancoloradogonzalez.tension.data.local.entity.CardioWeekEntity
import com.estebancoloradogonzalez.tension.data.local.entity.CardioWeekRoutineEntity
import com.estebancoloradogonzalez.tension.domain.rules.CardioStageRule
import com.estebancoloradogonzalez.tension.domain.rules.CardioWeekRule
import com.estebancoloradogonzalez.tension.domain.rules.IntervalsRule
import kotlinx.coroutines.flow.first
import java.time.LocalDate

/**
 * Fixes the planned bicycle of each week, once and forever (HU-58, CA-58.06).
 *
 * Nothing runs on Monday with the application closed, but nothing changes either. So it is enough
 * to fix the week **before** whatever could alter it: closing a session, editing the bicycle, the
 * days or the routines of the plan. Each repository that does so calls it first, inside its own
 * transaction. Like [OneRmRecordWriter], it is a plain class without state, not a Hilt binding.
 */
class CardioWeekWriter(
    private val cardioDao: CardioDao,
) {

    /** Fixes every week up to the one of [today] that is not fixed yet. Usually none. */
    suspend fun fixUpTo(today: LocalDate) {
        val lastFixed = cardioDao.getLastFixedWeek()?.let(LocalDate::parse)
        val weeks = CardioWeekRule.weeksToFix(lastFixed, today)
        if (weeks.isEmpty()) return

        val days = cardioDao.getPlanDays().map { it.toDomain() }
        val stage = CardioStageRule.stageOf(
            cardioDao.observeCompletedCount(IntervalsRule.TOTAL_SECONDS).first(),
        )
        weeks.forEach { week ->
            val weekStart = week.weekStart.toString()
            cardioDao.insertWeek(CardioWeekEntity(weekStart))
            cardioDao.insertWeekRoutines(
                CardioWeekRule.planOf(days, stage, week.fromIsoDay).map { routine ->
                    CardioWeekRoutineEntity(
                        weekStart = weekStart,
                        routineId = routine.routineId,
                        dayCount = routine.dayCount,
                        plannedSeconds = routine.plannedSeconds,
                    )
                },
            )
        }
    }
}
