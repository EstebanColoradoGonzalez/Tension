package com.estebancoloradogonzalez.tension.domain.usecase.cardio

import com.estebancoloradogonzalez.tension.domain.repository.CardioRepository
import javax.inject.Inject

/** Starts the countdown of the session's cardio. There is no pause: only start and stop (RN-5). */
class StartCardioUseCase @Inject constructor(
    private val cardioRepository: CardioRepository,
) {
    suspend operator fun invoke(sessionId: Long) = cardioRepository.startCountdown(sessionId)
}
