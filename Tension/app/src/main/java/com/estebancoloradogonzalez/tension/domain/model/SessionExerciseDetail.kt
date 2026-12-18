package com.estebancoloradogonzalez.tension.domain.model

import com.estebancoloradogonzalez.tension.domain.rules.RangeSignal

data class SessionExerciseDetail(
    val sessionExerciseId: Long,
    val exerciseId: Long?,
    val name: String?,
    val equipmentTypes: List<String>,
    val muscleZones: List<String>,
    val sets: Int,
    val reps: String,
    val isBodyweight: Boolean,
    val isIsometric: Boolean,
    val isToTechnicalFailure: Boolean,
    /**
     * Last weight registered with the pair the set form would preselect — the one it would
     * prefill (HU-54, CA-54.07). Null without history for that pair.
     */
    val lastWeightKg: Double?,
    val completedSets: Int,
    val status: ExerciseSessionStatus,
    val muscleGroup: String?,
    val isFinalized: Boolean,
    val pendingSelection: Boolean,
    val slot: Int,
    val hasAlternatives: Boolean = false,
    /** Añadido por el ejecutante a esta sesión, fuera de la estructura de puestos (HU-43). */
    val isExtra: Boolean = false,
    /**
     * Indication of the same pair as [lastWeightKg]: the raise still pending and not yet
     * fulfilled (HU-54, CA-54.01) or «consolidando n de 4» (CA-53.03). `null` when there is
     * nothing to say or the exercise has no weight signal (isometric, technical failure,
     * bodyweight without «Peso Añadido»).
     */
    val rangeSignal: RangeSignal? = null,
    /**
     * Whether this exercise owns the last registered set of the session in progress, the
     * only correctable one (HU-47, CA-47.01). At most one exercise of the session has it
     * (CA-47.07).
     */
    val canCorrectLastSet: Boolean = false,
)
