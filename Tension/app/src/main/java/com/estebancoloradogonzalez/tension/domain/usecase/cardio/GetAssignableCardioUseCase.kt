package com.estebancoloradogonzalez.tension.domain.usecase.cardio

import com.estebancoloradogonzalez.tension.domain.model.CardioExercise
import com.estebancoloradogonzalez.tension.domain.repository.CardioRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/** The bicycles a routine can take: none once it has one (HU-57, CA-57.05, CA-57.11). */
class GetAssignableCardioUseCase @Inject constructor(
    private val cardioRepository: CardioRepository,
) {
    operator fun invoke(routineVersionId: Long): Flow<List<CardioExercise>> =
        cardioRepository.observeAssignableCardio(routineVersionId)
}
