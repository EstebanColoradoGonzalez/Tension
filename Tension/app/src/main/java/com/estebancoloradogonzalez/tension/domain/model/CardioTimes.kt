package com.estebancoloradogonzalez.tension.domain.model

/** Times of the bicycle of a routine: the one of each stage and the one the executant set. */
data class CardioTimes(
    /** Null when the routine has no bicycle during the adaptation (HU-56, CA-56.02). */
    val adaptationSeconds: Int?,
    /** Null when the executant assigned the bicycle: it has no automatic time (HU-57, CA-57.05). */
    val fullPaceSeconds: Int?,
    /** Null while the time is automatic (HU-57, CA-57.01). */
    val customSeconds: Int? = null,
) {
    val isCustom: Boolean get() = customSeconds != null

    /** Whether there is an automatic time to go back to (CA-57.04, CA-57.05). */
    val canReturnToAutomatic: Boolean get() = isCustom && fullPaceSeconds != null
}
