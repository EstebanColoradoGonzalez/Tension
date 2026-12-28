package com.estebancoloradogonzalez.tension.domain.model

data class SessionSummary(
    val status: String,
    val routineName: String,
    val versionNumber: Int,
    val totalTonnageKg: Double,
    val completedExercises: Int,
    val totalExercises: Int,
    val exercises: List<ExerciseSummaryItem>,
    /** Cardio done in the session. Null if it was not done: the block is not shown (CA-55.07). */
    val cardio: CardioRecord? = null,
    /** Stage this session made the executant enter, to announce it. Null if none (CA-56.04). */
    val cardioStageReached: CardioStage? = null,
)
