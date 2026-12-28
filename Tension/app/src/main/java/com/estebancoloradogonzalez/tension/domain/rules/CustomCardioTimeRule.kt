package com.estebancoloradogonzalez.tension.domain.rules

import com.estebancoloradogonzalez.tension.domain.model.CardioType

/**
 * The time the executant sets for the bicycle (HU-57, CA-57.01): from 5 to 60 minutes, in steps
 * of 5. It also holds what a bicycle placed by the executant starts with (CA-57.05, CA-57.06).
 */
object CustomCardioTimeRule {

    const val MIN_MINUTES = 5
    const val MAX_MINUTES = 60
    const val STEP_MINUTES = 5

    const val DEFAULT_MINUTES = 15
    val DEFAULT_TYPE = CardioType.ZONE_2

    private const val SECONDS_PER_MINUTE = 60

    fun isValid(minutes: Int): Boolean =
        minutes in MIN_MINUTES..MAX_MINUTES && minutes % STEP_MINUTES == 0

    /** The next value of the selector, or null at the top. */
    fun increase(minutes: Int): Int? = (minutes + STEP_MINUTES).takeIf(::isValid)

    /** The previous value of the selector, or null at the bottom. */
    fun decrease(minutes: Int): Int? = (minutes - STEP_MINUTES).takeIf(::isValid)

    fun toSeconds(minutes: Int): Int = minutes * SECONDS_PER_MINUTE
}
