package com.estebancoloradogonzalez.tension.domain.rules

import com.estebancoloradogonzalez.tension.domain.model.ProgressionClassification
import kotlin.math.abs

/**
 * Consecutive sessions of a pair that count for the raise **with the same working weight**, and that
 * weight (CA-60.02). `count = 0` means there is no streak, and then the weight is
 * irrelevant. The count never goes past [HypertrophyRangeRule.SESSIONS_TO_INCREASE]: a third
 * session with the same weight is still «2 de 2» (HU-60, RN-2).
 */
data class ConsolidationStreak(
    val count: Int,
    val weightKg: Double?,
) {
    companion object {
        val NONE = ConsolidationStreak(count = 0, weightKg = null)
    }
}

/** One registered set of a pair, in the order it was registered. */
data class RangeSet(
    val weightKg: Double,
    val reps: Int,
)

/** The single reading of a closed session of one pair (HU-53). */
data class SessionRangeReading(
    val classification: ProgressionClassification,
    /** The streak **after** this session. */
    val streak: ConsolidationStreak,
    /** See [HypertrophyRangeRule.workingWeight]. Zero without external load. */
    val workingWeightKg: Double,
    /** The working weight went up over the previous session of the pair. */
    val weightRaised: Boolean,
)

/**
 * What the close of a session tells the executant about the weight of one pair. Never a
 * number: how much to raise depends on the implement and the gym, and the executant decides it
 * (HU-54, CA-54.01, CA-54.02).
 */
sealed interface RangeSignal {
    /** «Es momento de subir el peso — tú eliges cuánto» (CA-54.01). */
    data class Increase(val streak: Int) : RangeSignal

    /** «Es momento de agregar lastre — tú eliges cuánto»: [Increase] without external load (CA-54.12). */
    data class AddExtraWeight(val streak: Int) : RangeSignal

    /** Consolidating the weight: «Consolidando — sesión n de 2 con 12 en la primera serie». */
    data class Consolidating(val streak: Int) : RangeSignal

    /** Inside the range, or a pair with no weight signal at all. Keep the weight. */
    data object InRange : RangeSignal
}

/** Live notice right after a set is registered (CA-54.04, CA-60.03). */
sealed interface SetRangeNotice {
    /**
     * «No llegaste a 8 repeticiones: este peso es demasiado alto. Baja el peso para la siguiente
     * serie». Only after **set 1** of the session (CA-54.04, CA-54.08).
     */
    data object LowerNextSet : SetRangeNotice

    /**
     * «12 repeticiones en la primera serie: esta sesión cuenta para subir el peso (n de 2)»,
     * while the session does not complete the count.
     */
    data class SessionCounts(val sessionNumber: Int) : SetRangeNotice

    /**
     * The session completes the count: «…en la próxima sesión toca subir el peso (2 de 2)», or
     * «…toca agregar lastre (2 de 2)» when [addBallast].
     */
    data class RaiseNextSession(val addBallast: Boolean) : SetRangeNotice
}

/**
 * Progression in the hypertrophy range (HU-46, HU-53): work with a weight that allows 8 clean
 * reps and build up to 12.
 *
 * Since HU-53 this rule holds **the single reading of the session** of the exercises of the
 * range, and since HU-60 the **first set** of the pair rules it, because it measures strength
 * without the fatigue of the exercise:
 *
 * - **The first set decides the raise.** 12 or more reps in it make the session count, whatever
 *   the other sets did. Two in a row with the same weight: raise.
 * - **Progressing is adding reps.** Gaining one rep in *any* set over the same set of the
 *   previous session, done with the same weight, is progression, even if another set lost one.
 *   The drop from set 1 to set 3 within a session is normal fatigue and is never read.
 * - **Adjusting the weight never punishes.** A lower working weight is «Peso ajustado» and
 *   becomes the new baseline. So is a session in which the mandatory lowering of HU-54 was
 *   applied, whatever its working weight (CA-54.06).
 *
 * The RIR never enters (CA-53.18), nor does the average weight. Isometric and
 * technical-failure exercises are **not** passed to this rule (CA-53.17).
 */
