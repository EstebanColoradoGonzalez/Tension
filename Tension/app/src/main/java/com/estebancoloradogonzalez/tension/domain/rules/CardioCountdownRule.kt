package com.estebancoloradogonzalez.tension.domain.rules

import com.estebancoloradogonzalez.tension.domain.model.ClockReading

/** Where a countdown stands at a given instant. */
sealed interface CountdownStatus {
    data class Running(val elapsedSeconds: Int) : CountdownStatus

    /** The planned time went by, whether or not the application was alive to see it. */
    data object Finished : CountdownStatus

    /** The phone was restarted: the clock the countdown was measured with no longer exists. */
    data object Lost : CountdownStatus
}

/**
 * The countdown of the bicycle as a pure function of two instants (HU-55).
 *
 * Nothing counts: the elapsed time is the difference between the instant it started and now.
 * That is why locking the phone, leaving the application or having it killed loses no time
 * (CA-55.05, CA-55.14).
 */
object CardioCountdownRule {

    /** Below one minute there is nothing to record (CA-55.13, RN-4). */
    const val MIN_RECORD_SECONDS = 60

    private const val MILLIS_PER_SECOND = 1_000L

    fun status(
        start: ClockReading,
        now: ClockReading,
        plannedSeconds: Int,
    ): CountdownStatus {
        val elapsedMs = now.elapsedMs - start.elapsedMs
        return when {
            start.bootCount != now.bootCount || elapsedMs < 0 -> CountdownStatus.Lost
            elapsedMs >= plannedSeconds * MILLIS_PER_SECOND -> CountdownStatus.Finished
            else -> CountdownStatus.Running((elapsedMs / MILLIS_PER_SECOND).toInt())
        }
    }

    /** Milliseconds until the time is up. Zero once it is, or if the countdown was lost. */
    fun remainingMillis(
        start: ClockReading,
        now: ClockReading,
        plannedSeconds: Int,
    ): Long =
        when (status(start, now, plannedSeconds)) {
            is CountdownStatus.Running ->
                plannedSeconds * MILLIS_PER_SECOND - (now.elapsedMs - start.elapsedMs)
            CountdownStatus.Finished, CountdownStatus.Lost -> 0L
        }

    /** Milliseconds until the elapsed time reaches its next whole second. */
    fun millisToNextSecond(start: ClockReading, now: ClockReading): Long =
        MILLIS_PER_SECOND - (now.elapsedMs - start.elapsedMs).mod(MILLIS_PER_SECOND)

    fun isRecordable(seconds: Int): Boolean = seconds >= MIN_RECORD_SECONDS
}
