package com.estebancoloradogonzalez.tension.domain.usecase.cardio

import com.estebancoloradogonzalez.tension.domain.repository.CardioRepository
import javax.inject.Inject

/** The bicycle of a routine goes back to the time of its stage (HU-57, CA-57.04). */
class ResetCardioTimeUseCase @Inject constructor(
    private val cardioRepository: CardioRepository,
) {
    suspend operator fun invoke(routineVersionId: Long) {
        cardioRepository.resetToAutomaticTime(routineVersionId)
    }
}
