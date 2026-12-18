package com.estebancoloradogonzalez.tension.domain.model

data class SessionDetailExercise(
    val exerciseId: Long,
    val exerciseName: String,
    val classification: ProgressionClassification?,
    val sets: List<SetData>,
    /** Añadido a aquella sesión, no traído por el plan (CA-43.08). */
    val isExtra: Boolean = false,
    /** The «n de 4» when [classification] is a «Consolidación» (HU-53); null otherwise. */
    val consolidationStreak: Int? = null,
)
