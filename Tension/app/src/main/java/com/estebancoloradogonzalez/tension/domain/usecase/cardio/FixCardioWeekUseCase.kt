package com.estebancoloradogonzalez.tension.domain.usecase.cardio

import com.estebancoloradogonzalez.tension.domain.repository.CardioRepository
import javax.inject.Inject

/** Fixes the planned bicycle of the week that starts, if it is not fixed yet (HU-58, CA-58.06). */
class FixCardioWeekUseCase @Inject constructor(
    private val cardioRepository: CardioRepository,
) {
    suspend operator fun invoke() = cardioRepository.fixWeek()
}
