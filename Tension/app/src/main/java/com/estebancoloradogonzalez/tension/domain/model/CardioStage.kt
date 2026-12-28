package com.estebancoloradogonzalez.tension.domain.model

/** How far the executant has gone with the bicycle (HU-56, CA-56.01). It never goes back. */
enum class CardioStage {
    ADAPTATION,
    FULL_PACE,

    /** Full pace, and routine 1 also offers intervals. */
    FULL_PACE_WITH_INTERVALS,
}

/** Bicycles completed out of those the adaptation asks for: "Adaptación: 3 de 6". */
data class AdaptationProgress(
    val completed: Int,
    val required: Int,
)
