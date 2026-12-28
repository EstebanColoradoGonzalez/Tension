package com.estebancoloradogonzalez.tension.domain.rules

import com.estebancoloradogonzalez.tension.domain.model.AdaptationProgress
import com.estebancoloradogonzalez.tension.domain.model.CardioStage
import com.estebancoloradogonzalez.tension.domain.model.CardioTimes

/**
 * The dose of the bicycle grows with the completed bicycles, never with the calendar (HU-56,
 * CA-56.01, CA-56.04, RN-1). A time set by the executant prevails over every stage (HU-57, CA-57.02).
 */
object CardioStageRule {

    const val COMPLETED_FOR_FULL_PACE = 6
    const val COMPLETED_FOR_INTERVALS = 10

    fun stageOf(completed: Int): CardioStage = when {
        completed >= COMPLETED_FOR_INTERVALS -> CardioStage.FULL_PACE_WITH_INTERVALS
        completed >= COMPLETED_FOR_FULL_PACE -> CardioStage.FULL_PACE
        else -> CardioStage.ADAPTATION
    }

    /** Time of a routine in [stage]. Null when it has no bicycle there (CA-56.02). */
    fun plannedSeconds(stage: CardioStage, times: CardioTimes): Int? = times.customSeconds
        ?: if (stage == CardioStage.ADAPTATION) times.adaptationSeconds else times.fullPaceSeconds

    fun areIntervalsUnlocked(stage: CardioStage): Boolean = stage == CardioStage.FULL_PACE_WITH_INTERVALS

    /** Whether a routine that [allowsIntervals] offers them now. Not with a custom time (CA-57.09). */
    fun offersIntervals(
        stage: CardioStage,
        allowsIntervals: Boolean,
        times: CardioTimes,
    ): Boolean = allowsIntervals && areIntervalsUnlocked(stage) && !times.isCustom

    /** The stage entered between two counts, or null if it is still the same (CA-56.04). */
    fun stageReached(completedBefore: Int, completedAfter: Int): CardioStage? =
        stageOf(completedAfter).takeIf { it != stageOf(completedBefore) }

    /** Progress of the adaptation, or null once it is over. */
    fun adaptationProgress(completed: Int): AdaptationProgress? =
        AdaptationProgress(completed, COMPLETED_FOR_FULL_PACE)
            .takeIf { stageOf(completed) == CardioStage.ADAPTATION }
}
