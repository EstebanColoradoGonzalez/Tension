package com.estebancoloradogonzalez.tension.domain.model

import com.estebancoloradogonzalez.tension.domain.rules.RangeSignal

data class SessionPreviewExercise(
    val exerciseId: Long,
    val exerciseName: String,
    val equipmentTypes: List<String>,
    val muscleZones: String,
    val sets: Int,
    val reps: String,
    val isBodyweight: Boolean,
    val isIsometric: Boolean,
    val isToTechnicalFailure: Boolean,
    /**
     * Last weight registered with the pair the set form would preselect: the plan's suggested
     * implement, else the last one used (HU-54, CA-54.07). Null without history for that pair.
     */
    val lastWeightKg: Double?,
    val muscleGroup: String?,
    /** Raise indication or «consolidando n de 4» of that same pair (CA-54.01). */
    val rangeSignal: RangeSignal? = null,
)
