package com.estebancoloradogonzalez.tension.domain.rules

object PrefilledLoadRule {

    /**
     * The weight a pair shows: the one prefilled on the set form, and the one the session
     * list and the preview display next to the exercise (HU-54, CA-54.07). It is **the last
     * weight registered** with the pair:
     *
     * 1. The weight of the previous set of the pair in the current session
     * 2. The weight of the last set of the pair in its most recent closed session
     * 3. No value — the field stays empty
     *
     * Until HU-54 a load prescribed by the progression engine came first while it was still
     * above the last weight handled. The system no longer proposes any weight (CA-54.02), so
     * the memory of the last weight is the only source, and the form, the list and the
     * preview cannot show different weights.
     *
     * @return the load in kilograms, or null when there is nothing to show.
     */
    fun resolve(
        lastWeightInSessionKg: Double?,
        lastWeightInPreviousSessionKg: Double?,
    ): Double? = lastWeightInSessionKg ?: lastWeightInPreviousSessionKg
}
