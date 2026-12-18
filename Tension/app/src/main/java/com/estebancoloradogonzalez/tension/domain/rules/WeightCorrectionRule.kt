package com.estebancoloradogonzalez.tension.domain.rules

/** Why a set cannot be saved with the weight it carries (HU-54). */
sealed interface SetLoadViolation {

    /**
     * The raise is pending and this is the first set of the pair in the session: it is only
     * saved above [masteredWeightKg] (CA-54.03). «Ya dominaste X: sube el peso…».
     */
    data class RaiseRequired(val masteredWeightKg: Double) : SetLoadViolation

    /**
     * The raise is pending on a pair without external load: its first set is only saved once
     * ballast was added with «Peso Añadido» (CA-54.12). «Ya dominas tu peso corporal…».
     */
    data object BallastRequired : SetLoadViolation

    /**
     * The first set of the session stayed under 8 reps with this pair: its second set is only
     * saved below [firstSetWeightKg] (CA-54.05). «Baja el peso: en la primera serie…».
     */
    data class LowerRequired(val firstSetWeightKg: Double) : SetLoadViolation
}

/** A set already registered in the session exercise, in the order it was registered. */
data class SessionSet(
    val equipmentTypeId: Long,
    val weightKg: Double,
    val reps: Int,
)

/**
 * Correcting the weight in the moment (HU-54): the two restrictions a set must meet to be
 * saved — registered or corrected — and when the session counts as having applied them.
 *
 * Until HU-54 no notice ever blocked a set (HU-46). These are the first two, and they look
 * only at the set that really tells something:
 *
 * - **Mandatory raise.** With the raise pending, the **first set of the pair** in the session
 *   is only saved with a weight above the mastered one. On a pair without external load the
 *   raise is to add ballast, so that set is only saved after a set with «Peso Añadido» and
 *   ballast above 0 — which is another pair, and is exactly how the raise is fulfilled.
 * - **Mandatory lowering.** When **set 1** of the session stays under 8 reps, the **second set
 *   of the same pair** is only saved with a lower weight. Sets 2 and 3 under 8 are normal
 *   fatigue and are never read (CA-54.08); another implement starts its own history (RN-9).
 *
 * Weights are compared in canonical kilograms with the tolerance of [HypertrophyRangeRule]:
 * whatever unit each one was captured in, the comparison is on the real load (CA-54.10).
 * Without external load there is no weight to lower, so set 1 only warns (CA-54.12). Isometric
 * and technical-failure exercises are outside the 8–12 range and none of this applies
 * (CA-54.16).
 */
object WeightCorrectionRule {

    private const val WEIGHT_TOLERANCE = 0.01

    /**
     * The violation of the set about to be saved, or null when it may be saved.
     *
     * [earlierSets] are the sets of the same session exercise registered **before** this one —
     * when correcting, the ones before the corrected set —, so the first of them is set 1 of
     * the session. [raisePending] and [masteredWeightKg] are the persisted state of the pair of
     * [equipmentTypeId]; [addedWeightEquipmentTypeId] is the id of «Peso Añadido» when the
     * exercise admits it.
     */
    @Suppress("LongParameterList")
    fun check(
        inRange: Boolean,
        weightKg: Double,
        equipmentTypeId: Long,
        hasExternalLoad: Boolean,
        earlierSets: List<SessionSet>,
        raisePending: Boolean,
        masteredWeightKg: Double?,
        addedWeightEquipmentTypeId: Long?,
    ): SetLoadViolation? {
        if (!inRange) return null
        val earlierOfPair = earlierSets.count { it.equipmentTypeId == equipmentTypeId }

        if (raisePending && earlierOfPair == 0) {
            if (hasExternalLoad) {
                val mastered = masteredWeightKg ?: 0.0
                if (!isHigher(weightKg, mastered)) return SetLoadViolation.RaiseRequired(mastered)
            } else if (!ballastAdded(earlierSets, addedWeightEquipmentTypeId)) {
                return SetLoadViolation.BallastRequired
            }
        }

        val firstSet = earlierSets.firstOrNull() ?: return null
        val isSecondOfPairAfterShortFirst = hasExternalLoad &&
            earlierOfPair == 1 &&
            firstSet.equipmentTypeId == equipmentTypeId &&
            firstSet.reps < HypertrophyRangeRule.RANGE_MIN
        return if (isSecondOfPairAfterShortFirst && !isLower(weightKg, firstSet.weightKg)) {
            SetLoadViolation.LowerRequired(firstSet.weightKg)
        } else {
            null
        }
    }

    /**
     * Whether the session applied the mandatory lowering to the pair (CA-54.06): set 1 of the
     * session was this pair's, with external load and under 8 reps, and the pair has a second
     * set — which, by [check], was lower. Such a session is «Peso ajustado».
     */
    fun appliedLowering(
        sessionSets: List<SessionSet>,
        equipmentTypeId: Long,
        hasExternalLoad: Boolean,
    ): Boolean {
        val first = sessionSets.firstOrNull() ?: return false
        return hasExternalLoad &&
            first.equipmentTypeId == equipmentTypeId &&
            first.reps < HypertrophyRangeRule.RANGE_MIN &&
            sessionSets.count { it.equipmentTypeId == equipmentTypeId } >= 2
    }

    /**
     * Whether the raise of a pair is still pending given the sets of the session so far
     * (CA-54.01, CA-54.03, CA-54.12).
     *
     * A pair with external load fulfils it with its first set in the session, which [check]
     * only lets through above the mastered weight. A pair without external load fulfils it
     * with a set with «Peso Añadido» and ballast above 0.
     */
    fun isRaiseStillPending(
        raisePending: Boolean,
        hasExternalLoad: Boolean,
        equipmentTypeId: Long,
        sessionSets: List<SessionSet>,
        addedWeightEquipmentTypeId: Long?,
    ): Boolean = raisePending && if (hasExternalLoad) {
        sessionSets.none { it.equipmentTypeId == equipmentTypeId }
    } else {
        !ballastAdded(sessionSets, addedWeightEquipmentTypeId)
    }

    /** A set with «Peso Añadido» and ballast above 0 among [sets]. */
    fun ballastAdded(sets: List<SessionSet>, addedWeightEquipmentTypeId: Long?): Boolean =
        addedWeightEquipmentTypeId != null &&
            sets.any { it.equipmentTypeId == addedWeightEquipmentTypeId && it.weightKg > 0.0 }

    private fun isHigher(a: Double, b: Double): Boolean = a - b >= WEIGHT_TOLERANCE

    private fun isLower(a: Double, b: Double): Boolean = b - a >= WEIGHT_TOLERANCE
}
