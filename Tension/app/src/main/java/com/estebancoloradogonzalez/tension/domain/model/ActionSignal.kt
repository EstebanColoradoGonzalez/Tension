package com.estebancoloradogonzalez.tension.domain.model

sealed interface ActionSignal {
    /**
     * «Es momento de subir el peso — tú eliges cuánto»: earned by [streak] consecutive
     * consolidation sessions with the same weight. Never with a number (HU-54, CA-54.01).
     */
    data class IncreaseLoad(val streak: Int) : ActionSignal
    data object ProgressInReps : ActionSignal
    data class MaintainLoad(val message: String) : ActionSignal
    data class BodyweightSignal(val totalReps: Int, val diff: Int?) : ActionSignal
    data class IsometricSignal(val setCount: Int, val avgSeconds: Int) : ActionSignal
    data object IsometricMastered : ActionSignal
    data object FirstSession : ActionSignal

    /**
     * «Es momento de agregar lastre — tú eliges cuánto»: a bodyweight pair that admits «Peso
     * Añadido», after [streak] consolidation sessions (CA-54.12).
     */
    data class AddExtraWeight(val streak: Int) : ActionSignal

    /**
     * Consolidating the weight (HU-60, CA-60.05): the session is number [streak] of the two
     * with 12 reps in the first set.
     */
    data class Consolidating(val streak: Int) : ActionSignal

    /** Inside the 8–12 range: keep the weight. */
    data object WithinRange : ActionSignal
}
