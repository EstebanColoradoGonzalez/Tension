package com.estebancoloradogonzalez.tension.domain.usecase.cardio

import com.estebancoloradogonzalez.tension.domain.repository.CardioRepository
import javax.inject.Inject

/** Takes out the bicycle the executant added to the session of today (HU-57, CA-57.06). */
class RemoveCardioFromSessionUseCase @Inject constructor(
    private val cardioRepository: CardioRepository,
) {
    suspend operator fun invoke(sessionId: Long) {
        cardioRepository.removeFromSession(sessionId)
    }
}
