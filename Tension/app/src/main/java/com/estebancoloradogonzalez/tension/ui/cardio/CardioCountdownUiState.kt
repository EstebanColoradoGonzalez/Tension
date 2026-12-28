package com.estebancoloradogonzalez.tension.ui.cardio

import com.estebancoloradogonzalez.tension.domain.model.AdaptationProgress
import com.estebancoloradogonzalez.tension.domain.model.CardioPrescription
import com.estebancoloradogonzalez.tension.domain.model.CardioProgress
import com.estebancoloradogonzalez.tension.domain.model.CardioType
import com.estebancoloradogonzalez.tension.domain.rules.IntervalMoment
import com.estebancoloradogonzalez.tension.domain.rules.IntervalsRule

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
    /** Null once the adaptation is over (HU-56, CA-56.01). */
    val adaptation: AdaptationProgress? = null,
    /** Choice before starting. The prescribed session comes preselected (CA-56.05). */
    val isIntervalsSelected: Boolean = false,
) {
    /** The other option of the selector. Null when there is nothing to choose (CA-56.05). */
    val intervalsOption: CardioPrescription?
        get() = progress?.cardio
            ?.takeIf { it.canChooseIntervals }
            ?.let { IntervalsRule.applyTo(it.prescription) }

    /** What the screen shows: the choice while it is open, what is being done afterwards. */
    val shownPrescription: CardioPrescription?
        get() = intervalsOption?.takeIf { isIntervalsSelected } ?: progress?.cardio?.prescription

    /** Time left of what is shown: before starting, the whole of what is chosen. */
    val shownRemainingSeconds: Int
        get() = ((shownPrescription?.plannedSeconds ?: 0) - (progress?.elapsedSeconds ?: 0)).coerceAtLeast(0)

    /** Phase in progress. Null unless the intervals are running (CA-56.06). */
    val intervalMoment: IntervalMoment?
        get() = progress
            ?.takeIf { it.cardio.isRunning && it.cardio.prescription.type == CardioType.INTERVALS }
            ?.let { IntervalsRule.momentAt(it.elapsedSeconds) }
}

/** One-shot events of the countdown; the screen resolves the message. */
sealed interface CardioCountdownEvent {
    /** The session is no longer in progress. */
    data object StartFailed : CardioCountdownEvent

    /** The time could not be stored: the countdown goes on. */
    data object StopFailed : CardioCountdownEvent
}
