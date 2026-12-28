package com.estebancoloradogonzalez.tension.domain.util

import java.util.Locale

/** The three ways the cardio shows a time (HU-55). */
object CardioTimeFormatter {

    private const val SECONDS_PER_MINUTE = 60

    /** Time already pedalled: "10:00", "0:40". */
    fun elapsed(seconds: Int): String = String.format(
        Locale.ROOT,
        "%d:%02d",
        seconds / SECONDS_PER_MINUTE,
        seconds % SECONDS_PER_MINUTE,
    )

    /** Time left in the countdown, always with two digits: "05:00", "00:00". */
    fun remaining(seconds: Int): String = String.format(
        Locale.ROOT,
        "%02d:%02d",
        seconds / SECONDS_PER_MINUTE,
        seconds % SECONDS_PER_MINUTE,
    )

    /** Planned dose in whole minutes, for "15 min". */
    fun minutes(seconds: Int): Int = seconds / SECONDS_PER_MINUTE
}
