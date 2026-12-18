package com.estebancoloradogonzalez.tension.ui.catalog

import android.content.Context
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.estebancoloradogonzalez.tension.R
import com.estebancoloradogonzalez.tension.data.local.storage.ImageStorageHelper
import com.estebancoloradogonzalez.tension.domain.model.MovementCategory
import com.estebancoloradogonzalez.tension.domain.model.ProgressionDifficulty
import com.estebancoloradogonzalez.tension.domain.usecase.catalog.CreateAndAddExerciseToSessionUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.catalog.CreateEquipmentTypeUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.catalog.CreateExerciseUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.catalog.GetAllFilterOptionsUseCase
import com.estebancoloradogonzalez.tension.domain.usecase.catalog.InvalidEquipmentNameException
import com.estebancoloradogonzalez.tension.domain.usecase.session.GetSessionMovementCategoryUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CreateExerciseViewModel @Inject constructor(
    private val getAllFilterOptionsUseCase: GetAllFilterOptionsUseCase,
    private val createExerciseUseCase: CreateExerciseUseCase,
    private val createAndAddExerciseToSessionUseCase: CreateAndAddExerciseToSessionUseCase,
    private val getSessionMovementCategoryUseCase: GetSessionMovementCategoryUseCase,
    private val createEquipmentTypeUseCase: CreateEquipmentTypeUseCase,
    private val imageStorageHelper: ImageStorageHelper,
    @ApplicationContext private val context: Context,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    /**
     * Sesión desde la que se abrió el formulario, si vino de una (CA-43.02).
     *
     * El destino es el mismo que el del Diccionario; lo único que cambia es qué ocurre
     * después de guardar. El formulario no se recorta ni se reordena.
     */
    private val sessionId: Long? = savedStateHandle.get<Long>(SESSION_ID_ARG)
        ?.takeIf { it > 0 }

    private val _uiState = MutableStateFlow(CreateExerciseUiState(isFromSession = sessionId != null))
    val uiState: StateFlow<CreateExerciseUiState> = _uiState.asStateFlow()

    init {
        loadOptions()
    }

    private fun loadOptions() {
        viewModelScope.launch {
            val options = getAllFilterOptionsUseCase().first()
            // Desde la sesión la categoría es la del día y llega fijada (CA-46.11). El caso de
            // uso la vuelve a tomar de la sesión al guardar: aquí solo se muestra.
            val dayCategory = sessionId?.let { getSessionMovementCategoryUseCase(it) }
            _uiState.update {
                it.copy(
                    isLoading = false,
                    equipmentTypes = options.equipmentTypes,
                    muscleZones = options.muscleZones,
                    movementCategory = dayCategory ?: it.movementCategory,
                    isCategoryFixed = dayCategory != null,
                )
            }
        }
    }

    fun onMovementCategorySelected(category: MovementCategory) {
        if (_uiState.value.isCategoryFixed) return
        _uiState.update { it.copy(movementCategory = category, categoryError = null) }
    }

    fun onNameChanged(name: String) {
        _uiState.update { it.copy(name = name, nameError = null) }
    }

    fun onEquipmentTypeToggled(id: Long) {
        _uiState.update { state ->
            val newSet = state.selectedEquipmentTypeIds.toMutableSet()
            if (newSet.contains(id)) newSet.remove(id) else newSet.add(id)
            state.copy(selectedEquipmentTypeIds = newSet, equipmentError = null)
        }
    }

    fun onNewEquipmentClicked() {
        _uiState.update { it.copy(newEquipmentDialog = NewEquipmentDialogState()) }
    }

    /** Any edit hides the previous validation message (CA-52.07). */
    fun onNewEquipmentNameChanged(name: String) {
        _uiState.update { state ->
            val dialog = state.newEquipmentDialog ?: return@update state
            state.copy(newEquipmentDialog = dialog.copy(name = name, error = null, storageFailed = false))
        }
    }

    /** Closing the dialog creates nothing and leaves the checked equipment as it was (CA-52.10). */
    fun onDismissNewEquipment() {
        _uiState.update { state ->
            if (state.newEquipmentDialog?.isCreating == true) state else state.copy(newEquipmentDialog = null)
        }
    }

    /**
     * Creates the typed equipment (CA-52.05). On success the dialog closes and the equipment is
     * appended at the end of the list —its id is the highest, which is where the persisted
     * order puts it— already checked, without touching the rest of the selection. It is
     * persisted right away, so cancelling the exercise afterwards keeps it (CA-52.10).
     */
    fun onConfirmNewEquipment() {
        val dialog = _uiState.value.newEquipmentDialog ?: return
        if (dialog.isCreating) return
        _uiState.update { it.copy(newEquipmentDialog = dialog.copy(isCreating = true)) }

        viewModelScope.launch {
            createEquipmentTypeUseCase(dialog.name)
                .onSuccess { created ->
                    _uiState.update { state ->
                        state.copy(
                            equipmentTypes = state.equipmentTypes + created,
                            selectedEquipmentTypeIds = state.selectedEquipmentTypeIds + created.id,
                            equipmentError = null,
                            newEquipmentDialog = null,
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update { state ->
                        val current = state.newEquipmentDialog ?: return@update state
                        if (error is InvalidEquipmentNameException) {
                            state.copy(newEquipmentDialog = current.copy(isCreating = false, error = error.error))
                        } else {
                            state.copy(newEquipmentDialog = current.copy(isCreating = false, storageFailed = true))
                        }
                    }
                }
        }
    }

    fun onPrimaryMuscleZoneAdded(id: Long) {
        _uiState.update { state ->
            if (id in state.primaryMuscleZoneIds) return@update state
            state.copy(
                primaryMuscleZoneIds = state.primaryMuscleZoneIds + id,
                // Una zona no puede estar en los dos campos (CA-41.09). El diálogo ya no
                // la deja elegir, así que esto es la red, no la puerta.
                secondaryMuscleZoneIds = state.secondaryMuscleZoneIds - id,
                muscleZoneError = null,
            )
        }
    }

    fun onPrimaryMuscleZoneRemoved(id: Long) {
        _uiState.update { state ->
            state.copy(primaryMuscleZoneIds = state.primaryMuscleZoneIds - id)
        }
    }

    fun onSecondaryMuscleZoneAdded(id: Long) {
        _uiState.update { state ->
            if (id in state.secondaryMuscleZoneIds || id in state.primaryMuscleZoneIds) {
                return@update state
            }
            state.copy(secondaryMuscleZoneIds = state.secondaryMuscleZoneIds + id)
        }
    }

    fun onSecondaryMuscleZoneRemoved(id: Long) {
        _uiState.update { state ->
            state.copy(secondaryMuscleZoneIds = state.secondaryMuscleZoneIds - id)
        }
    }

    fun onBodyweightChanged(value: Boolean) {
        _uiState.update { it.copy(isBodyweight = value) }
    }

    fun onIsometricChanged(value: Boolean) {
        _uiState.update { it.copy(isIsometric = value) }
    }

    fun onToTechnicalFailureChanged(value: Boolean) {
        _uiState.update { it.copy(isToTechnicalFailure = value) }
    }

    fun onProgressionDifficultyChanged(difficulty: ProgressionDifficulty) {
        _uiState.update { it.copy(progressionDifficulty = difficulty) }
    }

    fun onImageSelected(uri: Uri?) {
        if (uri == null) return
        viewModelScope.launch {
            val oldPath = _uiState.value.imageUri
            val savedPath = imageStorageHelper.saveImageToInternal(uri)
            if (savedPath != null) {
                imageStorageHelper.deleteImageIfInternal(oldPath)
                _uiState.update { it.copy(imageUri = savedPath) }
            }
        }
    }

    fun onSave() {
        val state = _uiState.value
        var hasError = false

        if (state.name.isBlank()) {
            _uiState.update { it.copy(nameError = "El nombre es obligatorio") }
            hasError = true
        }
        if (state.selectedEquipmentTypeIds.isEmpty()) {
            _uiState.update {
                it.copy(equipmentError = context.getString(R.string.exercise_equipment_error_empty))
            }
            hasError = true
        }
        if (state.primaryMuscleZoneIds.isEmpty()) {
            _uiState.update {
                it.copy(muscleZoneError = context.getString(R.string.muscle_zone_error_no_primary))
            }
            hasError = true
        }
        val movementCategory = state.movementCategory
        if (movementCategory == null) {
            _uiState.update {
                it.copy(categoryError = context.getString(R.string.movement_category_required))
            }
            hasError = true
        }
        if (hasError || movementCategory == null) return

        _uiState.update { it.copy(isSaving = true, saveError = null) }
        viewModelScope.launch {
            try {
                val session = sessionId
                if (session == null) {
                    createExerciseUseCase(
                        name = state.name,
                        equipmentTypeIds = state.selectedEquipmentTypeIds.toList(),
                        primaryMuscleZoneIds = state.primaryMuscleZoneIds,
                        secondaryMuscleZoneIds = state.secondaryMuscleZoneIds,
                        isBodyweight = state.isBodyweight,
                        isIsometric = state.isIsometric,
                        isToTechnicalFailure = state.isToTechnicalFailure,
                        mediaResource = state.imageUri,
                        progressionDifficulty = state.progressionDifficulty,
                        movementCategory = movementCategory,
                    )
                } else {
                    createAndAddExerciseToSessionUseCase(
                        sessionId = session,
                        name = state.name,
                        equipmentTypeIds = state.selectedEquipmentTypeIds.toList(),
                        primaryMuscleZoneIds = state.primaryMuscleZoneIds,
                        secondaryMuscleZoneIds = state.secondaryMuscleZoneIds,
                        isBodyweight = state.isBodyweight,
                        isIsometric = state.isIsometric,
                        isToTechnicalFailure = state.isToTechnicalFailure,
                        mediaResource = state.imageUri,
                        progressionDifficulty = state.progressionDifficulty,
                    )
                }
                _uiState.update { it.copy(isSaving = false, saveSuccess = true) }
            } catch (e: IllegalArgumentException) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        saveError = e.message ?: "Error al crear el ejercicio",
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        saveError = "Error al crear el ejercicio",
                    )
                }
            }
        }
    }

    fun onDismissSaveError() {
        _uiState.update { it.copy(saveError = null) }
    }

    companion object {
        const val SESSION_ID_ARG = "sessionId"
    }
}
