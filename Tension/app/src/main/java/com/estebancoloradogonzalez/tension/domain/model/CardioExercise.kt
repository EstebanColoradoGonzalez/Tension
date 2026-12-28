package com.estebancoloradogonzalez.tension.domain.model

/** The bicycle as an option to assign to a routine or to add to a session (HU-57, CA-57.11). */
data class CardioExercise(
    val exerciseId: Long,
    val name: String,
    val equipmentSummary: String,
)
