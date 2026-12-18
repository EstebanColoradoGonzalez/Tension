package com.estebancoloradogonzalez.tension.domain.rules

import com.estebancoloradogonzalez.tension.domain.model.ProgressionClassification
import kotlin.math.abs

/**
 * Whether the sets of a session of one pair stayed under the 8–12 range (CA-46.01). It only
 * feeds «Bajar peso», which keeps its reading by majority until HU-54 (RN-12 of HU-53).
 */
enum class RangeReading {
    /** Not below: the weight is not too high. */
    WITHIN,

    /** The strict majority of the sets stayed under 8 reps: the weight is too high. */
    BELOW,
    ;

    companion object {
        fun fromCode(code: String?): RangeReading? = entries.firstOrNull { it.name == code }
    }
}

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
    /** Whether the majority of the sets stayed under 8, for «Bajar peso». */
    val rangeReading: RangeReading,
)

/** What the close of a session tells the executant about the weight of one pair. */
sealed interface RangeSignal {
    /** Below the range: lower the weight. No amount is prescribed (CA-46.02). */
    data object Decrease : RangeSignal

    /** Four consolidation sessions with the same weight: raise it (CA-53.04). */
    data class Increase(val streak: Int) : RangeSignal

    /** Same as [Increase] for a pair without external load that admits «Peso Añadido» (CA-53.16). */
    data class AddExtraWeight(val streak: Int) : RangeSignal

    /** Consolidating the weight: «Consolidando — sesión n de 4 con 12 en todas las series». */
    data class Consolidating(val streak: Int) : RangeSignal

    /** Inside the range, or a pair with no weight signal at all. Keep the weight. */
    data object InRange : RangeSignal
}

/** Live notice right after a set is registered (CA-53.14). Never blocks nor alters the set. */
sealed interface SetRangeNotice {
    /** «Baja el peso en la próxima serie». */
    data object LowerNextSet : SetRangeNotice

    /**
     * «12 repeticiones: si todas las series llegan a 12, esta sesión cuenta para subir el peso
     * (n de 4)», or just «12 repeticiones» when [sessionNumber] is null — the first session of
     * the pair, or a weight below the previous one, never adds to the streak.
     */
    data class TwelveReps(val sessionNumber: Int?) : SetRangeNotice

    /** «Ya toca subir el peso»: the raise was already earned and the weight did not change. */
    data object IncreaseDue : SetRangeNotice

    /** «Ya toca añadir peso extra»: [IncreaseDue] for a bodyweight pair. */
    data object AddWeightDue : SetRangeNotice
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
 *   ajustado» and becomes the new baseline.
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
     * [RangeReading.BELOW] when the **strict majority** of the sets stayed under 8 reps. It is
     * what keeps «Bajar peso» firing as before HU-53 (RN-12).
     */
    fun readBelow(reps: List<Int>): RangeReading =
        if (reps.isNotEmpty() && reps.count { it < RANGE_MIN } * 2 > reps.size) {
            RangeReading.BELOW
        } else {
            RangeReading.WITHIN
        }

