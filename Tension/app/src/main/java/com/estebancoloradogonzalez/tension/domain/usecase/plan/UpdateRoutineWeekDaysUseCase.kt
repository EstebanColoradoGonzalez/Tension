package com.estebancoloradogonzalez.tension.domain.usecase.plan

import com.estebancoloradogonzalez.tension.domain.model.WeekDay
import com.estebancoloradogonzalez.tension.domain.repository.WeekDayRepository
import javax.inject.Inject

/**
 * Fija los días de la semana que ejecutan una rutina.
 *
 * Es la edición **permanente** de la relación día → rutina, distinta de la reasignación
 * temporal de una sesión: aquí el plan sí cambia, y el cambio persiste.
 *
 * Una rutina puede ocupar varios días. Un día ocupa una sola rutina, de modo que asignar un
 * día que pertenecía a otra rutina lo mueve; el día liberado queda de descanso hasta que
 * alguien lo reclame.
 */
class UpdateRoutineWeekDaysUseCase @Inject constructor(
    private val weekDayRepository: WeekDayRepository,
) {
    suspend operator fun invoke(routineId: Long, weekDays: Set<WeekDay>) {
        weekDayRepository.setRoutineWeekDays(routineId, weekDays)
    }
}
