package com.estebancoloradogonzalez.tension.domain.usecase.cardio

import com.estebancoloradogonzalez.tension.domain.model.CardioPrescription
import com.estebancoloradogonzalez.tension.domain.repository.CardioRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/** The bicycle that closes a routine version, for the plan and the preview (HU-55, CA-55.03). */
class GetPlanCardioUseCase @Inject constructor(
    private val cardioRepository: CardioRepository,
) {
    operator fun invoke(routineVersionId: Long): Flow<CardioPrescription?> =
        cardioRepository.observePlanCardio(routineVersionId)
}
