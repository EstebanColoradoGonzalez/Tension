package com.estebancoloradogonzalez.tension.domain.model

/**
 * Concrete next step an alert proposes. Every alert carries one: an alert that only
 * describes a problem leaves the executant to interpret the signal and decide the
 * action, which is the work the system exists to do.
 */
enum class SuggestedActionKind {
    INCREASE_LOAD_SLIGHTLY,
    SWITCH_TO_SLOT_ALTERNATIVE,

    /** Plateau, action 1 (CA-53.08): rest, technique and effort. */
    REVIEW_REST_TECHNIQUE_EFFORT,

    /** Plateau, action 2: one step down and rebuild 8 → 12. Never with a number. */
    LOWER_WEIGHT_AND_REBUILD,

    /** Plateau, action 3: the alternative of the slot, only when it has one. */
    TRY_SLOT_ALTERNATIVE,
    REDUCE_VOLUME,
    LEAVE_REPS_IN_RESERVE,
    INCREASE_LOAD_FOR_STIMULUS,
    RESUME_MODULE,
    INCREASE_WEEKLY_FREQUENCY,
    REVIEW_TECHNIQUE,
}
