package com.estebancoloradogonzalez.tension.ui.catalog

import com.estebancoloradogonzalez.tension.domain.model.CardioExercise
import com.estebancoloradogonzalez.tension.domain.model.EquipmentType
import com.estebancoloradogonzalez.tension.domain.model.MovementCategory
import com.estebancoloradogonzalez.tension.domain.model.PlanCardio
import com.estebancoloradogonzalez.tension.domain.rules.CustomCardioTimeRule

data class PlanVersionDetailUiState(
    val isLoading: Boolean = true,
    val routineName: String = "",
    val versionNumber: Int = 0,
    val exercises: List<PlanExerciseItem> = emptyList(),
    /** Los selectores de asignar y de alternativa solo ofrecen esta categoría (CA-46.12). */
    val movementCategory: MovementCategory? = null,
    /** The bicycle that closes the routine, with whose time it is (HU-55, HU-57, CA-57.01). */
    val cardio: PlanCardio? = null,
)

data class PlanExerciseItem(
    val exerciseId: Long,
    val name: String,
    val equipmentSummary: String,
    /** Implemento que el plan sugiere para este puesto. Nunca vacío (CA-41.07). */
    val suggestedEquipmentName: String,
    val suggestedEquipmentTypeId: Long,
    val muscleZonesSummary: String,
    val sets: Int,
    val repsDisplay: String,
    val repsRaw: String,
    val isSpecialCondition: Boolean,
    val isCustom: Boolean,
    val isBodyweight: Boolean = false,
    val slot: Int = 0,
    /**
     * Alternativas del mismo puesto, cada una **con su propia sugerencia**: comparten
     * puesto, series y repeticiones, pero no implemento (CA-41.05).
     */
    val alternatives: List<PlanAlternativeItem> = emptyList(),
)

data class PlanAlternativeItem(
    val exerciseId: Long,
    val name: String,
    val suggestedEquipmentName: String,
    val suggestedEquipmentTypeId: Long,
)

data class AssignExerciseSheetState(
    val isVisible: Boolean = false,
    val availableExercises: List<AssignableExerciseItem> = emptyList(),
    /** The bicycle, whatever the category of the routine. Empty if it has one (CA-57.11). */
    val availableCardio: List<CardioExercise> = emptyList(),
    val selectedExerciseId: Long? = null,
    val sets: String = "4",
    val reps: String = "8-12",
    /** Obligatorio: sin sugerencia no se persiste la asignación (CA-41.08). */
    val selectedSuggestedEquipmentId: Long? = null,
    val isAssigning: Boolean = false,
) {
    val isEmpty: Boolean get() = availableExercises.isEmpty() && availableCardio.isEmpty()

    /** Opciones del ejercicio elegido — solo entre esas puede estar la sugerencia. */
    val equipmentOptionsForSelection: List<EquipmentType>
        get() = availableExercises
            .firstOrNull { it.id == selectedExerciseId }
            ?.equipmentOptions
            .orEmpty()

    val canAssign: Boolean
        get() = selectedExerciseId != null &&
            selectedSuggestedEquipmentId != null &&
            !isAssigning
}

data class AssignableExerciseItem(
    val id: Long,
    val name: String,
    val equipmentSummary: String,
    val muscleZonesSummary: String,
    /** Implementos que admite, para acotar el selector de sugerencia (CA-41.08). */
    val equipmentOptions: List<EquipmentType> = emptyList(),
)

data class EditPlanAssignmentState(
    val isVisible: Boolean = false,
    val exerciseId: Long = 0,
    val exerciseName: String = "",
    val sets: Int = 4,
    val reps: String = "8-12",
    val suggestedEquipmentTypeId: Long = 0,
    /** Solo los implementos que el ejercicio admite (CA-41.08). */
    val equipmentOptions: List<EquipmentType> = emptyList(),
    val isSaving: Boolean = false,
)

data class AddAlternativeSheetState(
    val isVisible: Boolean = false,
    val slot: Int = 0,
    val slotName: String = "",
    val availableExercises: List<AssignableExerciseItem> = emptyList(),
    val selectedExerciseId: Long? = null,
    /** La alternativa hereda series y repeticiones del puesto, pero no el implemento. */
    val selectedSuggestedEquipmentId: Long? = null,
    val isAssigning: Boolean = false,
) {
    val equipmentOptionsForSelection: List<EquipmentType>
        get() = availableExercises
            .firstOrNull { it.id == selectedExerciseId }
            ?.equipmentOptions
            .orEmpty()

    val canAssign: Boolean
        get() = selectedExerciseId != null &&
            selectedSuggestedEquipmentId != null &&
            !isAssigning
}

/** Selector of the time of the bicycle (HU-57, CA-57.01, CA-57.04). */
data class CardioTimeDialogState(
    val minutes: Int,
    val canReturnToAutomatic: Boolean,
) {
    val canDecrease: Boolean get() = CustomCardioTimeRule.decrease(minutes) != null
    val canIncrease: Boolean get() = CustomCardioTimeRule.increase(minutes) != null
}

/** One-shot events of the plan of a routine; the screen resolves the message. */
sealed interface PlanVersionDetailEvent {
    data object CardioUpdateFailed : PlanVersionDetailEvent
}
