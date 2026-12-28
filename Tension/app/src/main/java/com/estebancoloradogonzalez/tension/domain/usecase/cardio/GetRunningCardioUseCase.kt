package com.estebancoloradogonzalez.tension.domain.usecase.cardio

import com.estebancoloradogonzalez.tension.domain.model.SessionCardio
import com.estebancoloradogonzalez.tension.domain.repository.CardioRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/** The cardio whose countdown is running, or null (HU-55). */
class GetRunningCardioUseCase @Inject constructor(
    private val cardioRepository: CardioRepository,
) {
    operator fun invoke(): Flow<SessionCardio?> = cardioRepository.observeRunningCardio()
}