object HypertrophyRangeRule {

    const val RANGE_MIN = 8
    const val RANGE_MAX = 12
    const val SESSIONS_TO_INCREASE = 2

    private const val WEIGHT_TOLERANCE = 0.01

    /**
     * Working weight of a session of one pair: the weight of its **first set** (HU-60, RN-3).
     * With the mandatory lowering applied — [weightLowered] — that first weight was the
     * mistake, and the baseline is the last registered one (CA-60.09).
     */
    fun workingWeight(sets: List<RangeSet>, weightLowered: Boolean = false): Double {
        val set = if (weightLowered) sets.lastOrNull() else sets.firstOrNull()
        return set?.weightKg ?: 0.0
    }

    /**
     * The streak after a session whose first set of the pair is [firstSet]. Under 12 reps it
     * goes back to 0 (CA-60.07); with 12 or more it continues the one held by the same weight,
     * or starts at 1 with any other, higher or lower (CA-60.06). The close and the live notice
     * share it, so the two can never disagree.
     */
    private fun streakAfter(firstSet: RangeSet, previousStreak: ConsolidationStreak): ConsolidationStreak {
        if (firstSet.reps < RANGE_MAX) return ConsolidationStreak.NONE
        val continues = previousStreak.count > 0 && isSame(previousStreak.weightKg, firstSet.weightKg)
        val count = if (continues) (previousStreak.count + 1).coerceAtMost(SESSIONS_TO_INCREASE) else 1
        return ConsolidationStreak(count = count, weightKg = firstSet.weightKg)
    }

    /**
     * Reads a closed session of one pair against the previous session of the **same pair**.
     * The first condition that holds wins:
     *
     * 1. **Primera sesión** — [previous] is empty. It may already count (CA-60.04).
     * 2. **Peso ajustado** — [weightLowered], and then it never counts (CA-60.09); or the
     *    working weight went down, and then it may count with the new weight (CA-60.06).
     * 3. **Consolidación n de 2** — the first set reached 12 reps (CA-60.01).
     * 4. **Progresión** — the working weight went up, or a set gained reps over the same set of
     *    the previous session done with the same weight (CA-60.07).
     * 5. **Sin avance** — none of the above.
     *
     * The planned sets never enter: one registered set is enough, and the number of sets may
     * differ between the two sessions (CA-60.10). [previousWeightLowered] tells whether the
     * previous session applied the mandatory lowering, which moves its baseline.
     */
    fun readSession(
        current: List<RangeSet>,
        previous: List<RangeSet>,
        previousStreak: ConsolidationStreak,
        weightLowered: Boolean = false,
        previousWeightLowered: Boolean = false,
    ): SessionRangeReading {
        val working = workingWeight(current, weightLowered)
        val previousWorking = workingWeight(previous, previousWeightLowered)
        val hasPrevious = previous.isNotEmpty()
        val streak = current.firstOrNull()
            ?.takeUnless { weightLowered }
            ?.let { streakAfter(it, previousStreak) }
            ?: ConsolidationStreak.NONE
        val raised = hasPrevious && !weightLowered && isHigher(working, previousWorking)

        val classification = when {
            !hasPrevious -> ProgressionClassification.FIRST_SESSION
            weightLowered || isLower(working, previousWorking) -> ProgressionClassification.WEIGHT_ADJUSTED
            streak.count > 0 -> ProgressionClassification.CONSOLIDATION
            raised || gainedReps(current, previous) -> ProgressionClassification.PROGRESSION
            else -> ProgressionClassification.NO_PROGRESS
        }
        return SessionRangeReading(classification, streak, working, raised)
    }

