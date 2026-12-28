package com.estebancoloradogonzalez.tension.domain.usecase.session

import com.estebancoloradogonzalez.tension.domain.model.AddableExercise
import com.estebancoloradogonzalez.tension.domain.model.CardioExercise
import com.estebancoloradogonzalez.tension.domain.repository.CardioRepository
import com.estebancoloradogonzalez.tension.domain.repository.SessionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject

/**
 * The dictionary seen from the session, with those already in it marked (CA-43.01).
 *
 * The bicycle goes last, whatever the category of the day, and only while the session has none
 * (HU-57, CA-57.06, CA-57.11).
 */
class GetAddableExercisesUseCase @Inject constructor(
    private val sessionRepository: SessionRepository,
    private val cardioRepository: CardioRepository,
) {
    operator fun invoke(sessionId: Long): Flow<List<AddableExercise>> = combine(
        sessionRepository.getAddableExercises(sessionId),
        cardioRepository.observeAddableCardio(sessionId),
    ) { exercises, cardio -> exercises + cardio.map { it.toAddable() } }

    private fun CardioExercise.toAddable() = AddableExercise(
        exerciseId = exerciseId,
        name = name,
        equipmentSummary = equipmentSummary,
        muscleZonesSummary = "",
        isAlreadyInSession = false,
        isCardio = true,
    )
}
