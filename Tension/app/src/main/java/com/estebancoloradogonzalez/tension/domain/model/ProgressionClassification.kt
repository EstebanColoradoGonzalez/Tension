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
 *
 * A **session with advance** — what the slow-progression alert, Metrics and the muscle-group
 * trend count (CA-53.10, CA-53.12) — is [PROGRESSION], [CONSOLIDATION] or
 * [POSITIVE_PROGRESSION]. [FIRST_SESSION] and [WEIGHT_ADJUSTED] are **neutral**: out of the
 * numerator, the denominator and the minimum of the window (RN-9). The counting queries of
 * `SessionExerciseDao` hold that definition, because it is applied in SQL.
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
}
