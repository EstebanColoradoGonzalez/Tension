package com.estebancoloradogonzalez.tension.domain.model

data class ExerciseHistoryEntry(
    val date: String,
    val routineName: String,
    val versionNumber: Int,
    /** Implemento de las series que promedia esta entrada. */
    val equipmentTypeName: String,
    val avgWeightKg: Double,
    val totalReps: Int,
    val avgRir: Double,
    /** Classification of this pair at that close (HU-53). */
    val classification: ProgressionClassification?,
    /** The «n de 4» when [classification] is a «Consolidación» (HU-53); null otherwise. */
    val consolidationStreak: Int? = null,
)