    /**
     * Reads a closed session of one pair against the previous session of the **same pair**
     * (RN-3, RN-4). The first condition that holds wins:
     *
     * 1. **Primera sesión** — [previous] is empty.
     * 2. **Peso ajustado** — the working weight went down.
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
    ): SessionRangeReading {
        val working = workingWeight(current)
        val rangeReading = readBelow(current.map { it.reps })

        fun reading(
            classification: ProgressionClassification,
            streak: ConsolidationStreak = ConsolidationStreak.NONE,
            raised: Boolean = false,
        ) = SessionRangeReading(classification, streak, working, raised, rangeReading)

        if (previous.isEmpty()) return reading(ProgressionClassification.FIRST_SESSION)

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
     * Signal of a closed session from its reading and the streak **after** it.
     *
     * «Consolidando» is shown for any pair with a streak of 1 to 3 (CA-53.13). Raising needs a
     * weight to raise: a pair without external load that does not admit «Peso Añadido» never
     * receives it (CA-46.15).
     */
    fun sessionSignal(
        reading: RangeReading,
        streak: ConsolidationStreak,
        hasExternalLoad: Boolean,
        admitsAddedWeight: Boolean,
    ): RangeSignal {
        val canIncrease = hasExternalLoad || admitsAddedWeight
        return when {
            reading == RangeReading.BELOW && hasExternalLoad -> RangeSignal.Decrease
            streak.count in 1 until SESSIONS_TO_INCREASE -> RangeSignal.Consolidating(streak.count)
            !canIncrease -> RangeSignal.InRange
            streak.count >= SESSIONS_TO_INCREASE && hasExternalLoad -> RangeSignal.Increase(streak.count)
            streak.count >= SESSIONS_TO_INCREASE -> RangeSignal.AddExtraWeight(streak.count)
            else -> RangeSignal.InRange
        }
    }

    /**
     * Same reading as [sessionSignal], over the state a pair carries into the next session —
     * its last reading and its streak — for the indication next to the proposed weight
     * (CA-46.02). Null when the pair has never been read by the range.
     */
    fun carriedSignal(
        lastReading: RangeReading?,
        streak: ConsolidationStreak,
        hasExternalLoad: Boolean,
        admitsAddedWeight: Boolean,
    ): RangeSignal? {
        val reading = lastReading ?: return null
        return sessionSignal(reading, streak, hasExternalLoad, admitsAddedWeight)
    }

    /**
     * Live notice for a set just registered (CA-53.14).
     *
     * [previousWorkingWeightKg] is the working weight of the previous session of the pair —
     * null on its first session — and [streak] its streak **before** the session in course.
     * With 12 or more reps the notice never says the set already counts: it says the session
     * will count if every set reaches 12, and as which session of the streak:
     *
     * - same weight → streak + 1, or «Ya toca subir el peso» once 4 de 4 is reached with it;
     * - higher weight → 1, the session may open a new streak;
     * - lower weight, or first session → no count: that session never adds to the streak.
     *
     * Between 8 and 11 reps there is nothing to say; under 8, «lower» stays as it was (RN-12).
     */
    @Suppress("ReturnCount")
    fun setNotice(
        reps: Int,
        weightKg: Double,
        previousWorkingWeightKg: Double?,
        streak: ConsolidationStreak,
        hasExternalLoad: Boolean,
        admitsAddedWeight: Boolean,
    ): SetRangeNotice? {
        if (reps < RANGE_MIN) {
            return if (hasExternalLoad) SetRangeNotice.LowerNextSet else null
        }
        if (reps < RANGE_MAX) return null
        if (!hasExternalLoad && !admitsAddedWeight) return null

        val previous = previousWorkingWeightKg ?: return SetRangeNotice.TwelveReps(sessionNumber = null)
        if (isLower(weightKg, previous)) return SetRangeNotice.TwelveReps(sessionNumber = null)
        if (isHigher(weightKg, previous)) return SetRangeNotice.TwelveReps(sessionNumber = 1)

        val streakWithThisWeight = if (streak.count > 0 && isSame(streak.weightKg, weightKg)) {
            streak.count
        } else {
            0
        }
        return when {
            streakWithThisWeight >= SESSIONS_TO_INCREASE && hasExternalLoad -> SetRangeNotice.IncreaseDue
            streakWithThisWeight >= SESSIONS_TO_INCREASE -> SetRangeNotice.AddWeightDue
            else -> SetRangeNotice.TwelveReps(sessionNumber = streakWithThisWeight + 1)
        }
    }

    private fun isSame(a: Double?, b: Double): Boolean = a != null && abs(a - b) < WEIGHT_TOLERANCE

    private fun isHigher(a: Double, b: Double): Boolean = a - b >= WEIGHT_TOLERANCE

    private fun isLower(a: Double, b: Double): Boolean = b - a >= WEIGHT_TOLERANCE
}
