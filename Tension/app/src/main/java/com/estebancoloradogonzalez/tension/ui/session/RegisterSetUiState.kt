package com.estebancoloradogonzalez.tension.ui.session

import com.estebancoloradogonzalez.tension.domain.model.EquipmentType
import com.estebancoloradogonzalez.tension.domain.model.PreselectionOrigin
import com.estebancoloradogonzalez.tension.domain.model.WeightUnit
import com.estebancoloradogonzalez.tension.domain.rules.ExternalLoadRule
import com.estebancoloradogonzalez.tension.domain.rules.SetLoadViolation
import com.estebancoloradogonzalez.tension.domain.rules.SetRangeNotice

enum class TimerState {
    IDLE,
    RUNNING,
    STOPPED,
}

/** Values the corrected set was registered with, in its capture unit. */
data class RegisteredSetValues(
    val weight: String,
    val unit: WeightUnit,
    val reps: Int,
    val rir: Int,
)

data class RegisterSetUiState(
    val isLoading: Boolean = true,
    val exerciseName: String = "",
    val currentSetNumber: Int = 1,
    val totalSets: Int = 4,
    /** Weight as typed by the executant, expressed in [captureUnit]. */
    val weightInput: String = "",
    val captureUnit: WeightUnit = WeightUnit.KG,
    /** Canonical value that would be persisted, or null when the input is not usable. */
    val convertedWeightKg: Double? = null,
    val reps: String = "",
    val selectedRir: Int? = null,
    val isIsometric: Boolean = false,
    val isBodyweight: Boolean = false,
    /** Implementos que el ejercicio admite, en orden de catálogo. */
    val equipmentOptions: List<EquipmentType> = emptyList(),
    val selectedEquipmentTypeId: Long? = null,
    /**
     * De dónde salió la preselección, para rotularla. Pasa a `null` en cuanto el
     * ejecutante elige a mano: a partir de ahí el implemento es suyo y no hay nada que
     * explicar.
     */
    val preselectionOrigin: PreselectionOrigin? = null,
    val equipmentError: String? = null,
    val weightError: String? = null,
    /**
     * The weight restriction the last save broke (HU-54): the set was not saved. The screen
     * writes its message next to the weight field, in [captureUnit]; it goes away as soon as the
     * weight, the unit or the implement changes.
     */
    val weightViolation: SetLoadViolation? = null,
    val repsError: String? = null,
    val isSaving: Boolean = false,
    val showChronometer: Boolean = false,
    val timerState: TimerState = TimerState.IDLE,
    val timerSeconds: Int = 0,
    val minSeconds: Int? = null,
    val maxSeconds: Int? = null,
    /**
     * Notice of the previous set of this exercise in the session (HU-46, CA-46.05, CA-53.14).
     * The screen writes it above the form without covering it: it is read right when the
     * weight is chosen.
     */
    val previousSetNotice: SetRangeNotice? = null,
    /**
     * The form corrects the last registered set instead of registering a new one (HU-47,
     * CA-47.03). The implement arrives as the only option and cannot be changed.
     */
    val isCorrection: Boolean = false,
    /** What was registered, to label it above the correction form. */
    val registeredValues: RegisteredSetValues? = null,
    /**
     * The set is no longer the one in the window — another one was registered or the
     * session was closed —: there is nothing to correct and the screen returns to the
     * session without a message (CA-47.07).
     */
    val isCorrectionWindowClosed: Boolean = false,
) {
    val selectedEquipmentName: String?
        get() = equipmentOptions.firstOrNull { it.id == selectedEquipmentTypeId }?.name

    /**
     * Si el ejecutante teclea un peso para esta serie.
     *
     * Lo decide el implemento, no solo la marca del ejercicio: la dominada estricta y la
     * máquina asistida registran 0, y solo `Peso Añadido` habilita la captura (CA-39.05).
     */
    val isWeightEditable: Boolean
        get() = ExternalLoadRule.isCaptureEnabled(
            isBodyweight = isBodyweight,
            isIsometric = isIsometric,
            equipmentName = selectedEquipmentName,
        )

    /** Sin carga externa no hay unidad que elegir. */
    val isUnitSelectorVisible: Boolean
        get() = isWeightEditable

    /** El lastre es lo único que se captura sobre un ejercicio de peso corporal. */
    val isAddedWeight: Boolean
        get() = ExternalLoadRule.requiresPositiveLoad(selectedEquipmentName)

    val isConfirmEnabled: Boolean
        get() = !isLoading &&
            selectedRir != null &&
            selectedEquipmentTypeId != null &&
            weightInput.isNotBlank() &&
            weightError == null &&
            weightViolation == null &&
            repsError == null &&
            !isSaving &&
            (!isAddedWeight || (convertedWeightKg ?: 0.0) > 0.0) &&
            if (showChronometer) {
                timerState == TimerState.STOPPED && timerSeconds > 0
            } else {
                reps.isNotBlank()
            }
}
