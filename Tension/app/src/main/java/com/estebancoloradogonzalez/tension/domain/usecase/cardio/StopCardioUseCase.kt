package com.estebancoloradogonzalez.tension.domain.usecase.cardio

import com.estebancoloradogonzalez.tension.domain.repository.CardioRepository
import com.estebancoloradogonzalez.tension.domain.rules.CardioCountdownRule
import javax.inject.Inject

/**
 * Stops the countdown with the time it had when the executant pressed stop (HU-55, CA-55.06).
 *
 * From one minute up the time is recorded and the cardio is done; below it nothing is recorded
 * and the bicycle can start again (CA-55.13).
 */
class StopCardioUseCase @Inject constructor(
    private val cardioRepository: CardioRepository,
) {
    suspend operator fun invoke(sessionId: Long, elapsedSeconds: Int) {
        if (CardioCountdownRule.isRecordable(elapsedSeconds)) {
            cardioRepository.saveElapsed(sessionId, elapsedSeconds)
        } else {
            cardioRepository.discardCountdown(sessionId)
        }
    }
}
