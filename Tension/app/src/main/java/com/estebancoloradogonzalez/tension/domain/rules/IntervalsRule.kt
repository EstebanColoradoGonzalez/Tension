package com.estebancoloradogonzalez.tension.domain.rules

import com.estebancoloradogonzalez.tension.domain.model.CardioPrescription
import com.estebancoloradogonzalez.tension.domain.model.CardioType

enum class IntervalPhase {
    EASY,
    FAST,
    VERY_SLOW,
}

/** Where the intervals stand at one instant. */
data class IntervalMoment(
    /** Position in the sequence: it changes exactly when the phase does. */
    val index: Int,
    val phase: IntervalPhase,
    /** From 1 to [IntervalsRule.ROUNDS]. Null in the easy phases, which belong to no round. */
    val round: Int?,
    val phaseSeconds: Int,
    val phaseRemainingSeconds: Int,
)

/**
 * The sequence of the intervals as a pure function of the elapsed time (HU-56, CA-56.06): 3 easy
 * minutes, 8 rounds of 30 fast seconds and 60 very slow ones, and 2 easy minutes.
 *
 * Nothing remembers the phase, so it is right even if the phone killed the application (CA-56.11).
 */
object IntervalsRule {

    const val ROUNDS = 8

    private const val WARM_UP_SECONDS = 180
    private const val FAST_SECONDS = 30
    private const val VERY_SLOW_SECONDS = 60
    private const val COOL_DOWN_SECONDS = 120
    private const val MILLIS_PER_SECOND = 1_000L

    private data class Step(
        val phase: IntervalPhase,
        val round: Int?,
        val startSecond: Int,
        val seconds: Int,
    ) {
        val endSecond: Int get() = startSecond + seconds
    }

    private val STEPS: List<Step> = buildList {
        fun append(
            phase: IntervalPhase,
            round: Int?,
            seconds: Int,
        ) {
            add(
                Step(
                    phase = phase,
                    round = round,
                    startSecond = lastOrNull()?.endSecond ?: 0,
                    seconds = seconds,
                ),
            )
        }
        append(IntervalPhase.EASY, null, WARM_UP_SECONDS)
        (1..ROUNDS).forEach { round ->
            append(IntervalPhase.FAST, round, FAST_SECONDS)
            append(IntervalPhase.VERY_SLOW, round, VERY_SLOW_SECONDS)
        }
        append(IntervalPhase.EASY, null, COOL_DOWN_SECONDS)
    }

    /** 17 minutes: the sum of the phases, not the 15 the expert's text announces (RN-3). */
    val TOTAL_SECONDS: Int = STEPS.last().endSecond

    /** [prescribed] done by intervals: another type and another time, the same bicycle. */
    fun applyTo(prescribed: CardioPrescription): CardioPrescription =
        prescribed.copy(type = CardioType.INTERVALS, plannedSeconds = TOTAL_SECONDS)

    /** With the time up it stays in the last phase, with nothing left. */
    fun momentAt(elapsedSeconds: Int): IntervalMoment {
        val elapsed = elapsedSeconds.coerceIn(0, TOTAL_SECONDS)
        val index = STEPS.indexOfFirst { elapsed < it.endSecond }.takeIf { it >= 0 } ?: STEPS.lastIndex
        val step = STEPS[index]
        return IntervalMoment(
            index = index,
            phase = step.phase,
            round = step.round,
            phaseSeconds = step.seconds,
            phaseRemainingSeconds = step.endSecond - elapsed,
        )
    }

    /** Milliseconds until the phase changes or, in the last one, until the time is up. */
    fun millisToNextPhase(elapsedMillis: Long): Long {
        val step = STEPS[momentAt((elapsedMillis / MILLIS_PER_SECOND).toInt()).index]
        return (step.endSecond * MILLIS_PER_SECOND - elapsedMillis).coerceAtLeast(0L)
    }
}
