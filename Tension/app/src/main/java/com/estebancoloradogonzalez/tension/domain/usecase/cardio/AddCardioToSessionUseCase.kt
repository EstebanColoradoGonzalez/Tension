package com.estebancoloradogonzalez.tension.domain.usecase.cardio

import com.estebancoloradogonzalez.tension.domain.repository.CardioRepository
import com.estebancoloradogonzalez.tension.domain.repository.ExerciseRepository
import com.estebancoloradogonzalez.tension.domain.rules.MovementCategoryRule
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/** Adds the bicycle to the session of today only; the plan does not change (HU-57, CA-57.06). */
class AddCardioToSessionUseCase @Inject constructor(
    private val cardioRepository: CardioRepository,
    private val exerciseRepository: ExerciseRepository,
) {
    suspend operator fun invoke(sessionId: Long, exerciseId: Long) {
        val category = exerciseRepository.getExerciseById(exerciseId).first()?.movementCategory
        require(MovementCategoryRule.closesAnyRoutine(category)) { "Only a cardio exercise can close a session" }
        cardioRepository.addToSession(sessionId, exerciseId)
    }
}
