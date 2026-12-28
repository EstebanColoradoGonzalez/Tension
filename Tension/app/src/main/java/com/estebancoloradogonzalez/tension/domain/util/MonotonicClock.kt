package com.estebancoloradogonzalez.tension.domain.util

import com.estebancoloradogonzalez.tension.domain.model.ClockReading

/**
 * Time that only moves forward (HU-55).
 *
 * The countdown cannot rely on the wall clock: changing the time of the phone would lengthen or
 * shorten it. It is an interface because reading it needs Android, which Domain does not import.
 */
fun interface MonotonicClock {
    fun now(): ClockReading
}
