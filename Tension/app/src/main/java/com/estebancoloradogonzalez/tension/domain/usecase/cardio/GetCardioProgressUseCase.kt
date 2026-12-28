package com.estebancoloradogonzalez.tension.domain.usecase.cardio

import com.estebancoloradogonzalez.tension.domain.model.CardioProgress
import com.estebancoloradogonzalez.tension.domain.model.SessionCardio
import com.estebancoloradogonzalez.tension.domain.repository.CardioRepository
import com.estebancoloradogonzalez.tension.domain.rules.CardioCountdownRule
import com.estebancoloradogonzalez.tension.domain.rules.CountdownStatus
import com.estebancoloradogonzalez.tension.domain.util.MonotonicClock
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

/**
 * The cardio of a session, re-emitted every second while its countdown runs (HU-55, CA-55.04).
 *
 * The service is what ends the countdown, because it is the one that sounds the alert. If the
 * system took the service away, whoever is watching this flow closes the countdown after a short
 * grace period, so the screen never stays at 00:00 (CA-55.14).
 */
class GetCardioProgressUseCase @Inject constructor(
    private val cardioRepository: CardioRepository,
    private val clock: MonotonicClock,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(sessionId: Long): Flow<CardioProgress?> =
        cardioRepository.observeSessionCardio(sessionId).flatMapLatest { cardio -> progressOf(cardio) }

    private fun progressOf(cardio: SessionCardio?): Flow<CardioProgress?> = flow {
        val start = cardio?.countdownStart
        if (cardio == null || start == null) {
            emit(cardio?.let { CardioProgress(it) })
            return@flow
        }
        val plannedSeconds = cardio.prescription.plannedSeconds
        while (true) {
            val now = clock.now()
            val status = CardioCountdownRule.status(start, now, plannedSeconds)
            if (status !is CountdownStatus.Running) {
                emit(CardioProgress(cardio, plannedSeconds))
                delay(SETTLE_GRACE_MILLIS)
                cardioRepository.settle()
                return@flow
            }
            emit(CardioProgress(cardio, status.elapsedSeconds))
            delay(CardioCountdownRule.millisToNextSecond(start, now))
        }
    }

    private companion object {
        /** Time the service has to end the countdown and sound the alert by itself. */
        const val SETTLE_GRACE_MILLIS = 2_000L
    }
}
