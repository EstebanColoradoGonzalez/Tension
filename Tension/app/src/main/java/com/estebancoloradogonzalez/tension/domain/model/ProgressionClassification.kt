package com.estebancoloradogonzalez.tension.domain.model

/**
 * How one session of an (exercise, implement) pair reads against the previous one.
 *
 * Since HU-53 the exercises of the 8–12 range have a **single reading** of the session
 * (`HypertrophyRangeRule.readSession`), with five values applied in this precedence:
 * [FIRST_SESSION], [WEIGHT_ADJUSTED], [CONSOLIDATION], [PROGRESSION], [NO_PROGRESS].
 *
 * [POSITIVE_PROGRESSION], [MAINTENANCE] and [REGRESSION] — the reading of HU-10 — survive
 * **only** for isometric and technical-failure exercises, which stay outside the range and
 * keep their classifications (CA-53.17).
 */
enum class ProgressionClassification {
    /** No previous session of the pair: nothing to compare against. Neutral. */
    FIRST_SESSION,

    /** The working weight went down — asked by the app or decided by the executant. Neutral. */
    WEIGHT_ADJUSTED,

    /** 12 or more reps in every planned set, with the working weight: «Consolidación n de 4». */
    CONSOLIDATION,

    /** The weight went up, or at least one set gained reps over the same set before. */
    PROGRESSION,

    /** None of the above: no set gained reps. Feeds the plateau counter. */
    NO_PROGRESS,

    POSITIVE_PROGRESSION,
    MAINTENANCE,
    REGRESSION,
    ;

    /** A **session with advance** for the slow-progression alert and Metrics (CA-53.10). */
    val isAdvance: Boolean
        get() = this == PROGRESSION || this == CONSOLIDATION || this == POSITIVE_PROGRESSION

    /** Counts neither for nor against: out of numerator, denominator and minimum (RN-9). */
    val isNeutral: Boolean
        get() = this == FIRST_SESSION || this == WEIGHT_ADJUSTED
}
