package com.estebancoloradogonzalez.tension.domain.usecase.cardio

import com.estebancoloradogonzalez.tension.domain.model.CardioMetrics
import com.estebancoloradogonzalez.tension.domain.repository.CardioRepository
import com.estebancoloradogonzalez.tension.domain.rules.CardioStageRule
import com.estebancoloradogonzalez.tension.domain.rules.CardioWeekRule
import com.estebancoloradogonzalez.tension.domain.util.CurrentDateProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onStart
import javax.inject.Inject

/**
 * The Cardio section of the metrics (HU-58). It follows the closed sessions and the change of day,
 * and fixes the week first: after restoring a backup it may be the first one to need it.
 */
class GetCardioMetricsUseCase @Inject constructor(
    private val cardioRepository: CardioRepository,
    private val currentDateProvider: CurrentDateProvider,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(): Flow<CardioMetrics> = currentDateProvider.dateFlow().flatMapLatest { today ->
        combine(
            cardioRepository.observeWeekPlans(),
            cardioRepository.observeDone(),
            cardioRepository.observeCompletedCount(),
        ) { plans, done, completed ->
            CardioMetrics(
                weeks = CardioWeekRule.evolution(plans, done, today),
                completedCount = completed,
                stage = CardioStageRule.stageOf(completed),
            )
        }.onStart { cardioRepository.fixWeek() }
    }
}
