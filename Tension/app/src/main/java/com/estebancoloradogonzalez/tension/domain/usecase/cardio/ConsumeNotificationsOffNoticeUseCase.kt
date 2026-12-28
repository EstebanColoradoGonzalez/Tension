package com.estebancoloradogonzalez.tension.domain.usecase.cardio

import com.estebancoloradogonzalez.tension.domain.repository.CardioRepository
import javax.inject.Inject

/** Whether to tell, this once, that the time left is not visible outside the app (CA-55.15). */
class ConsumeNotificationsOffNoticeUseCase @Inject constructor(
    private val cardioRepository: CardioRepository,
) {
    suspend operator fun invoke(): Boolean = cardioRepository.consumeNotificationsOffNotice()
}
