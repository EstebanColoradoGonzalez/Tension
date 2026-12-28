package com.estebancoloradogonzalez.tension.domain.usecase.cardio

import com.estebancoloradogonzalez.tension.domain.repository.CardioRepository
import com.estebancoloradogonzalez.tension.domain.rules.CustomCardioTimeRule
import javax.inject.Inject

/** Sets the time of the bicycle of a routine, final until it is changed (HU-57, CA-57.01, CA-57.02). */
class SetCustomCardioTimeUseCase @Inject constructor(
    private val cardioRepository: CardioRepository,
) {
    suspend operator fun invoke(routineVersionId: Long, minutes: Int) {
        require(CustomCardioTimeRule.isValid(minutes)) { "Cardio time must be 5 to 60 minutes in steps of 5" }
        cardioRepository.setCustomTime(routineVersionId, CustomCardioTimeRule.toSeconds(minutes))
    }
}
