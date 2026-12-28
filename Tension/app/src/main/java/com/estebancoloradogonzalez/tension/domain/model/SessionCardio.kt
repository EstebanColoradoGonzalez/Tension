package com.estebancoloradogonzalez.tension.domain.model

/** Cardio a routine prescribes at its end (HU-55, CA-55.02). */
data class CardioPrescription(
    val exerciseId: Long,
    val exerciseName: String,
    val type: CardioType,
    val plannedSeconds: Int,
    /** Optional or not, skipping it never has consequences (CA-55.08): it is only a label. */
    val isOptional: Boolean,
)

/** Reading of the monotonic clock: it advances while the phone sleeps and restarts on each boot. */
data class ClockReading(
    val elapsedMs: Long,
    val bootCount: Int,
)

/** Cardio of one session: the prescription it started with and how far it has gone. */
data class SessionCardio(
    val sessionId: Long,
    /** What is being done: the intervals once chosen, what the plan prescribed otherwise. */
    val prescription: CardioPrescription,
    /** Real time, from one minute up. Null while it has not been done. */
    val performedSeconds: Int? = null,
    /** The instant the countdown started. Null when it is not running. */
    val countdownStart: ClockReading? = null,
    /** Whether the session offers intervals, resolved when it started (HU-56, CA-56.12). */
    val allowsIntervals: Boolean = false,
    /** Added by the executant to this session only (HU-57, CA-57.06). */
    val isSessionOnly: Boolean = false,
) {
    val isDone: Boolean get() = performedSeconds != null
    val isRunning: Boolean get() = countdownStart != null

    /** With the countdown running or done the choice is closed (CA-56.05). */
    val canChooseIntervals: Boolean get() = allowsIntervals && !isRunning && !isDone

    /** Only what the executant added, and only while there is no time to lose (CA-57.06). */
    val canRemove: Boolean get() = isSessionOnly && !isRunning && !isDone
}

/** [SessionCardio] at one instant, with the elapsed time already resolved. */
data class CardioProgress(
    val cardio: SessionCardio,
    /** Whole seconds pedalled in the countdown in progress. Zero when it is not running. */
    val elapsedSeconds: Int = 0,
) {
    val remainingSeconds: Int
        get() = (cardio.prescription.plannedSeconds - elapsedSeconds).coerceAtLeast(0)
}

/** Cardio actually done in a session, for the summary and the history (CA-55.07). */
data class CardioRecord(
    val exerciseName: String,
    val type: CardioType,
    val performedSeconds: Int,
    val plannedSeconds: Int,
)

/** What settling the countdown found (CA-55.14). */
enum class CardioSettlement {
    /** There was no countdown. */
    NONE,

    /** It is still running: nothing was written. */
    RUNNING,

    /** The time was up: the full time has just been recorded. */
    FINISHED,

    /** The phone was restarted: the countdown was dropped and the bicycle can start again. */
    LOST,
}
