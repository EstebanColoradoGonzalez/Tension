package com.estebancoloradogonzalez.tension.ui.catalog

import com.estebancoloradogonzalez.tension.domain.model.EquipmentType
import com.estebancoloradogonzalez.tension.domain.model.MovementCategory
import com.estebancoloradogonzalez.tension.domain.model.MuscleZone
import com.estebancoloradogonzalez.tension.domain.model.ProgressionDifficulty
import com.estebancoloradogonzalez.tension.domain.util.EquipmentNameError

/**
 * The "Nuevo implemento" dialog of the exercise form (HU-52, CA-52.05).
 *
 * [error] is the domain reason, not a text: the screen translates it next to the field, so the
 * ViewModel needs no `Context` for it. It is cleared as soon as the name is edited (CA-52.07).
 * [isCreating] blocks a second "Crear" while the first one is in flight (QA-08).
 * [storageFailed] reports a write that failed for a reason other than the name; the dialog stays
 * open with the typed name so it can be retried.
 */
data class NewEquipmentDialogState(
    val name: String = "",
    val error: EquipmentNameError? = null,
    val isCreating: Boolean = false,
    val storageFailed: Boolean = false,
)

data class CreateExerciseUiState(
    val isLoading: Boolean = true,
    val name: String = "",
    val equipmentTypes: List<EquipmentType> = emptyList(),
    val selectedEquipmentTypeIds: Set<Long> = emptySet(),
    val muscleZones: List<MuscleZone> = emptyList(),
    /** Zonas que ejecutan el movimiento. Obligatorio: al menos una (CA-41.09). */
    val primaryMuscleZoneIds: List<Long> = emptyList(),
    /** Zonas que asisten. Opcional, y nunca comparte una zona con las principales. */
    val secondaryMuscleZoneIds: List<Long> = emptyList(),
    val isBodyweight: Boolean = false,
    val isIsometric: Boolean = false,
    val isToTechnicalFailure: Boolean = false,
    val progressionDifficulty: ProgressionDifficulty = ProgressionDifficulty.MEDIUM,
    /**
     * Empuje, Jalón o Pierna (HU-46). Nula hasta que se elige: no hay preselección al crear
     * desde el Diccionario (CA-46.13). Desde la sesión llega con la del día (CA-46.11).
     */
    val movementCategory: MovementCategory? = null,
    /** La categoría llegó fijada por la sesión y no se puede cambiar (CA-46.11). */
    val isCategoryFixed: Boolean = false,
    val categoryError: String? = null,
    val imageUri: String? = null,
    val isSaving: Boolean = false,
    val nameError: String? = null,
    val equipmentError: String? = null,
    val muscleZoneError: String? = null,
    val saveSuccess: Boolean = false,
    val saveError: String? = null,
    /**
     * El formulario se abrió desde la sesión activa: al guardar, el ejercicio queda en el
     * Diccionario **y** añadido a la sesión, en un solo gesto (CA-43.02).
     */
    val isFromSession: Boolean = false,
    /** Open "Nuevo implemento" dialog, or null when closed (HU-52). */
    val newEquipmentDialog: NewEquipmentDialogState? = null,
) {
    /**
     * El botón permanece deshabilitado mientras no haya una zona principal (CA-41.09).
     * Las secundarias no entran: son opcionales.
     *
     * La categoría **no** entra a propósito: guardar sin ella tiene que llegar al
     * ViewModel para que diga «elige la categoría» junto al campo (CA-46.13). Un botón
     * deshabilitado no explica qué falta.
     */
    val canSave: Boolean
        get() = name.isNotBlank() &&
            selectedEquipmentTypeIds.isNotEmpty() &&
            primaryMuscleZoneIds.isNotEmpty() &&
            !isSaving
}
