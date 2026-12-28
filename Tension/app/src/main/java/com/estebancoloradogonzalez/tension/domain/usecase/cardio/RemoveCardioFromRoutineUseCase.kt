package com.estebancoloradogonzalez.tension.domain.usecase.cardio

import com.estebancoloradogonzalez.tension.domain.repository.CardioRepository
import javax.inject.Inject

/** Takes the bicycle out of a routine; its records stay (HU-57, CA-57.07). */
class RemoveCardioFromRoutineUseCase @Inject constructor(
    private val cardioRepository: CardioRepository,
) {
    suspend operator fun invoke(routineVersionId: Long) {
        cardioRepository.removeFromRoutine(routineVersionId)
    }
}
