package com.estebancoloradogonzalez.tension.domain.usecase.cardio

import com.estebancoloradogonzalez.tension.domain.repository.CardioRepository
import com.estebancoloradogonzalez.tension.domain.rules.CardioCountdownRule
import com.estebancoloradogonzalez.tension.domain.rules.CountdownStatus
import com.estebancoloradogonzalez.tension.domain.util.MonotonicClock
import javax.inject.Inject

/**
 * Seconds of cardio that skipping the day would throw away: the recorded ones or those of the
 * countdown in progress (HU-55, CA-55.11). Null when there is nothing to lose.
 */
class GetCardioAtRiskUseCase @Inject constructor(
    private val cardioRepository: CardioRepository,
    private val clock: MonotonicClock,
) {
    suspend operator fun invoke(): Int? {
        cardioRepository.settle()
        val cardio = cardioRepository.getCardioOfActiveSession() ?: return null
        cardio.performedSeconds?.let { return it }
        val start = cardio.countdownStart ?: return null
        val plannedSeconds = cardio.prescription.plannedSeconds
        return when (val status = CardioCountdownRule.status(start, clock.now(), plannedSeconds)) {
            is CountdownStatus.Running -> status.elapsedSeconds
            CountdownStatus.Finished -> plannedSeconds
            CountdownStatus.Lost -> null
        }
    }
}
