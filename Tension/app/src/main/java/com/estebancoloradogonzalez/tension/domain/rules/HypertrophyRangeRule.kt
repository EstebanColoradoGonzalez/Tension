package com.estebancoloradogonzalez.tension.domain.rules

import com.estebancoloradogonzalez.tension.domain.model.ProgressionClassification
import kotlin.math.abs

/**
 * Consecutive consolidation sessions of a pair **with the same working weight**, and that
 * weight (HU-53, CA-53.03). `count = 0` means there is no streak, and then the weight is
 * irrelevant. The count never goes past [HypertrophyRangeRule.SESSIONS_TO_INCREASE]: a fifth
 * consolidation with the same weight is still «4 de 4» (CA-53.04).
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
    /** Weight of the last registered set (RN-2). Zero without external load. */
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

    /** Consolidating the weight: «Consolidando — sesión n de 4 con 12 en todas las series». */
    data class Consolidating(val streak: Int) : RangeSignal

    /** Inside the range, or a pair with no weight signal at all. Keep the weight. */
    data object InRange : RangeSignal
}

/** Live notice right after a set is registered (CA-53.14, CA-54.04, CA-54.09). */
sealed interface SetRangeNotice {
    /**
     * «No llegaste a 8 repeticiones: este peso es demasiado alto. Baja el peso para la siguiente
     * serie». Only after **set 1** of the session (CA-54.04, CA-54.08).
     */
    data object LowerNextSet : SetRangeNotice

    /**
     * «12 repeticiones: si todas las series llegan a 12, esta sesión cuenta para subir el peso
     * (n de 4)», or just «12 repeticiones» when [sessionNumber] is null — the first session of
     * the pair, or a weight below the previous one, never adds to the streak.
     */
    data class TwelveReps(val sessionNumber: Int?) : SetRangeNotice

    /**
     * The set that completes the fourth consolidation session (CA-54.09): «Es momento de subir
     * el peso — tú eliges cuánto», or «…agregar lastre…» when [addBallast].
     */
    data class RaiseDue(val addBallast: Boolean) : SetRangeNotice
}

/**
 * Progression in the hypertrophy range (HU-46, HU-53): work with a weight that allows 8 clean
 * reps and build up to 12.
 *
 * Since HU-53 this rule holds **the single reading of the session** of the exercises of the
 * range. It replaces two readings that contradicted each other — the classification of HU-10
 * (total reps, average weight, RIR) and the majority reading of HU-46 — with three ideas:
 *
 * - **Progressing is adding reps.** With the same working weight, gaining one rep in *any*
 *   set over the same set of the previous session is progression, even if another set lost
 *   one. The drop from set 1 to set 3 within a session is normal fatigue and is never read.
 * - **Consolidating is mastering the weight.** A session counts for the streak only if
 *   **every** planned set reached 12 with the working weight. Four in a row: raise.
 * - **Adjusting the weight never punishes.** Any drop of the working weight is «Peso
 *   ajustado» and becomes the new baseline. So is a session in which the mandatory lowering of
 *   HU-54 was applied, whatever its working weight (CA-54.06).
 *
 * The RIR never enters (CA-53.18), nor does the average weight. Isometric and
 * technical-failure exercises are **not** passed to this rule (CA-53.17).
 */
object HypertrophyRangeRule {

    const val RANGE_MIN = 8
    const val RANGE_MAX = 12
    const val SESSIONS_TO_INCREASE = 4

    private const val WEIGHT_TOLERANCE = 0.01

    /** Working weight of a session: the weight of its **last registered set** (RN-2). */
    fun workingWeight(sets: List<RangeSet>): Double = sets.lastOrNull()?.weightKg ?: 0.0

