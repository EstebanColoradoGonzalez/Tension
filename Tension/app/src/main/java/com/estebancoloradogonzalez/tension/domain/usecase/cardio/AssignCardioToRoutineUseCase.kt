package com.estebancoloradogonzalez.tension.domain.usecase.cardio

import com.estebancoloradogonzalez.tension.domain.repository.CardioRepository
import com.estebancoloradogonzalez.tension.domain.repository.ExerciseRepository
import com.estebancoloradogonzalez.tension.domain.rules.MovementCategoryRule
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/** Closes a routine of any category with the bicycle (HU-57, CA-57.05). */
class AssignCardioToRoutineUseCase @Inject constructor(
    private val cardioRepository: CardioRepository,
    private val exerciseRepository: ExerciseRepository,
) {
    suspend operator fun invoke(routineVersionId: Long, exerciseId: Long) {
        val category = exerciseRepository.getExerciseById(exerciseId).first()?.movementCategory
        require(MovementCategoryRule.closesAnyRoutine(category)) { "Only a cardio exercise can close a routine" }
        cardioRepository.assignToRoutine(routineVersionId, exerciseId)
    }
}