    /** Whether any set gained reps over the one in its position, done with the same weight. */
    private fun gainedReps(current: List<RangeSet>, previous: List<RangeSet>): Boolean =
        current.zip(previous).any { (now, before) ->
            isSame(now.weightKg, before.weightKg) && now.reps > before.reps
        }

    /**
     * Signal of a closed session from the streak **after** it.
     *
     * «Consolidando» is shown for any pair with a streak of 1 (CA-60.05). At 2 de 2 the
     * raise is indicated — without a number (CA-54.01) — on a pair that can earn it
     * ([ExternalLoadRule.canEarnRaise]): with external load, raise the weight; without it, add
     * ballast (CA-54.12).
     */
    fun sessionSignal(
        streak: ConsolidationStreak,
        hasExternalLoad: Boolean,
        canEarnRaise: Boolean,
    ): RangeSignal = when {
        streak.count in 1 until SESSIONS_TO_INCREASE -> RangeSignal.Consolidating(streak.count)
        streak.count >= SESSIONS_TO_INCREASE && canEarnRaise -> raise(streak.count, hasExternalLoad)
        else -> RangeSignal.InRange
    }

    /**
     * What a pair carries into the session in course, for the indication next to its weight in
     * the session list and the preview (CA-54.01, CA-60.05). [raisePending] is the indication
     * **still** pending — not yet fulfilled in the session in course —; while it is, it wins
     * over the streak. Null when there is nothing to say.
     */
    fun carriedSignal(
        raisePending: Boolean,
        streak: Int,
        hasExternalLoad: Boolean,
        canEarnRaise: Boolean,
    ): RangeSignal? = when {
        raisePending && canEarnRaise -> raise(SESSIONS_TO_INCREASE, hasExternalLoad)
        streak in 1 until SESSIONS_TO_INCREASE -> RangeSignal.Consolidating(streak)
        else -> null
    }

    /**
     * Live notice for a set just registered (CA-54.04, CA-60.03).
     *
     * Under 8 reps it only speaks after **set 1** of the session — [isFirstSetOfSession] —, with
     * or without external load: that set is the one that reveals a weight too high (CA-54.04,
     * CA-54.12); sets 2 and 3 under 8 are fatigue (CA-54.08). Between 8 and 11 there is nothing
     * to say.
     *
     * With 12 or more it only speaks after the **first set of the pair** — [isFirstSetOfPair] —
     * on a pair that can earn a raise, and says where the session leaves the count. [streak] is
     * the one of the pair **before** the session in course.
     */
    @Suppress("LongParameterList")
    fun setNotice(
        reps: Int,
        weightKg: Double,
        isFirstSetOfSession: Boolean,
        isFirstSetOfPair: Boolean,
        streak: ConsolidationStreak,
        hasExternalLoad: Boolean,
        canEarnRaise: Boolean,
    ): SetRangeNotice? = when {
        reps < RANGE_MIN -> SetRangeNotice.LowerNextSet.takeIf { isFirstSetOfSession }
        reps < RANGE_MAX || !isFirstSetOfPair || !canEarnRaise -> null
        else -> {
            val count = streakAfter(RangeSet(weightKg, reps), streak).count
            if (count >= SESSIONS_TO_INCREASE) {
                SetRangeNotice.RaiseNextSession(addBallast = !hasExternalLoad)
            } else {
                SetRangeNotice.SessionCounts(count)
            }
        }
    }

    private fun raise(streak: Int, hasExternalLoad: Boolean): RangeSignal =
        if (hasExternalLoad) RangeSignal.Increase(streak) else RangeSignal.AddExtraWeight(streak)

    private fun isSame(a: Double?, b: Double): Boolean = a != null && abs(a - b) < WEIGHT_TOLERANCE

    private fun isHigher(a: Double, b: Double): Boolean = a - b >= WEIGHT_TOLERANCE

    private fun isLower(a: Double, b: Double): Boolean = b - a >= WEIGHT_TOLERANCE
}