    /**
     * Reads a closed session of one pair against the previous session of the **same pair**
     * (RN-3, RN-4). The first condition that holds wins:
     *
     * 1. **Primera sesión** — [previous] is empty.
     * 2. **Peso ajustado** — the working weight went down, or [weightLowered]: the mandatory
     *    lowering was applied in the session (CA-54.06), and then it is not compared with the
     *    previous session at all.
     * 3. **Consolidación n de 4** — at least [plannedSets] sets, all with 12 or more reps and
     *    registered with the working weight. `n` continues the streak with the same weight,
     *    and starts at 1 after a raise (CA-53.06).
     * 4. **Progresión** — the weight went up, or a common position registered with the
     *    working weight in both sessions gained reps.
     * 5. **Sin avance** — none of the above.
     *
     * Only consolidation keeps a streak; any other reading resets it (CA-53.09). The number of
     * sets may differ between the two sessions: positions are compared only where both have
     * one (CA-53.15).
     */
    fun readSession(
        current: List<RangeSet>,
        previous: List<RangeSet>,
        plannedSets: Int,
        previousStreak: ConsolidationStreak,
        weightLowered: Boolean = false,
    ): SessionRangeReading {
        val working = workingWeight(current)

        fun reading(
            classification: ProgressionClassification,
            streak: ConsolidationStreak = ConsolidationStreak.NONE,
            raised: Boolean = false,
        ) = SessionRangeReading(classification, streak, working, raised)

        if (previous.isEmpty()) return reading(ProgressionClassification.FIRST_SESSION)
        if (weightLowered) return reading(ProgressionClassification.WEIGHT_ADJUSTED)

        val previousWorking = workingWeight(previous)
        if (isLower(working, previousWorking)) {
            return reading(ProgressionClassification.WEIGHT_ADJUSTED)
        }
        val raised = isHigher(working, previousWorking)

        val completedPlan = current.size >= plannedSets.coerceAtLeast(1)
        val consolidates = completedPlan &&
            current.all { it.reps >= RANGE_MAX && isSame(it.weightKg, working) }
        if (consolidates) {
            val continues = !raised &&
                previousStreak.count > 0 &&
                isSame(previousStreak.weightKg, working)
            val count = if (continues) {
                (previousStreak.count + 1).coerceAtMost(SESSIONS_TO_INCREASE)
            } else {
                1
            }
            return reading(
                classification = ProgressionClassification.CONSOLIDATION,
                streak = ConsolidationStreak(count = count, weightKg = working),
                raised = raised,
            )
        }

        if (raised) return reading(ProgressionClassification.PROGRESSION, raised = true)

        val gained = current.indices.any { position ->
            val before = previous.getOrNull(position) ?: return@any false
            val now = current[position]
            isSame(now.weightKg, working) &&
                isSame(before.weightKg, previousWorking) &&
                now.reps > before.reps
        }
        return reading(
            if (gained) ProgressionClassification.PROGRESSION else ProgressionClassification.NO_PROGRESS,
        )
    }

    /**
     * Signal of a closed session from the streak **after** it.
     *
     * «Consolidando» is shown for any pair with a streak of 1 to 3 (CA-53.13). At 4 de 4 the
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
     * the session list and the preview (CA-54.01, CA-53.03). [raisePending] is the indication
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
     * Live notice for a set just registered (CA-53.14, CA-54.04, CA-54.09).
     *
     * Under 8 reps it only speaks after **set 1** of the session — [isFirstSetOfSession] —, with
     * or without external load: that set is the one that reveals a weight too high (CA-54.04,
     * CA-54.12); sets 2 and 3 under 8 are fatigue (CA-54.08). Between 8 and 11 there is nothing
     * to say.
     *
     * With 12 or more, on a pair that can earn a raise: [previousWorkingWeightKg] is the working
     * weight of the previous session of the pair — null on its first session — and [streak] its
     * streak **before** the session in course.
     *
     * - lower weight, or first session → «12 repeticiones», no count;
     * - higher weight → 1, the session may open a new streak;
     * - same weight → streak + 1; and if this set completes the fourth consolidation — the
     *   [sessionPairSets] (this one included) reach [plannedSets], all with 12 or more and this
     *   weight — the raise itself: «Es momento de subir el peso — tú eliges cuánto» (CA-54.09).
     */
    @Suppress("ReturnCount", "LongParameterList")
    fun setNotice(
        reps: Int,
        weightKg: Double,
        isFirstSetOfSession: Boolean,
        sessionPairSets: List<RangeSet>,
        plannedSets: Int,
        previousWorkingWeightKg: Double?,
        streak: ConsolidationStreak,
        hasExternalLoad: Boolean,
        canEarnRaise: Boolean,
    ): SetRangeNotice? {
        if (reps < RANGE_MIN) return if (isFirstSetOfSession) SetRangeNotice.LowerNextSet else null
        if (reps < RANGE_MAX) return null
        if (!canEarnRaise) return null

        val previous = previousWorkingWeightKg ?: return SetRangeNotice.TwelveReps(sessionNumber = null)
        if (isLower(weightKg, previous)) return SetRangeNotice.TwelveReps(sessionNumber = null)
        if (isHigher(weightKg, previous)) return SetRangeNotice.TwelveReps(sessionNumber = 1)

        val streakWithThisWeight = if (streak.count > 0 && isSame(streak.weightKg, weightKg)) {
            streak.count
        } else {
            0
        }
        val sessionNumber = (streakWithThisWeight + 1).coerceAtMost(SESSIONS_TO_INCREASE)
        val completesSession = sessionPairSets.size >= plannedSets.coerceAtLeast(1) &&
            sessionPairSets.all { it.reps >= RANGE_MAX && isSame(it.weightKg, weightKg) }
        return if (sessionNumber >= SESSIONS_TO_INCREASE && completesSession) {
            SetRangeNotice.RaiseDue(addBallast = !hasExternalLoad)
        } else {
            SetRangeNotice.TwelveReps(sessionNumber = sessionNumber)
        }
    }

    private fun raise(streak: Int, hasExternalLoad: Boolean): RangeSignal =
        if (hasExternalLoad) RangeSignal.Increase(streak) else RangeSignal.AddExtraWeight(streak)

    private fun isSame(a: Double?, b: Double): Boolean = a != null && abs(a - b) < WEIGHT_TOLERANCE

    private fun isHigher(a: Double, b: Double): Boolean = a - b >= WEIGHT_TOLERANCE

    private fun isLower(a: Double, b: Double): Boolean = b - a >= WEIGHT_TOLERANCE
}
