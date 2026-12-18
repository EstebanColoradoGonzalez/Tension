package com.estebancoloradogonzalez.tension.domain.rules

import com.estebancoloradogonzalez.tension.domain.model.ExerciseSessionData
import com.estebancoloradogonzalez.tension.domain.model.ProgressionClassification

/**
 * Classification of the exercises **outside** the 8–12 range — isometric and
 * technical-failure ones (CA-53.17) — and the plateau counter of every pair.
 *
 * The exercises of the range are read by `HypertrophyRangeRule.readSession` since HU-53. What
 * stays here keeps its classifications and labels («Progresando / Manteniendo / Regresando»),
 * compared by total seconds or reps against the previous session of the pair. The RIR no
 * longer decides any classification (CA-53.18): it only feeds its own alert.
 */
object ProgressionClassificationRule {

    const val ISOMETRIC_MASTERED_THRESHOLD = 45
    private const val WEIGHT_TOLERANCE = 0.01

    fun classify(
        current: ExerciseSessionData,
        previous: ExerciseSessionData?,
        isBodyweight: Boolean,
        isIsometric: Boolean,
    ): ProgressionClassification? {
        if (previous == null || previous.sets.isEmpty()) return null
        if (current.sets.isEmpty()) return null

        return when {
            isIsometric || isBodyweight -> byTotal(current.totalReps - previous.totalReps)
            else -> classifyStandard(current, previous)
        }
    }

    fun isIsometricMastered(current: ExerciseSessionData): Boolean {
        return current.setCount >= 4 &&
            current.sets.all { it.reps >= ISOMETRIC_MASTERED_THRESHOLD }
    }

    /**
     * Resolves the new progression status and counter after a session is closed.
     *
     * Since HU-40 the caller passes the status and the counter of one **(exercise,
     * equipment) pair**: they are attributes of the pair, because the weight handled with
     * one implement is not comparable to the weight handled with another.
     *
     * [plateauThreshold] is still the effective threshold of the **exercise**, resolved by
     * the caller through `PlateauThresholdRule` from the executant's base threshold and the
     * exercise's progression difficulty — the capacity to progress belongs to the movement,
     * not to the implement. It is only *compared against* each pair's counter. The
     * parameter is intentionally required: a default would let a new caller silently
     * inherit an implicit threshold.
     *
     * Since HU-53 the counter adds one **only** for a session in which no set gained reps —
     * «Sin avance», or «Mantenimiento»/«Regresión» outside the range — and any other reading
     * resets it: a progression, a consolidation, a raise or a «Peso ajustado» (CA-53.07). The
     * first session of a pair leaves the state untouched: there is nothing yet to stall.
     *
     * The counter is threshold-agnostic — it accumulates until it resets — so changing an
     * exercise's difficulty re-evaluates the condition without discarding what was already
     * accumulated.
     *
     * The status returned here is the status of the pair. The reading of the exercise —
     * whether it progresses, whether it plateaus — is derived from all its pairs by
     * [ProgressionConsolidationRule] and is never stored.
     */
    fun resolveNewProgressionState(
        currentStatus: String,
        currentCounter: Int,
        classification: ProgressionClassification?,
        isIsometric: Boolean,
        isMastered: Boolean,
        plateauThreshold: Int,
    ): Pair<String, Int> {
        if (isIsometric && isMastered) return "MASTERED" to 0
        if (classification == null) return currentStatus to currentCounter
        if (currentStatus == "MASTERED") return currentStatus to currentCounter

        return when (classification) {
            ProgressionClassification.FIRST_SESSION -> currentStatus to currentCounter

            ProgressionClassification.NO_PROGRESS,
            ProgressionClassification.MAINTENANCE,
            ProgressionClassification.REGRESSION,
            -> {
                val newCounter = currentCounter + 1
                val newStatus = when {
                    newCounter >= plateauThreshold -> "IN_PLATEAU"
                    else -> currentStatus
                }
                newStatus to newCounter
            }

            ProgressionClassification.PROGRESSION,
            ProgressionClassification.CONSOLIDATION,
            ProgressionClassification.WEIGHT_ADJUSTED,
            ProgressionClassification.POSITIVE_PROGRESSION,
            -> "IN_PROGRESSION" to 0
        }
    }

    /** Technical failure with external load: the reading of HU-10, without RIR. */
    private fun classifyStandard(
        current: ExerciseSessionData,
        previous: ExerciseSessionData,
    ): ProgressionClassification = when {
        isWeightLower(current.avgWeightKg, previous.avgWeightKg) ->
            ProgressionClassification.REGRESSION

        isWeightHigher(current.avgWeightKg, previous.avgWeightKg) ->
            ProgressionClassification.POSITIVE_PROGRESSION

        else -> byTotal(current.totalReps - previous.totalReps)
    }

    /** Isometric (seconds) and bodyweight (reps): only the total moves the reading. */
    private fun byTotal(diff: Int): ProgressionClassification = when {
        diff < 0 -> ProgressionClassification.REGRESSION
        diff > 0 -> ProgressionClassification.POSITIVE_PROGRESSION
        else -> ProgressionClassification.MAINTENANCE
    }

    private fun isWeightHigher(a: Double, b: Double): Boolean =
        a - b >= WEIGHT_TOLERANCE

    private fun isWeightLower(a: Double, b: Double): Boolean =
        b - a >= WEIGHT_TOLERANCE
}
