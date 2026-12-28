package com.estebancoloradogonzalez.tension.ui.cardio

import com.estebancoloradogonzalez.tension.domain.model.CardioProgress

data class CardioCountdownUiState(
    val isLoading: Boolean = true,
    /** Null when the session has no cardio. */
    val progress: CardioProgress? = null,
    /**
     * Time it had when the executant pressed stop, while the question is open. It is what gets
     * saved, even though the countdown goes on meanwhile (CA-55.06).
     */
    val stopElapsedSeconds: Int? = null,
    val showNotificationsOffNotice: Boolean = false,
)

/** One-shot events of the countdown; the screen resolves the message. */
sealed interface CardioCountdownEvent {
    /** The session is no longer in progress. */
    data object StartFailed : CardioCountdownEvent

    /** The time could not be stored: the countdown goes on. */
    data object StopFailed : CardioCountdownEvent
}
