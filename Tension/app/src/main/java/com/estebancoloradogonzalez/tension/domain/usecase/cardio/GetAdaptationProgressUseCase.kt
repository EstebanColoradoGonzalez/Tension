package com.estebancoloradogonzalez.tension.domain.usecase.cardio

import com.estebancoloradogonzalez.tension.domain.model.AdaptationProgress
import com.estebancoloradogonzalez.tension.domain.repository.CardioRepository
import com.estebancoloradogonzalez.tension.domain.rules.CardioStageRule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** Progress of the adaptation, "3 de 6", or null once it is over (HU-56, CA-56.01). */
class GetAdaptationProgressUseCase @Inject constructor(
    private val cardioRepository: CardioRepository,
) {
    operator fun invoke(): Flow<AdaptationProgress?> =
        cardioRepository.observeCompletedCount().map(CardioStageRule::adaptationProgress)
}
